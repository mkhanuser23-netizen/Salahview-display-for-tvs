package com.salahview.tv.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.salahview.core.settings.KhutbahLinks
import com.salahview.core.settings.KhutbahSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed interface KhutbahState {
    data object Idle : KhutbahState
    data class Loading(val source: KhutbahSource) : KhutbahState
    data class Playing(val source: KhutbahSource, val startedAtMs: Long) : KhutbahState
    data class Error(val source: KhutbahSource, val reason: Reason) : KhutbahState
    enum class Reason { NOT_AUDIO, NO_CONNECTION, MISSING_FILE, FAILED }
}

/**
 * Plays an owner-added khutbah source: an uploaded recording or an https link (audio file, live stream,
 * HLS, .m3u/.pls playlist or podcast feed → newest episode). Media stream, audio focus, 3-hour cap.
 */
class KhutbahPlayer(private val context: Context, private val scope: CoroutineScope) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var job: Job? = null
    private val _state = MutableStateFlow<KhutbahState>(KhutbahState.Idle)
    val state: StateFlow<KhutbahState> = _state.asStateFlow()

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    fun uploadFile(id: String) = File(context.filesDir, "khutbah/$id")

    fun play(source: KhutbahSource, volume: Float) {
        stop()
        _state.value = KhutbahState.Loading(source)
        job = scope.launch {
            val target: Uri = try {
                if (source.isUpload) {
                    val f = uploadFile(source.id)
                    if (!f.isFile || f.length() == 0L) { _state.value = KhutbahState.Error(source, KhutbahState.Reason.MISSING_FILE); return@launch }
                    Uri.fromFile(f)
                } else {
                    Uri.parse(withContext(Dispatchers.IO) { resolve(source.url!!) })
                }
            } catch (e: NotAudio) {
                _state.value = KhutbahState.Error(source, KhutbahState.Reason.NOT_AUDIO); return@launch
            } catch (_: IOException) {
                _state.value = KhutbahState.Error(source, KhutbahState.Reason.NO_CONNECTION); return@launch
            } catch (_: Exception) {
                _state.value = KhutbahState.Error(source, KhutbahState.Reason.FAILED); return@launch
            }
            main.post { start(source, target, volume) }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        main.post { release() }
        _state.value = KhutbahState.Idle
    }

    private class NotAudio : Exception()

    /** Turns the owner's link into something MediaPlayer can play. https only, ≤ 5 redirects. */
    private fun resolve(url: String, depth: Int = 0): String {
        if (!KhutbahLinks.isAllowedUrl(url) || depth > 2) throw NotAudio()
        var conn = open(url)
        var hops = 0
        while (conn.responseCode in 300..399 && hops++ < 5) {
            val next = conn.getHeaderField("Location") ?: throw IOException("redirect")
            conn.disconnect()
            if (!next.startsWith("https://")) throw NotAudio()
            conn = open(next)
        }
        if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
        val finalUrl = conn.url.toString()
        val kind = KhutbahLinks.kindOf(finalUrl, conn.contentType)
        return try {
            when (kind) {
                KhutbahLinks.Kind.AUDIO, KhutbahLinks.Kind.UNKNOWN -> finalUrl
                KhutbahLinks.Kind.PAGE -> throw NotAudio()
                KhutbahLinks.Kind.PLAYLIST -> KhutbahLinks.firstFromPlaylist(readText(conn, 256 * 1024))
                    ?.let { resolve(it, depth + 1) } ?: throw NotAudio()
                KhutbahLinks.Kind.FEED -> KhutbahLinks.latestFromFeed(readText(conn, 2 * 1024 * 1024)) ?: throw NotAudio()
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun readText(conn: HttpURLConnection, max: Int): String {
        val out = java.io.ByteArrayOutputStream()
        conn.inputStream.use { input ->
            val buf = ByteArray(16 * 1024)
            while (out.size() < max) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, minOf(n, max - out.size()))
            }
        }
        return out.toString("UTF-8")
    }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        connectTimeout = 10_000
        readTimeout = 15_000
        setRequestProperty("User-Agent", "SalahView-TV")
    }

    private fun start(source: KhutbahSource, uri: Uri, volume: Float) {
        if (_state.value !is KhutbahState.Loading) return // stopped meanwhile
        release()
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(attributes)
            mp.setDataSource(context, uri)
            mp.setVolume(volume, volume)
            mp.setOnPreparedListener {
                if (_state.value !is KhutbahState.Loading) { release(); return@setOnPreparedListener }
                if (requestFocus()) {
                    it.start()
                    _state.value = KhutbahState.Playing(source, System.currentTimeMillis())
                } else {
                    release(); _state.value = KhutbahState.Error(source, KhutbahState.Reason.FAILED)
                }
            }
            mp.setOnCompletionListener { release(); _state.value = KhutbahState.Idle }
            mp.setOnErrorListener { _, _, _ ->
                release(); _state.value = KhutbahState.Error(source, KhutbahState.Reason.FAILED); true
            }
            player = mp
            mp.prepareAsync()
            main.postDelayed({ stop() }, 3 * 60 * 60_000L)
        } catch (_: Exception) {
            release()
            _state.value = KhutbahState.Error(source, KhutbahState.Reason.FAILED)
        }
    }

    private fun requestFocus(): Boolean {
        val am = audioManager ?: return true
        return if (Build.VERSION.SDK_INT >= 26) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener { if (it == AudioManager.AUDIOFOCUS_LOSS) stop() }
                .build()
            focusRequest = req
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun release() {
        main.removeCallbacksAndMessages(null)
        player?.let { runCatching { it.stop() }; runCatching { it.release() } }
        player = null
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= 26) focusRequest?.let { am.abandonAudioFocusRequest(it) }
        else @Suppress("DEPRECATION") am.abandonAudioFocus(null)
        focusRequest = null
    }
}
