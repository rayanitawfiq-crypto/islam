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

enum class AdhanSoundId(
    val rawResName: String,
    @StringRes val titleRes: Int
) {
    MAKKAH("adhan_makkah", R.string.sound_adhan_makkah),
    MADINAH("adhan_madinah", R.string.sound_adhan_madinah),
    FAJR_SPECIAL("adhan_fajr", R.string.sound_adhan_fajr)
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
