package com.salahview.tv.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.salahview.core.content.ContentContext
import com.salahview.core.content.ContentItem
import com.salahview.core.content.ContentRotator
import com.salahview.core.schedule.ScheduleEngine
import com.salahview.core.settings.SalahSettings
import com.salahview.core.state.DisplayState
import com.salahview.core.state.Overrides
import com.salahview.core.state.Phase
import com.salahview.core.state.PrayerStateEngine
import com.salahview.core.time.OffsetTimeSource
import com.salahview.core.time.TimeSource
import com.salahview.tv.SalahViewApp
import com.salahview.tv.demo.DemoScenario
import com.salahview.tv.demo.DemoState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.ZoneId

/** Everything the dashboard needs for one frame. */
data class Frame(val state: DisplayState, val content: ContentItem?, val contentKey: Long, val demo: DemoState?)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as SalahViewApp).container
    val settingsRepo = container.settings
    val weather = container.weather
    val admin = container.admin
    val audio = container.audio
    val khutbah = container.khutbah
    val speaker = container.speaker
    val demo = container.demo
    val updates = container.updates
    val backgrounds = container.backgrounds

    /** Bumped when the device clock or time zone changes, to rebuild time-zone-dependent state. */
    private val clockEpoch = MutableStateFlow(0)

    val settings: StateFlow<SalahSettings> = settingsRepo.settings

    /** Settings as displayed (preview overrides applied). */
    val effectiveSettings: StateFlow<SalahSettings> = combine(settingsRepo.settings, demo.state) { s, d ->
        d?.settingsOverride?.invoke(s) ?: s
    }.stateIn(viewModelScope, SharingStarted.Eagerly, settingsRepo.current)

    private data class Engines(val schedule: ScheduleEngine, val state: PrayerStateEngine, val time: TimeSource, val overrides: Overrides, val demo: DemoState?)

    private val engines = combine(effectiveSettings, demo.state, clockEpoch) { s, d, _ ->
        val schedule = ScheduleEngine(s, ZoneId.systemDefault())
        Engines(
            schedule = schedule,
            state = PrayerStateEngine(schedule),
            time = if (d == null) TimeSource.SYSTEM else OffsetTimeSource(TimeSource.SYSTEM, d.clockOffsetMillis),
            overrides = Overrides(forceNight = d?.forceNight == true),
            demo = d,
        )
    }

    /**
     * Ticks once per wall-clock second. Each tick re-reads the clock, so suspension,
     * sleep, NTP or manual time changes are reflected immediately and nothing drifts.
     * Collection stops while the activity is in the background (WhileSubscribed).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val frame: StateFlow<Frame?> = engines.flatMapLatest { e ->
        flow {
            var playlistKey: Any? = null
            var playlist: List<ContentItem> = emptyList()
            while (true) {
                val now = e.time.now()
                val state = e.state.evaluate(now, e.overrides)
                val s = e.schedule.settings
                val contexts = contextsFor(state)
                val key = Triple(contexts, state.today.date, s.content)
                if (key != playlistKey) {
                    playlist = ContentRotator.playlist(container.content.pack, s.content, contexts, state.today.date)
                    playlistKey = key
                }
                val idx = ContentRotator.indexAt(now.epochSecond, s.content.rotationSeconds, playlist.size)
                val slot = Math.floorDiv(now.epochSecond, s.content.rotationSeconds.toLong())
                emit(Frame(state, playlist.getOrNull(idx), slot, e.demo))
                maybePlayAudio(state, s, e.demo != null)
                maybeRemindIqamah(state, s, e.demo != null)
                if (e.demo == null) maybeAutoKhutbah(state, s)
                val ms = 1000 - Math.floorMod(now.toEpochMilli(), 1000L)
                delay(ms.coerceIn(20L, 1000L) + 2)
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), null)

    private fun contextsFor(s: DisplayState): Set<ContentContext> = buildSet {
        add(ContentContext.GENERAL)
        if (s.isFriday) add(ContentContext.FRIDAY)
        if (s.ramadan != null) add(ContentContext.RAMADAN)
        if (s.eid != null) add(ContentContext.EID)
        if (s.phase != Phase.NORMAL) add(ContentContext.SALAH)
        if (s.isNight) add(ContentContext.NIGHT)
    }

    private var lastPlayedKey: String? = null

    private fun maybePlayAudio(state: DisplayState, s: SalahSettings, isDemo: Boolean) {
        val e = state.activeEvent ?: return
        if (state.phase != Phase.PRAYER_TIME) return
        val key = "${e.prayer}-${e.adhan.epochSecond}"
        if (key == lastPlayedKey) return
        lastPlayedKey = key
        // Only right at the adhan: never replay a missed adhan after a restart or wake-up.
        if (Duration.between(e.adhan, state.now).seconds > 90) return
        if (!s.audio.playsFor(e.prayer)) return
        if (s.audio.muteDuringNight && state.isNight && !isDemo) return
        val adhan = s.audio.enabled
        if (s.audio.spokenNames) {
            // Say the name first; the adhan (if on) follows when speaking ends or fails.
            speaker.speak(e.prayer, e.isJumuah, s.audio.spokenVoice, s.language, s.audio.volume) { if (adhan) audio.play(s.audio, e.prayer) }
        } else if (adhan) {
            audio.play(s.audio, e.prayer)
        }
    }

    /** Settings → Audio → "Test voice". */
    fun testVoice() {
        val s = settingsRepo.current
        speaker.speak(com.salahview.core.prayer.Prayer.ASR, false, s.audio.spokenVoice, s.language, s.audio.volume)
    }

    private var lastKhutbahKey: String? = null

    /** Friday auto-play of the selected khutbah source at the owner's chosen time. */
    private fun maybeAutoKhutbah(state: DisplayState, s: SalahSettings) {
        val k = s.khutbah
        if (!k.autoPlayFriday) return
        val source = k.selected ?: return
        val local = state.localNow
        if (local.dayOfWeek != java.time.DayOfWeek.FRIDAY) return
        val at = com.salahview.core.time.TimeText.parseHm(k.autoPlayTime) ?: return
        val since = Duration.between(local.toLocalDate().atTime(at), local.toLocalDateTime()).seconds
        if (since !in 0..60) return
        val key = local.toLocalDate().toString()
        if (key == lastKhutbahKey) return
        lastKhutbahKey = key
        if (khutbah.state.value is com.salahview.tv.audio.KhutbahState.Idle) khutbah.play(source, k.volume)
    }

    /** Adds an owner-typed https link as a khutbah source (named after its host) and selects it. */
    fun addKhutbahLink(url: String, name: String? = null) {
        if (!com.salahview.core.settings.KhutbahLinks.isAllowedUrl(url)) return
        updateSettings { st ->
            val id = com.salahview.core.settings.KhutbahLinks.nextLinkId(st.khutbah.sources) ?: return@updateSettings st
            val label = name?.takeIf { it.isNotBlank() } ?: runCatching { java.net.URI(url).host?.removePrefix("www.") }.getOrNull() ?: "Khutbah"
            val src = com.salahview.core.settings.KhutbahSource(id, label.take(60), url)
            st.copy(khutbah = st.khutbah.copy(sources = st.khutbah.sources + src, selectedId = id))
        }
    }

    /** Removes a source (and its uploaded file); stops it first if it is playing. */
    fun removeKhutbahSource(id: String) {
        val playing = when (val st = khutbah.state.value) {
            is com.salahview.tv.audio.KhutbahState.Loading -> st.source.id
            is com.salahview.tv.audio.KhutbahState.Playing -> st.source.id
            is com.salahview.tv.audio.KhutbahState.Error -> st.source.id
            else -> null
        }
        if (playing == id) khutbah.stop()
        updateSettings { st ->
            val left = st.khutbah.sources.filterNot { it.id == id }
            st.copy(khutbah = st.khutbah.copy(sources = left, selectedId = st.khutbah.selectedId.takeIf { s -> left.any { it.id == s } }))
        }
        if (com.salahview.core.settings.KhutbahLinks.isUploadId(id)) runCatching { khutbah.uploadFile(id).delete() }
    }

    fun playKhutbah(source: com.salahview.core.settings.KhutbahSource? = null) {
        val k = settingsRepo.current.khutbah
        (source ?: k.selected)?.let { khutbah.play(it, k.volume) }
    }

    private var lastReminderKey: String? = null

    /** Soft chime N minutes before each iqamah (Settings → Audio → Iqamah reminder). */
    private fun maybeRemindIqamah(state: DisplayState, s: SalahSettings, isDemo: Boolean) {
        val minutes = s.audio.iqamahReminderMinutes
        if (minutes <= 0 || !s.iqamah.enabled) return
        if (s.audio.muteDuringNight && state.isNight && !isDemo) return
        for (prayer in com.salahview.core.prayer.Prayer.entries) {
            val e = state.today.event(prayer) ?: continue
            val iq = e.iqamah ?: continue
            val at = iq.minusSeconds(minutes * 60L)
            val since = Duration.between(at, state.now).seconds
            if (since !in 0..60) continue
            val key = "$prayer-${iq.epochSecond}"
            if (key == lastReminderKey) return
            lastReminderKey = key
            audio.play(s.audio.copy(source = com.salahview.core.settings.AudioSource.CHIME), null)
            return
        }
    }

    fun onClockChanged() { clockEpoch.value++ }

    fun startDemo(scenario: DemoScenario) = demo.start(scenario, settingsRepo.current)
    fun stopDemo() = demo.stop()

    fun updateSettings(transform: (SalahSettings) -> SalahSettings) = settingsRepo.update(transform)

    fun testAudio() = audio.play(settingsRepo.current.audio.copy(enabled = true))

    override fun onCleared() {
        settingsRepo.flush()
        super.onCleared()
    }

    init {
        viewModelScope.launch { /* keep effectiveSettings hot */ effectiveSettings.collect { } }
    }
}
