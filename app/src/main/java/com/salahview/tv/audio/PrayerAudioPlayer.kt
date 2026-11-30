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
import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.AudioSettings
import com.salahview.core.settings.AudioSource
import com.salahview.tv.R
import java.io.File

/**
 * Plays the prayer notification only when the administrator enabled it. Uses the media
 * stream (so the TV's volume buttons apply), requests transient audio focus, and fails
 * silently if the device has no usable audio output. Never loops; capped at 6 minutes.
 */
class PrayerAudioPlayer(private val context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null

    val customFile: File get() = File(context.filesDir, "audio/adhan")
    val customFajrFile: File get() = File(context.filesDir, "audio/adhan_fajr")
    fun hasCustomAudio(): Boolean = customFile.isFile && customFile.length() > 0
    fun hasFajrAudio(): Boolean = customFajrFile.isFile && customFajrFile.length() > 0

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    /** Plays for [prayer]: Fajr uses its own uploaded adhan when present, else the regular one. */
    fun play(settings: AudioSettings, prayer: Prayer? = null) = main.post { startInternal(settings, prayer) }

    fun stop() = main.post { release() }

    private fun startInternal(settings: AudioSettings, prayer: Prayer?) {
        release()
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(attributes)
            val custom = when {
                settings.source != AudioSource.CUSTOM_FILE -> null
                prayer == Prayer.FAJR && hasFajrAudio() -> customFajrFile
                hasCustomAudio() -> customFile
                else -> null
            }
            if (custom != null) {
                mp.setDataSource(context, Uri.fromFile(custom))
            } else {
                context.resources.openRawResourceFd(R.raw.chime).use { afd ->
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
            }
            mp.setVolume(settings.volume, settings.volume)
            mp.setOnCompletionListener { release() }
            mp.setOnErrorListener { _, _, _ -> release(); true }
            mp.setOnPreparedListener {
                if (requestFocus()) it.start() else release()
            }
            player = mp
            mp.prepareAsync()
            main.postDelayed({ release() }, 6 * 60_000L)
        } catch (_: Exception) {
            release()
        }
    }

    private fun requestFocus(): Boolean {
        val am = audioManager ?: return true
        return if (Build.VERSION.SDK_INT >= 26) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener { if (it == AudioManager.AUDIOFOCUS_LOSS) release() }
                .build()
            focusRequest = req
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK) ==
                AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun release() {
        main.removeCallbacksAndMessages(null)
        player?.let { runCatching { it.stop() }; runCatching { it.release() } }
        player = null
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(null)
        }
        focusRequest = null
    }
}
