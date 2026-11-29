package com.salahview.core.qibla

import com.salahview.core.prayer.Coordinates
import org.junit.Assert.assertEquals
import org.junit.Test
import com.batoulapps.adhan2.Coordinates as RefCoordinates
import com.batoulapps.adhan2.Qibla as RefQibla

class QiblaTest {
    private val places = listOf(
        Coordinates(24.4539, 54.3773), Coordinates(51.5074, -0.1278), Coordinates(40.7128, -74.0060),
        Coordinates(-6.2088, 106.8456), Coordinates(35.6762, 139.6503), Coordinates(-33.8688, 151.2093),
        Coordinates(30.0444, 31.2357), Coordinates(64.1466, -21.9426),
    )

    @Test
    fun matchesReference() {
        for (p in places) {
            assertEquals("at $p", RefQibla(RefCoordinates(p.latitude, p.longitude)).direction, Qibla.bearing(p), 0.01)
        }
    }

    @Test
    fun abuDhabi() {
        val abuDhabi = Coordinates(24.4539, 54.3773)
        assertEquals(260.2, Qibla.bearing(abuDhabi), 0.3)
        assertEquals("W", Qibla.COMPASS_EN[Qibla.compassPoint(Qibla.bearing(abuDhabi))])
        assertEquals(1540.0, Qibla.distanceKm(abuDhabi), 40.0)
    }
}
