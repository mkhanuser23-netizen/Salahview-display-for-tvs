package com.salahview.core.time

import java.time.Instant

/**
 * Source of "now". Production reads the system clock on every call, so suspend/resume,
 * NTP corrections and manual clock changes are picked up immediately (no drift).
 * Demo mode shifts the clock by a fixed offset while still advancing in real time.
 */
fun interface TimeSource {
    fun now(): Instant

    companion object {
        val SYSTEM = TimeSource { Instant.now() }
    }
}

class OffsetTimeSource(private val base: TimeSource, @Volatile var offsetMillis: Long = 0) : TimeSource {
    override fun now(): Instant = base.now().plusMillis(offsetMillis)
}
