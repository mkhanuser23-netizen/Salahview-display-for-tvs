package com.salahview.core.store

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Crash-safe text file: writes go to a temp file that is fsynced and atomically renamed;
 * the previous good version is kept as `.bak`. Reads fall back to the backup if the main
 * file is missing or rejected by [read]'s validator.
 */
class AtomicJsonFile(private val file: File) {
    private val backup = File(file.path + ".bak")
    private val temp = File(file.path + ".tmp")

    @Synchronized
    fun <T> read(parse: (String) -> T?): T? {
        for (candidate in listOf(file, backup)) {
            if (!candidate.isFile) continue
            val text = try { candidate.readText(Charsets.UTF_8) } catch (_: IOException) { continue }
            val value = try { parse(text) } catch (_: Exception) { null }
            if (value != null) return value
        }
        return null
    }

    @Synchronized
    @Throws(IOException::class)
    fun write(text: String) {
        file.parentFile?.mkdirs()
        temp.outputStream().use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
            out.fd.sync()
        }
        if (file.isFile) {
            Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        try {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    @Synchronized
    fun delete() {
        file.delete(); backup.delete(); temp.delete()
    }
}
