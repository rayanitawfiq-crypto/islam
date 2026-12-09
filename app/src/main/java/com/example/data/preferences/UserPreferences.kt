package com.example.data.preferences

import com.example.domain.notifications.NotificationPreferences
import com.example.domain.prayer.AsrMadhabOption
import com.example.domain.prayer.CalculationMethodOption
import com.example.domain.prayer.HighLatitudeOption
import com.example.domain.prayer.PrayerAdjustmentsConfig

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class LocationSourceMode { GPS, MANUAL }
enum class QuranReaderTheme { EMERALD, LIGHT, SEPIA, NIGHT }

data class SelectedLocation(
    val mode: LocationSourceMode = LocationSourceMode.MANUAL,
    val cityName: String = "Makkah",
    val countryName: String = "Saudi Arabia",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val timeZoneId: String = "Asia/Riyadh"
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val languageTag: String = "en",
    val selectedLocation: SelectedLocation = SelectedLocation(),
    val calculationMethod: CalculationMethodOption = CalculationMethodOption.UMM_AL_QURA,
    val asrMadhab: AsrMadhabOption = AsrMadhabOption.SHAFI,
    val highLatitudeRule: HighLatitudeOption = HighLatitudeOption.MIDDLE_OF_THE_NIGHT,
    val adjustments: PrayerAdjustmentsConfig = PrayerAdjustmentsConfig(),
    val hijriOffsetDays: Int = 0,
    val use24HourClock: Boolean = false,
    val notifications: NotificationPreferences = NotificationPreferences(),
    val quranPage: Int = 1,
    val quranSavedAyahKey: String = "1:1",
    val quranSavedTimestampMillis: Long = 0L,
    val quranFontSizeSp: Float = 25f,
    val quranFontId: String = "scheherazade",
    val quranTheme: QuranReaderTheme = QuranReaderTheme.EMERALD,
    val quranReciterId: String = "alafasy",
    val quranShowTranslation: Boolean = false,
    val qiblaHapticEnabled: Boolean = true,
    val tasbihTarget: Int = 33,
    val tasbihHapticEnabled: Boolean = true
)
