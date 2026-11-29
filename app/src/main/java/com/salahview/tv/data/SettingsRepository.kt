package com.salahview.tv.data

import android.content.Context
import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.SettingsCodec
import com.salahview.core.settings.SettingsValidator
import com.salahview.core.store.AtomicJsonFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Single source of truth for configuration. Loaded synchronously at start (small file),
 * updated in memory immediately, and persisted atomically off the main thread.
 * Any corrupt/missing file falls back to the backup, then to defaults (Abu Dhabi).
 */
class SettingsRepository(context: Context, private val scope: CoroutineScope) {
    private val store = AtomicJsonFile(File(context.filesDir, "settings.json"))
    private val _settings = MutableStateFlow(store.read(SettingsCodec::decodeOrNull) ?: SalahSettings())
    val settings: StateFlow<SalahSettings> = _settings.asStateFlow()

    private var pendingSave: Job? = null

    val current: SalahSettings get() = _settings.value

    @Synchronized
    fun update(transform: (SalahSettings) -> SalahSettings) {
        val next = SettingsValidator.sanitize(transform(_settings.value))
        if (next == _settings.value) return
        _settings.value = next
        pendingSave?.cancel()
        pendingSave = scope.launch(Dispatchers.IO) {
            delay(400) // coalesce rapid D-pad adjustments into one write
            persist(next)
        }
    }

    fun replace(settings: SalahSettings) = update { settings }

    /** Writes immediately (e.g. when the activity stops). */
    fun flush() {
        pendingSave?.cancel()
        scope.launch(Dispatchers.IO) { persist(_settings.value) }
    }

    private fun persist(s: SalahSettings) {
        try {
            store.write(SettingsCodec.encode(s))
        } catch (_: Exception) {
            // Disk full or similar: the in-memory settings keep working; retried on next change.
        }
    }
}
