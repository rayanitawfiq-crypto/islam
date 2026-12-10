package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.example.R
import com.example.domain.notifications.AdhanSoundId
import com.example.domain.notifications.SoundCategory

object NotificationChannels {
    const val CHANNEL_ADHAN_PLAYBACK = "prayer_adhan_playback"
    const val CHANNEL_DEFAULT = "prayer_default"
    const val CHANNEL_SILENT = "prayer_silent"
    const val CHANNEL_PRE_REMINDER = "prayer_pre_reminder"
    const val CHANNEL_QURAN_AUDIO = "quran_audio_playback"

    fun channelIdForSound(soundId: AdhanSoundId): String = "prayer_sound_${soundId.rawResName}"

    fun ensureCreated(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val adhanChannel = NotificationChannel(
            CHANNEL_ADHAN_PLAYBACK,
            context.getString(R.string.channel_adhan_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_adhan_desc)
            setSound(null, null)
            enableVibration(true)
        }

        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val defaultAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val defaultChannel = NotificationChannel(
            CHANNEL_DEFAULT,
            context.getString(R.string.channel_default_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_default_desc)
            setSound(defaultSoundUri, defaultAttrs)
            enableVibration(true)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_SILENT,
            context.getString(R.string.channel_silent_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_silent_desc)
            setSound(null, null)
            enableVibration(false)
        }

        val preReminderChannel = NotificationChannel(
            CHANNEL_PRE_REMINDER,
            context.getString(R.string.channel_pre_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_pre_desc)
            setSound(defaultSoundUri, defaultAttrs)
        }

        val quranChannel = NotificationChannel(
            CHANNEL_QURAN_AUDIO,
            context.getString(R.string.nav_quran),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setSound(null, null)
            enableVibration(false)
        }

        val soundChannels = AdhanSoundId.entries.map { sound ->
            val resolved = AdhanAudioResolver.resolve(context, sound)
            val attrs = if (sound.category == SoundCategory.ADHAN) alarmAttrs else defaultAttrs
            NotificationChannel(
                channelIdForSound(sound),
                context.getString(sound.titleRes),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(sound.subtitleRes)
                setSound(resolved.uri, attrs)
                enableVibration(true)
            }
        }

        manager.createNotificationChannels(
            listOf(adhanChannel, defaultChannel, silentChannel, preReminderChannel, quranChannel) + soundChannels
        )
    }
}
