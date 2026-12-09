package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.longPreferencesKey
import com.example.domain.notifications.AdhanSoundId
import com.example.domain.notifications.NotificationPreferences
import com.example.domain.notifications.PrayerAlertMode
import com.example.domain.notifications.PrayerNotificationConfig
import com.example.domain.prayer.AsrMadhabOption
import com.example.domain.prayer.CalculationMethodOption
import com.example.domain.prayer.HighLatitudeOption
import com.example.domain.prayer.PrayerAdjustmentsConfig
import com.example.domain.prayer.PrayerId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "islam_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val LOC_MODE = stringPreferencesKey("loc_mode")
        val CITY_NAME = stringPreferencesKey("city_name")
        val COUNTRY_NAME = stringPreferencesKey("country_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ASR_MADHAB = stringPreferencesKey("asr_madhab")
        val HIGH_LAT = stringPreferencesKey("high_lat")
        val ADJ_FAJR = intPreferencesKey("adj_fajr")
        val ADJ_SUNRISE = intPreferencesKey("adj_sunrise")
        val ADJ_DHUHR = intPreferencesKey("adj_dhuhr")
        val ADJ_ASR = intPreferencesKey("adj_asr")
        val ADJ_MAGHRIB = intPreferencesKey("adj_maghrib")
        val ADJ_ISHA = intPreferencesKey("adj_isha")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset")
        val USE_24H = booleanPreferencesKey("use_24h")
        val MASTER_MUTE = booleanPreferencesKey("notif_master_mute")
        val PRE_REMINDER_MIN = intPreferencesKey("notif_pre_reminder_min")
        fun modeKey(id: PrayerId) = stringPreferencesKey("notif_mode_${id.name}")
        fun soundKey(id: PrayerId) = stringPreferencesKey("notif_sound_${id.name}")

        val QURAN_PAGE = intPreferencesKey("quran_page")
        val QURAN_SAVED_AYAH_KEY = stringPreferencesKey("quran_saved_ayah_key")
        val QURAN_SAVED_TS = longPreferencesKey("quran_saved_ts")
        val QURAN_FONT_SP = floatPreferencesKey("quran_font_sp")
        val QURAN_FONT_ID = stringPreferencesKey("quran_font_id")
        val QURAN_THEME = stringPreferencesKey("quran_theme")
        val QURAN_RECITER = stringPreferencesKey("quran_reciter")
        val QURAN_SHOW_TRANSLATION = booleanPreferencesKey("quran_show_translation")
        val QIBLA_HAPTIC = booleanPreferencesKey("qibla_haptic")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_HAPTIC = booleanPreferencesKey("tasbih_haptic")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { p ->
        val perPrayer = PrayerId.entries.associateWith { id ->
            val def = NotificationPreferences.defaultConfigFor(id)
            val mode = runCatching {
                PrayerAlertMode.valueOf(p[Keys.modeKey(id)] ?: def.mode.name)
            }.getOrDefault(def.mode)
            val sound = runCatching {
                AdhanSoundId.valueOf(p[Keys.soundKey(id)] ?: def.soundId.name)
            }.getOrDefault(def.soundId)
            PrayerNotificationConfig(mode = mode, soundId = sound)
        }

        UserPreferences(
            themeMode = runCatching {
                ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            languageTag = p[Keys.LANGUAGE_TAG] ?: "en",
            selectedLocation = SelectedLocation(
                mode = runCatching {
                    LocationSourceMode.valueOf(p[Keys.LOC_MODE] ?: LocationSourceMode.MANUAL.name)
                }.getOrDefault(LocationSourceMode.MANUAL),
                cityName = p[Keys.CITY_NAME] ?: "Makkah",
                countryName = p[Keys.COUNTRY_NAME] ?: "Saudi Arabia",
                latitude = p[Keys.LATITUDE] ?: 21.4225,
                longitude = p[Keys.LONGITUDE] ?: 39.8262,
                timeZoneId = p[Keys.TIMEZONE_ID] ?: "Asia/Riyadh"
            ),
            calculationMethod = runCatching {
                CalculationMethodOption.valueOf(
                    p[Keys.CALC_METHOD] ?: CalculationMethodOption.UMM_AL_QURA.name
                )
            }.getOrDefault(CalculationMethodOption.UMM_AL_QURA),
            asrMadhab = runCatching {
                AsrMadhabOption.valueOf(p[Keys.ASR_MADHAB] ?: AsrMadhabOption.SHAFI.name)
            }.getOrDefault(AsrMadhabOption.SHAFI),
            highLatitudeRule = runCatching {
                HighLatitudeOption.valueOf(
                    p[Keys.HIGH_LAT] ?: HighLatitudeOption.MIDDLE_OF_THE_NIGHT.name
                )
            }.getOrDefault(HighLatitudeOption.MIDDLE_OF_THE_NIGHT),
            adjustments = PrayerAdjustmentsConfig(
                fajr = p[Keys.ADJ_FAJR] ?: 0,
                sunrise = p[Keys.ADJ_SUNRISE] ?: 0,
                dhuhr = p[Keys.ADJ_DHUHR] ?: 0,
                asr = p[Keys.ADJ_ASR] ?: 0,
                maghrib = p[Keys.ADJ_MAGHRIB] ?: 0,
                isha = p[Keys.ADJ_ISHA] ?: 0
            ),
            hijriOffsetDays = p[Keys.HIJRI_OFFSET] ?: 0,
            use24HourClock = p[Keys.USE_24H] ?: false,
            notifications = NotificationPreferences(
                masterMute = p[Keys.MASTER_MUTE] ?: false,
                prePrayerReminderMinutes = p[Keys.PRE_REMINDER_MIN] ?: 0,
                perPrayer = perPrayer
            ),
            quranPage = (p[Keys.QURAN_PAGE] ?: 1).coerceIn(1, 604),
            quranSavedAyahKey = p[Keys.QURAN_SAVED_AYAH_KEY] ?: "1:1",
            quranSavedTimestampMillis = p[Keys.QURAN_SAVED_TS] ?: 0L,
            quranFontSizeSp = (p[Keys.QURAN_FONT_SP] ?: 25f).coerceIn(18f, 36f),
            quranFontId = p[Keys.QURAN_FONT_ID] ?: "scheherazade",
            quranTheme = runCatching {
                QuranReaderTheme.valueOf(p[Keys.QURAN_THEME] ?: QuranReaderTheme.EMERALD.name)
            }.getOrDefault(QuranReaderTheme.EMERALD),
            quranReciterId = p[Keys.QURAN_RECITER] ?: "alafasy",
            quranShowTranslation = p[Keys.QURAN_SHOW_TRANSLATION] ?: false,
            qiblaHapticEnabled = p[Keys.QIBLA_HAPTIC] ?: true,
            tasbihTarget = p[Keys.TASBIH_TARGET] ?: 33,
            tasbihHapticEnabled = p[Keys.TASBIH_HAPTIC] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguageTag(tag: String) {
        context.dataStore.edit { it[Keys.LANGUAGE_TAG] = tag }
    }

    suspend fun setLocation(location: SelectedLocation) {
        context.dataStore.edit {
            it[Keys.LOC_MODE] = location.mode.name
            it[Keys.CITY_NAME] = location.cityName
            it[Keys.COUNTRY_NAME] = location.countryName
            it[Keys.LATITUDE] = location.latitude
            it[Keys.LONGITUDE] = location.longitude
            it[Keys.TIMEZONE_ID] = location.timeZoneId
        }
    }

    suspend fun setCalculationMethod(method: CalculationMethodOption) {
        context.dataStore.edit { it[Keys.CALC_METHOD] = method.name }
    }

    suspend fun setAsrMadhab(madhab: AsrMadhabOption) {
        context.dataStore.edit { it[Keys.ASR_MADHAB] = madhab.name }
    }

    suspend fun setHighLatitudeRule(rule: HighLatitudeOption) {
        context.dataStore.edit { it[Keys.HIGH_LAT] = rule.name }
    }

    suspend fun setAdjustments(config: PrayerAdjustmentsConfig) {
        context.dataStore.edit {
            it[Keys.ADJ_FAJR] = config.fajr
            it[Keys.ADJ_SUNRISE] = config.sunrise
            it[Keys.ADJ_DHUHR] = config.dhuhr
            it[Keys.ADJ_ASR] = config.asr
            it[Keys.ADJ_MAGHRIB] = config.maghrib
            it[Keys.ADJ_ISHA] = config.isha
        }
    }

    suspend fun setHijriOffsetDays(days: Int) {
        context.dataStore.edit { it[Keys.HIJRI_OFFSET] = days.coerceIn(-2, 2) }
    }

    suspend fun setUse24HourClock(use24h: Boolean) {
        context.dataStore.edit { it[Keys.USE_24H] = use24h }
    }

    suspend fun setMasterMute(muted: Boolean) {
        context.dataStore.edit { it[Keys.MASTER_MUTE] = muted }
    }

    suspend fun setPrePrayerReminderMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.PRE_REMINDER_MIN] = minutes.coerceIn(0, 60) }
    }

    suspend fun setPrayerNotificationConfig(id: PrayerId, config: PrayerNotificationConfig) {
        context.dataStore.edit {
            it[Keys.modeKey(id)] = config.mode.name
            it[Keys.soundKey(id)] = config.soundId.name
        }
    }

    suspend fun setQuranPage(page: Int) {
        context.dataStore.edit {
            it[Keys.QURAN_PAGE] = page.coerceIn(1, 604)
            it[Keys.QURAN_SAVED_TS] = System.currentTimeMillis()
        }
    }

    suspend fun setQuranReadingPosition(page: Int, ayahKey: String?) {
        context.dataStore.edit {
            it[Keys.QURAN_PAGE] = page.coerceIn(1, 604)
            if (!ayahKey.isNullOrBlank()) {
                it[Keys.QURAN_SAVED_AYAH_KEY] = ayahKey
            }
            it[Keys.QURAN_SAVED_TS] = System.currentTimeMillis()
        }
    }

    suspend fun setQuranFontSizeSp(sizeSp: Float) {
        context.dataStore.edit { it[Keys.QURAN_FONT_SP] = sizeSp.coerceIn(18f, 36f) }
    }

    suspend fun setQuranFontId(fontId: String) {
        context.dataStore.edit { it[Keys.QURAN_FONT_ID] = fontId }
    }

    suspend fun setQuranTheme(theme: QuranReaderTheme) {
        context.dataStore.edit { it[Keys.QURAN_THEME] = theme.name }
    }

    suspend fun setQuranReciter(reciterId: String) {
        context.dataStore.edit { it[Keys.QURAN_RECITER] = reciterId }
    }

    suspend fun setQuranShowTranslation(show: Boolean) {
        context.dataStore.edit { it[Keys.QURAN_SHOW_TRANSLATION] = show }
    }

    suspend fun setQiblaHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.QIBLA_HAPTIC] = enabled }
    }

    suspend fun setTasbihTarget(target: Int) {
        context.dataStore.edit { it[Keys.TASBIH_TARGET] = target }
    }

    suspend fun setTasbihHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TASBIH_HAPTIC] = enabled }
    }
}
