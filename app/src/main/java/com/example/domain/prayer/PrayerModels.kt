package com.example.domain.prayer

import androidx.annotation.StringRes
import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.example.R
import java.time.Instant
import java.time.LocalDate

enum class PrayerId(@StringRes val labelRes: Int) {
    FAJR(R.string.prayer_fajr),
    SUNRISE(R.string.prayer_sunrise),
    DHUHR(R.string.prayer_dhuhr),
    ASR(R.string.prayer_asr),
    MAGHRIB(R.string.prayer_maghrib),
    ISHA(R.string.prayer_isha)
}

enum class CalculationMethodOption(
    @StringRes val titleRes: Int,
    val adhanMethod: CalculationMethod,
    val detailAngles: String
) {
    IRAQ_AWQAF(R.string.method_iraq_awqaf, CalculationMethod.MUSLIM_WORLD_LEAGUE, "18° / 17° + Awqaf"),
    MUSLIM_WORLD_LEAGUE(R.string.method_mwl, CalculationMethod.MUSLIM_WORLD_LEAGUE, "18° / 17°"),
    UMM_AL_QURA(R.string.method_umm_al_qura, CalculationMethod.UMM_AL_QURA, "18.5° / 90m"),
    EGYPTIAN(R.string.method_egyptian, CalculationMethod.EGYPTIAN, "19.5° / 17.5°"),
    KARACHI(R.string.method_karachi, CalculationMethod.KARACHI, "18° / 18°"),
    TURKEY(R.string.method_turkey, CalculationMethod.TURKEY, "18° / 17°"),
    NORTH_AMERICA(R.string.method_north_america, CalculationMethod.NORTH_AMERICA, "15° / 15°"),
    DUBAI(R.string.method_dubai, CalculationMethod.DUBAI, "18.2° / 18.2°"),
    KUWAIT(R.string.method_kuwait, CalculationMethod.KUWAIT, "18° / 17.5°"),
    QATAR(R.string.method_qatar, CalculationMethod.QATAR, "18° / 90m"),
    SINGAPORE(R.string.method_singapore, CalculationMethod.SINGAPORE, "20° / 18°"),
    MOON_SIGHTING_COMMITTEE(R.string.method_moonsighting, CalculationMethod.MOON_SIGHTING_COMMITTEE, "18° / 18°")
}

enum class AsrMadhabOption(@StringRes val titleRes: Int, val adhanMadhab: Madhab) {
    SHAFI(R.string.madhab_shafi, Madhab.SHAFI),
    HANAFI(R.string.madhab_hanafi, Madhab.HANAFI)
}

enum class HighLatitudeOption(@StringRes val titleRes: Int, val adhanRule: HighLatitudeRule) {
    MIDDLE_OF_THE_NIGHT(R.string.high_lat_middle, HighLatitudeRule.MIDDLE_OF_THE_NIGHT),
    SEVENTH_OF_THE_NIGHT(R.string.high_lat_seventh, HighLatitudeRule.SEVENTH_OF_THE_NIGHT),
    TWILIGHT_ANGLE(R.string.high_lat_twilight, HighLatitudeRule.TWILIGHT_ANGLE)
}

data class PrayerAdjustmentsConfig(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
) {
    fun valueFor(id: PrayerId): Int = when (id) {
        PrayerId.FAJR -> fajr
        PrayerId.SUNRISE -> sunrise
        PrayerId.DHUHR -> dhuhr
        PrayerId.ASR -> asr
        PrayerId.MAGHRIB -> maghrib
        PrayerId.ISHA -> isha
    }

    fun updated(id: PrayerId, newValue: Int): PrayerAdjustmentsConfig {
        val clamped = newValue.coerceIn(-30, 30)
        return when (id) {
            PrayerId.FAJR -> copy(fajr = clamped)
            PrayerId.SUNRISE -> copy(sunrise = clamped)
            PrayerId.DHUHR -> copy(dhuhr = clamped)
            PrayerId.ASR -> copy(asr = clamped)
            PrayerId.MAGHRIB -> copy(maghrib = clamped)
            PrayerId.ISHA -> copy(isha = clamped)
        }
    }
}

data class PrayerTimeEntry(
    val id: PrayerId,
    val instant: Instant,
    val formattedTime: String,
    val isCurrent: Boolean,
    val isNext: Boolean
)

data class NextPrayerCountdown(
    val previousPrayerId: PrayerId,
    val previousPrayerTimeFormatted: String,
    val nextPrayerId: PrayerId,
    val nextPrayerTimeFormatted: String,
    val isTomorrow: Boolean,
    val remainingMillis: Long,
    val progressFraction: Float
)

data class DailyPrayerSchedule(
    val date: LocalDate,
    val hijriDateFormatted: String,
    val hijriDashedFormatted: String,
    val gregorianDateFormatted: String,
    val gregorianWeekdayAndDate: String,
    val currentClockFormatted: String,
    val monthNameFormatted: String,
    val entries: List<PrayerTimeEntry>,
    val nextCountdown: NextPrayerCountdown
)

data class MonthlyDayRow(
    val date: LocalDate,
    val dayOfMonth: Int,
    val hijriDayLabel: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val isToday: Boolean
)
