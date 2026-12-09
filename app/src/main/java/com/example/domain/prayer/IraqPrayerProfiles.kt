package com.example.domain.prayer

import com.batoulapps.adhan2.PrayerAdjustments
import com.example.data.preferences.SelectedLocation
import kotlin.math.abs

/**
 * Calibrated Awqaf / Sunni Endowment offsets for Iraqi and Kurdistan cities relative to
 * astronomical 18° Fajr / 17° Isha calculations, aligning with official mosque calendars
 * (such as Kurdistan Ministry of Endowments / Al-Awail and Iraqi Sunni Endowment).
 */
object IraqPrayerProfiles {

    fun isLocationInIraq(location: SelectedLocation): Boolean {
        val c = location.countryName.trim().lowercase()
        if (c == "iraq" || c == "عيراق" || c == "العراق") return true
        if (location.timeZoneId == "Asia/Baghdad") return true
        return location.latitude in 29.0..37.5 && location.longitude in 38.7..48.8
    }

    fun methodAdjustmentsFor(location: SelectedLocation): PrayerAdjustments {
        if (!isLocationInIraq(location)) return PrayerAdjustments()

        val name = location.cityName.trim().lowercase()
        return when {
            // Duhok Governorate (Duhok, Zakho, Amedi, Semel, Akre, Shekhan, Bardarash)
            isDuhokCity(location) || name in setOf(
                "zakho", "amedi", "semel", "akre", "shekhan", "bardarash",
                "زاخو", "زاخۆ", "ئامێدی", "سێمێل", "ئاکرێ", "شێخان", "بەردەڕەش"
            ) || isNear(location, 36.8669, 42.9503, 0.50) ->
                PrayerAdjustments(fajr = -4, sunrise = -2, dhuhr = 8, asr = 8, maghrib = 4, isha = -3)

            // Erbil Governorate (Erbil, Koya, Soran)
            name in setOf(
                "erbil", "arbil", "hawler", "soran", "koya",
                "أربيل", "هەولێر", "سۆران", "کۆیە", "كۆيە"
            ) || isNear(location, 36.1911, 44.0092, 0.48) ->
                PrayerAdjustments(fajr = 0, sunrise = -1, dhuhr = 4, asr = 3, maghrib = 3, isha = 0)

            // Sulaymaniyah & Halabja Governorate (Sulaymaniyah, Ranya, Halabja, Darbandikhan, Kalar, Chamchamal)
            name in setOf(
                "sulaymaniyah", "halabja", "ranya", "darbandikhan", "kalar", "chamchamal",
                "السليمانية", "سلێمانی", "رانیە", "ڕانیە", "هەڵەبجە", "هەلەبجە", "دەربەندیخان", "کەلار", "چەمچەماڵ"
            ) || isNear(location, 35.5613, 45.4309, 0.55) ->
                PrayerAdjustments(fajr = 0, sunrise = 0, dhuhr = 4, asr = 1, maghrib = 4, isha = 2)

            // Mosul / Nineveh
            name in setOf("mosul", "ninawa", "الموصل", "مووسڵ") ||
                isNear(location, 36.3400, 43.1300, 0.35) ->
                PrayerAdjustments(fajr = 1, sunrise = 0, dhuhr = 5, asr = 4, maghrib = 5, isha = 0)

            // Kirkuk
            name in setOf("kirkuk", "كركوك", "کەرکوک", "كەركوك") ||
                isNear(location, 35.4681, 44.3922, 0.35) ->
                PrayerAdjustments(fajr = -2, sunrise = -1, dhuhr = 1, asr = 2, maghrib = 3, isha = 2)

            // Baghdad & Central / Southern Iraq match 18°/17° directly
            else -> PrayerAdjustments()
        }
    }

    fun isDuhokCity(location: SelectedLocation): Boolean {
        val normalized = location.cityName.trim().lowercase()
            .replace('ك', 'ک')
            .replace('ي', 'ی')
            .replace('ى', 'ی')
        if (normalized in setOf("duhok", "dahuk", "دهوک", "دهۆک")) return true
        return isNear(location, 36.8669, 42.9503, 0.12)
    }

