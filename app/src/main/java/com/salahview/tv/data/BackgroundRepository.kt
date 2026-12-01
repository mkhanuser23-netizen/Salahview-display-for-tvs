package com.salahview.tv.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** Owner-uploaded background photos (files/backgrounds/bg1 … bg8). */
class BackgroundRepository(context: Context) {
    private val dir = File(context.filesDir, "backgrounds").apply { mkdirs() }
    private val _photos = MutableStateFlow(scan())
    val photos: StateFlow<List<File>> = _photos.asStateFlow()

    private fun scan(): List<File> =
        (1..MAX).map { File(dir, "bg$it") }.filter { it.isFile && it.length() > 0 }

    @Synchronized
    fun save(bytes: ByteArray): Boolean = try {
        val free = (1..MAX).map { File(dir, "bg$it") }.firstOrNull { !it.exists() } ?: return false
        val tmp = File(dir, "upload.tmp")
        tmp.writeBytes(bytes)
        tmp.renameTo(free).also { _photos.value = scan() }
    } catch (_: Exception) {
        false
    }

    @Synchronized
    fun delete(id: String) {
        if (id.matches(Regex("^bg[0-9]{1,2}$"))) File(dir, id).delete()
        _photos.value = scan()
    }

    fun ids(): List<String> = _photos.value.map { it.name }

    companion object { const val MAX = 8 }
}
