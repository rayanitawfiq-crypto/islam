package com.example.domain.qibla

import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Qibla
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206

    fun qiblaBearingDegrees(latitude: Double, longitude: Double): Double {
        return Qibla(Coordinates(latitude, longitude)).direction
    }

    fun distanceToKaabaKm(latitude: Double, longitude: Double): Int {
        val r = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(KAABA_LAT)) * sin(dLon / 2).pow(2)
        val km = 2 * r * atan2(sqrt(a), sqrt(1 - a))
        return km.roundToInt()
    }

    /**
     * Returns shortest signed angle in [-180, 180] from current device heading to Qibla.
     * Positive = turn right; negative = turn left.
     */
    fun signedDeltaDegrees(deviceHeading: Double, qiblaBearing: Double): Double {
        var delta = (qiblaBearing - deviceHeading) % 360.0
        if (delta > 180.0) delta -= 360.0
        if (delta < -180.0) delta += 360.0
        return delta
    }
}
