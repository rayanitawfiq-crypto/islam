package com.example.domain.notifications

import androidx.annotation.StringRes
import com.example.R
import com.example.domain.prayer.PrayerId

enum class PrayerAlertMode(@StringRes val labelRes: Int) {
    ADHAN(R.string.alert_mode_adhan),
    DEFAULT(R.string.alert_mode_default),
    SILENT(R.string.alert_mode_silent),
    OFF(R.string.alert_mode_off)
}

enum class SoundCategory {
    TONE,
    ADHAN
}

enum class AdhanSoundId(
    val rawResName: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val category: SoundCategory,
    val isSpecial: Boolean = false
) {
    TONE_1("tone_1", R.string.sound_tone_1, R.string.sound_sub_tone_1, SoundCategory.TONE),
    TONE_2("tone_2", R.string.sound_tone_2, R.string.sound_sub_tone_2, SoundCategory.TONE),
    TONE_3("tone_3", R.string.sound_tone_3, R.string.sound_sub_tone_3, SoundCategory.TONE),
    TONE_4("tone_4", R.string.sound_tone_4, R.string.sound_sub_tone_4, SoundCategory.TONE),
    TONE_5("tone_5", R.string.sound_tone_5, R.string.sound_sub_tone_5, SoundCategory.TONE),
    TONE_6("tone_6", R.string.sound_tone_6, R.string.sound_sub_tone_6, SoundCategory.TONE),

    MAKKAH("adhan_makkah", R.string.sound_adhan_1, R.string.sound_sub_makkah, SoundCategory.ADHAN, isSpecial = true),
    MADINAH("adhan_madinah", R.string.sound_adhan_2, R.string.sound_sub_madinah, SoundCategory.ADHAN, isSpecial = true),
    FAJR_SPECIAL("adhan_fajr", R.string.sound_adhan_3, R.string.sound_sub_fajr, SoundCategory.ADHAN, isSpecial = true),
    ALAFASY("adhan_alafasy", R.string.sound_adhan_4, R.string.sound_sub_alafasy, SoundCategory.ADHAN),
    QATAMI("adhan_qatami", R.string.sound_adhan_5, R.string.sound_sub_qatami, SoundCategory.ADHAN),
    ZAHRANI("adhan_zahrani", R.string.sound_adhan_6, R.string.sound_sub_zahrani, SoundCategory.ADHAN),
    NAFEES("adhan_nafees", R.string.sound_adhan_7, R.string.sound_sub_nafees, SoundCategory.ADHAN),
    ALAFASY_FAJR("adhan_alafasy_fajr", R.string.sound_adhan_8, R.string.sound_sub_alafasy_fajr, SoundCategory.ADHAN, isSpecial = true),
    HAMATHANI("adhan_hamathani", R.string.sound_adhan_9, R.string.sound_sub_hamathani, SoundCategory.ADHAN),
    IMADI("adhan_imadi", R.string.sound_adhan_10, R.string.sound_sub_imadi, SoundCategory.ADHAN),
    OZCAN("adhan_ozcan", R.string.sound_adhan_11, R.string.sound_sub_ozcan, SoundCategory.ADHAN),
    ALAFASY_DUBAI("adhan_alafasy_2", R.string.sound_adhan_12, R.string.sound_sub_alafasy_2, SoundCategory.ADHAN),
    SLIMANE("adhan_slimane", R.string.sound_adhan_13, R.string.sound_sub_slimane, SoundCategory.ADHAN)
}

data class PrayerNotificationConfig(
    val mode: PrayerAlertMode = PrayerAlertMode.ADHAN,
    val soundId: AdhanSoundId = AdhanSoundId.MAKKAH
)

data class NotificationPreferences(
    val masterMute: Boolean = false,
    val prePrayerReminderMinutes: Int = 0,
    val perPrayer: Map<PrayerId, PrayerNotificationConfig> = defaultPerPrayerMap()
) {
    fun configFor(id: PrayerId): PrayerNotificationConfig =
        perPrayer[id] ?: defaultConfigFor(id)

    companion object {
        fun defaultConfigFor(id: PrayerId): PrayerNotificationConfig = when (id) {
            PrayerId.SUNRISE -> PrayerNotificationConfig(
                mode = PrayerAlertMode.SILENT,
                soundId = AdhanSoundId.MAKKAH
            )
            PrayerId.FAJR -> PrayerNotificationConfig(
                mode = PrayerAlertMode.ADHAN,
                soundId = AdhanSoundId.FAJR_SPECIAL
            )
            else -> PrayerNotificationConfig(
                mode = PrayerAlertMode.ADHAN,
                soundId = AdhanSoundId.MAKKAH
            )
        }

        fun defaultPerPrayerMap(): Map<PrayerId, PrayerNotificationConfig> =
            PrayerId.entries.associateWith { defaultConfigFor(it) }
    }
}
