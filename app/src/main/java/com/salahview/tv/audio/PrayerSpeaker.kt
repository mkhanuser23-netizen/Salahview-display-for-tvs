package com.salahview.tv.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.salahview.core.audio.SpokenNames
import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.AppLanguage
import com.salahview.core.settings.SpokenVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Says the prayer's name with the TV's text-to-speech engine. Created lazily (only once the owner
 * turns it on), tries the chosen language then English, and stays silent when no voice exists.
 * [then] always runs exactly once afterwards (also on failure), so the adhan can follow.
 */
class PrayerSpeaker(private val context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: (() -> Unit)? = null
    private var after: (() -> Unit)? = null
    private var focusRequest: AudioFocusRequest? = null

    /** Languages this TV has a voice for; null until the engine has started (or if there is none). */
    private val _voices = MutableStateFlow<Set<AppLanguage>?>(null)
    val voices: StateFlow<Set<AppLanguage>?> = _voices.asStateFlow()

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    /** Starts the engine early (e.g. when the settings page opens) so [voices] can be shown. */
    fun warmUp() = main.post { ensure {} }

    fun speak(prayer: Prayer, jumuah: Boolean, voice: SpokenVoice, app: AppLanguage, volume: Float, then: () -> Unit = {}) = main.post {
        finish() // a previous announcement's follow-up runs now rather than never
        after = then
        main.postDelayed({ finish() }, 20_000L) // never hold the adhan back for long
        ensure {
            val engine = tts
            val lang = SpokenNames.languages(voice, app).firstOrNull { has(it) }
            if (engine == null || lang == null) { finish(); return@ensure }
            engine.language = localeOf(lang)
            engine.setAudioAttributes(attributes)
            requestFocus()
            val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.05f, 1f)) }
            val ok = engine.speak(SpokenNames.phrase(prayer, lang, jumuah), TextToSpeech.QUEUE_FLUSH, params, "prayer")
            if (ok != TextToSpeech.SUCCESS) finish()
        }
    }

    private fun ensure(block: () -> Unit) {
        if (ready) { block(); return }
        pending = block
        if (tts != null) return
        tts = try {
            TextToSpeech(context.applicationContext) { status ->
                main.post {
                    ready = status == TextToSpeech.SUCCESS
                    if (ready) {
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}
                            override fun onDone(utteranceId: String?) { main.post { finish() } }
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) { main.post { finish() } }
                        })
                        _voices.value = AppLanguage.entries.filter { has(it) }.toSet()
                    } else {
                        runCatching { tts?.shutdown() }; tts = null
                        _voices.value = emptySet()
                    }
                    val p = pending; pending = null
                    if (ready) p?.invoke() else finish()
                }
            }
        } catch (_: Exception) {
            _voices.value = emptySet(); null
        }
        if (tts == null) { pending = null; finish() }
    }

    private fun has(lang: AppLanguage): Boolean = runCatching {
        (tts?.isLanguageAvailable(localeOf(lang)) ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
    }.getOrDefault(false)

    private fun localeOf(lang: AppLanguage): Locale = when (lang) {
        AppLanguage.ENGLISH -> Locale.ENGLISH
        AppLanguage.ARABIC -> Locale("ar")
        AppLanguage.URDU -> Locale("ur", "PK")
    }

    private fun finish() {
        main.removeCallbacksAndMessages(null)
        abandonFocus()
        val a = after; after = null
        a?.invoke()
    }

    private fun requestFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributes).build()
            focusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= 26) focusRequest?.let { am.abandonAudioFocusRequest(it) }
        else @Suppress("DEPRECATION") am.abandonAudioFocus(null)
        focusRequest = null
    }
}
