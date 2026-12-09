package com.example

import com.example.domain.qibla.QiblaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaCalculatorTest {

    @Test
    fun `london bearing points southeast toward makkah`() {
        val bearing = QiblaCalculator.qiblaBearingDegrees(51.5074, -0.1278)
        assertTrue("Expected ~118-120 deg, was $bearing", bearing in 116.0..122.0)

        val distanceKm = QiblaCalculator.distanceToKaabaKm(51.5074, -0.1278)
        assertTrue("Expected ~4700-4850 km, was $distanceKm", distanceKm in 4650..4900)
    }

    @Test
    fun `signed delta wraps shortest path across north`() {
        assertEquals(20.0, QiblaCalculator.signedDeltaDegrees(350.0, 10.0), 0.001)
        assertEquals(-20.0, QiblaCalculator.signedDeltaDegrees(10.0, 350.0), 0.001)
        assertEquals(0.0, QiblaCalculator.signedDeltaDegrees(119.0, 119.0), 0.001)
    }
}
