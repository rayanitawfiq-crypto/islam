package com.example.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.IslamApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.notifications.PrayerAlertMode
import com.example.domain.prayer.PrayerId
import com.example.widget.PrayerGlanceWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as IslamApplication
        NotificationChannels.ensureCreated(app)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app.container.preferencesRepository.preferencesFlow.first()
                val prayerId = runCatching {
                    PrayerId.valueOf(intent.getStringExtra(EXTRA_PRAYER_ID) ?: PrayerId.FAJR.name)
                }.getOrDefault(PrayerId.FAJR)

                when (intent.action) {
                    ACTION_PRE_PRAYER_REMINDER -> {
                        if (!prefs.notifications.masterMute) {
                            postStandardNotification(
                                context = app,
                                channelId = NotificationChannels.CHANNEL_PRE_REMINDER,
                                notificationId = 3100 + prayerId.ordinal,
                                title = app.getString(
                                    R.string.notif_pre_title,
                                    app.getString(prayerId.labelRes),
                                    prefs.notifications.prePrayerReminderMinutes
                                ),
                                body = prefs.selectedLocation.cityName
                            )
                        }
                        app.container.alarmScheduler.rescheduleAll(prefs)
                    }

                    ACTION_PRAYER_ALARM, ACTION_TEST_ALARM -> {
                        val isTest = intent.action == ACTION_TEST_ALARM
                        val config = prefs.notifications.configFor(prayerId)
                        val effectiveMode = if (prefs.notifications.masterMute && !isTest) {
                            PrayerAlertMode.SILENT
                        } else {
                            config.mode
                        }

                        when (effectiveMode) {
                            PrayerAlertMode.ADHAN -> {
                                val started = runCatching {
                                    AdhanPlaybackController.startAdhanPlayback(
                                        context = app,
                                        prayerId = prayerId,
                                        soundId = config.soundId,
                                        isPreview = isTest
                                    )
                                }.isSuccess
                                if (!started) {
                                    postStandardNotification(
                                        context = app,
                                        channelId = NotificationChannels.channelIdForSound(config.soundId),
                                        notificationId = 3000 + prayerId.ordinal,
                                        title = app.getString(
                                            R.string.notif_prayer_title,
                                            app.getString(prayerId.labelRes)
                                        ),
                                        body = "${prefs.selectedLocation.cityName} · ${app.getString(config.soundId.subtitleRes)}"
                                    )
                                }
                            }
                            PrayerAlertMode.DEFAULT -> {
                                val toneChannel = if (config.soundId.category == com.example.domain.notifications.SoundCategory.TONE) {
                                    NotificationChannels.channelIdForSound(config.soundId)
                                } else {
                                    NotificationChannels.channelIdForSound(com.example.domain.notifications.AdhanSoundId.TONE_1)
                                }
                                postStandardNotification(
                                    context = app,
                                    channelId = toneChannel,
                                    notificationId = 3000 + prayerId.ordinal,
                                    title = app.getString(
                                        R.string.notif_prayer_title,
                                        app.getString(prayerId.labelRes)
                                    ),
                                    body = prefs.selectedLocation.cityName
                                )
                            }
                            PrayerAlertMode.SILENT -> {
                                postStandardNotification(
                                    context = app,
                                    channelId = NotificationChannels.CHANNEL_SILENT,
                                    notificationId = 3000 + prayerId.ordinal,
                                    title = app.getString(
                                        R.string.notif_prayer_title,
                                        app.getString(prayerId.labelRes)
                                    ),
                                    body = prefs.selectedLocation.cityName
                                )
                            }
                            PrayerAlertMode.OFF -> Unit
                        }

                        if (!isTest) {
                            app.container.alarmScheduler.rescheduleAll(prefs)
                            PrayerGlanceWidget.requestUpdate(app)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postStandardNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ms_mosque)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()

        context.getSystemService(NotificationManager::class.java)?.notify(notificationId, notif)
    }

    companion object {
        const val ACTION_PRAYER_ALARM = "com.example.action.PRAYER_ALARM"
        const val ACTION_PRE_PRAYER_REMINDER = "com.example.action.PRE_PRAYER_REMINDER"
        const val ACTION_TEST_ALARM = "com.example.action.TEST_ALARM"
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
    }
}