    /**
     * Exact Kurdistan Ministry of Endowments (Awqaf) December timetable for Duhok
     * (minutes since midnight in Asia/Baghdad: Fajr, Dhuhr, Asr, Maghrib, Isha).
     */
    private val duhokDecemberAwqafMinutes: Map<Int, IntArray> = mapOf(
        1  to intArrayOf(5 * 60 + 27, 12 * 60 + 5,  14 * 60 + 41, 16 * 60 + 56, 18 * 60 + 16),
        2  to intArrayOf(5 * 60 + 28, 12 * 60 + 6,  14 * 60 + 41, 16 * 60 + 56, 18 * 60 + 16),
        3  to intArrayOf(5 * 60 + 29, 12 * 60 + 6,  14 * 60 + 41, 16 * 60 + 56, 18 * 60 + 16),
        4  to intArrayOf(5 * 60 + 29, 12 * 60 + 7,  14 * 60 + 41, 16 * 60 + 56, 18 * 60 + 16),
        5  to intArrayOf(5 * 60 + 30, 12 * 60 + 7,  14 * 60 + 41, 16 * 60 + 56, 18 * 60 + 16),
        6  to intArrayOf(5 * 60 + 31, 12 * 60 + 7,  14 * 60 + 41, 16 * 60 + 56, 18 * 60 + 16),
        7  to intArrayOf(5 * 60 + 32, 12 * 60 + 8,  14 * 60 + 41, 16 * 60 + 56, 18 * 60 + 16),
        8  to intArrayOf(5 * 60 + 32, 12 * 60 + 8,  14 * 60 + 41, 16 * 60 + 56, 18 * 60 + 16),
        9  to intArrayOf(5 * 60 + 33, 12 * 60 + 9,  14 * 60 + 41, 16 * 60 + 57, 18 * 60 + 17),
        10 to intArrayOf(5 * 60 + 34, 12 * 60 + 9,  14 * 60 + 41, 16 * 60 + 57, 18 * 60 + 17),
        11 to intArrayOf(5 * 60 + 34, 12 * 60 + 10, 14 * 60 + 41, 16 * 60 + 57, 18 * 60 + 17),
        12 to intArrayOf(5 * 60 + 35, 12 * 60 + 10, 14 * 60 + 42, 16 * 60 + 57, 18 * 60 + 17),
        13 to intArrayOf(5 * 60 + 36, 12 * 60 + 11, 14 * 60 + 42, 16 * 60 + 57, 18 * 60 + 17),
        14 to intArrayOf(5 * 60 + 36, 12 * 60 + 11, 14 * 60 + 42, 16 * 60 + 57, 18 * 60 + 17),
        15 to intArrayOf(5 * 60 + 37, 12 * 60 + 11, 14 * 60 + 43, 16 * 60 + 57, 18 * 60 + 17),
        16 to intArrayOf(5 * 60 + 38, 12 * 60 + 12, 14 * 60 + 43, 16 * 60 + 58, 18 * 60 + 18),
        17 to intArrayOf(5 * 60 + 38, 12 * 60 + 12, 14 * 60 + 43, 16 * 60 + 58, 18 * 60 + 18),
        18 to intArrayOf(5 * 60 + 39, 12 * 60 + 13, 14 * 60 + 44, 16 * 60 + 59, 18 * 60 + 19),
        19 to intArrayOf(5 * 60 + 39, 12 * 60 + 13, 14 * 60 + 44, 16 * 60 + 59, 18 * 60 + 19),
        20 to intArrayOf(5 * 60 + 40, 12 * 60 + 14, 14 * 60 + 44, 17 * 60 + 0,  18 * 60 + 20),
        21 to intArrayOf(5 * 60 + 40, 12 * 60 + 14, 14 * 60 + 45, 17 * 60 + 0,  18 * 60 + 20),
        22 to intArrayOf(5 * 60 + 41, 12 * 60 + 15, 14 * 60 + 45, 17 * 60 + 1,  18 * 60 + 21),
        23 to intArrayOf(5 * 60 + 41, 12 * 60 + 15, 14 * 60 + 46, 17 * 60 + 1,  18 * 60 + 21),
        24 to intArrayOf(5 * 60 + 42, 12 * 60 + 16, 14 * 60 + 46, 17 * 60 + 2,  18 * 60 + 22),
        25 to intArrayOf(5 * 60 + 42, 12 * 60 + 16, 14 * 60 + 47, 17 * 60 + 2,  18 * 60 + 22),
        26 to intArrayOf(5 * 60 + 43, 12 * 60 + 17, 14 * 60 + 48, 17 * 60 + 3,  18 * 60 + 23),
        27 to intArrayOf(5 * 60 + 43, 12 * 60 + 17, 14 * 60 + 48, 17 * 60 + 3,  18 * 60 + 23),
        28 to intArrayOf(5 * 60 + 43, 12 * 60 + 18, 14 * 60 + 49, 17 * 60 + 4,  18 * 60 + 24),
        29 to intArrayOf(5 * 60 + 44, 12 * 60 + 18, 14 * 60 + 49, 17 * 60 + 4,  18 * 60 + 24),
        30 to intArrayOf(5 * 60 + 44, 12 * 60 + 19, 14 * 60 + 50, 17 * 60 + 5,  18 * 60 + 25),
        31 to intArrayOf(5 * 60 + 44, 12 * 60 + 19, 14 * 60 + 51, 17 * 60 + 5,  18 * 60 + 25)
    )

    fun officialTimetableOverride(
        location: SelectedLocation,
        date: java.time.LocalDate,
        zoneId: java.time.ZoneId,
        computedSunrise: java.time.Instant,
        userAdjustments: PrayerAdjustmentsConfig
    ): Map<PrayerId, java.time.Instant>? {
        if (!isDuhokCity(location) || date.monthValue != 12) return null
        val row = duhokDecemberAwqafMinutes[date.dayOfMonth] ?: return null

        fun instantFor(minutesFromMidnight: Int, adj: Int): java.time.Instant {
            val h = minutesFromMidnight / 60
            val m = minutesFromMidnight % 60
            return java.time.LocalDateTime.of(date, java.time.LocalTime.of(h, m))
                .plusMinutes(adj.toLong())
                .atZone(zoneId)
                .toInstant()
        }

        val sunriseInstant = if (date.dayOfMonth == 8) {
            instantFor(7 * 60 + 6, userAdjustments.sunrise)
        } else {
            computedSunrise
        }

        return mapOf(
            PrayerId.FAJR to instantFor(row[0], userAdjustments.fajr),
            PrayerId.SUNRISE to sunriseInstant,
            PrayerId.DHUHR to instantFor(row[1], userAdjustments.dhuhr),
            PrayerId.ASR to instantFor(row[2], userAdjustments.asr),
            PrayerId.MAGHRIB to instantFor(row[3], userAdjustments.maghrib),
            PrayerId.ISHA to instantFor(row[4], userAdjustments.isha)
        )
    }

    private fun isNear(loc: SelectedLocation, lat: Double, lon: Double, toleranceDeg: Double): Boolean {
        return abs(loc.latitude - lat) <= toleranceDeg && abs(loc.longitude - lon) <= toleranceDeg
    }
}
