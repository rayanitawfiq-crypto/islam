package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.data.preferences.UserPreferences
import com.example.domain.notifications.PrayerAlertMode
import com.example.domain.prayer.PrayerId
import com.example.domain.prayer.PrayerTimeCalculator
import java.time.Instant
import java.util.Locale

data class ScheduledAlarmSpec(
    val prayerId: PrayerId,
    val triggerAtMillis: Long,
    val isPreReminder: Boolean
)

class NextAlarmPlanner(private val calculator: PrayerTimeCalculator) {
    fun computeNextAlarms(
        now: Instant,
        preferences: UserPreferences
    ): List<ScheduledAlarmSpec> {
        val today = calculator.calculateDaySchedule(now, preferences, Locale.ENGLISH)
        val tomorrowNow = now.plusSeconds(86_400L)
        val tomorrow = calculator.calculateDaySchedule(tomorrowNow, preferences, Locale.ENGLISH)
        val allEntries = today.entries + tomorrow.entries
        val nowMillis = now.toEpochMilli()
        val preMinutes = preferences.notifications.prePrayerReminderMinutes

        val results = mutableListOf<ScheduledAlarmSpec>()

        val nextMain = allEntries.firstOrNull { entry ->
            val mode = preferences.notifications.configFor(entry.id).mode
            mode != PrayerAlertMode.OFF && entry.instant.toEpochMilli() > nowMillis + 1_000L
        }
        if (nextMain != null) {
            results += ScheduledAlarmSpec(
                prayerId = nextMain.id,
                triggerAtMillis = nextMain.instant.toEpochMilli(),
                isPreReminder = false
            )
        }

        if (preMinutes > 0) {
            val preOffsetMs = preMinutes * 60_000L
            val nextPre = allEntries.firstOrNull { entry ->
                val mode = preferences.notifications.configFor(entry.id).mode
                mode != PrayerAlertMode.OFF &&
                    (entry.instant.toEpochMilli() - preOffsetMs) > nowMillis + 1_000L
            }
            if (nextPre != null) {
                results += ScheduledAlarmSpec(
                    prayerId = nextPre.id,
                    triggerAtMillis = nextPre.instant.toEpochMilli() - preOffsetMs,
                    isPreReminder = true
                )
            }
        }

        return results
    }

    fun computeUpcoming24hAlarms(
        now: Instant,
        preferences: UserPreferences
    ): List<ScheduledAlarmSpec> {
        val today = calculator.calculateDaySchedule(now, preferences, Locale.ENGLISH)
        val tomorrowNow = now.plusSeconds(86_400L)
        val tomorrow = calculator.calculateDaySchedule(tomorrowNow, preferences, Locale.ENGLISH)
        val allEntries = today.entries + tomorrow.entries
        val nowMillis = now.toEpochMilli()
        val horizonMillis = nowMillis + 86_400_000L
        val preMinutes = preferences.notifications.prePrayerReminderMinutes
        val preOffsetMs = preMinutes * 60_000L

        val mainByPrayer = linkedMapOf<PrayerId, ScheduledAlarmSpec>()
        val preByPrayer = linkedMapOf<PrayerId, ScheduledAlarmSpec>()

        for (entry in allEntries) {
            val mode = preferences.notifications.configFor(entry.id).mode
            if (mode == PrayerAlertMode.OFF) continue

            val triggerMs = entry.instant.toEpochMilli()
            if (triggerMs > nowMillis + 1_000L && triggerMs <= horizonMillis && !mainByPrayer.containsKey(entry.id)) {
                mainByPrayer[entry.id] = ScheduledAlarmSpec(
                    prayerId = entry.id,
                    triggerAtMillis = triggerMs,
                    isPreReminder = false
                )
            }

            if (preMinutes > 0) {
                val preMs = triggerMs - preOffsetMs
                if (preMs > nowMillis + 1_000L && preMs <= horizonMillis && !preByPrayer.containsKey(entry.id)) {
                    preByPrayer[entry.id] = ScheduledAlarmSpec(
                        prayerId = entry.id,
                        triggerAtMillis = preMs,
                        isPreReminder = true
                    )
                }
            }
        }

        return mainByPrayer.values.toList() + preByPrayer.values.toList()
    }
}

class PrayerAlarmScheduler(
    private val context: Context,
    calculator: PrayerTimeCalculator
) {
    private val planner = NextAlarmPlanner(calculator)

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

    fun canScheduleExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun rescheduleAll(preferences: UserPreferences, now: Instant = Instant.now()) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        cancelAll(am)

        val specs = planner.computeUpcoming24hAlarms(now, preferences)
        for (spec in specs) {
            val pendingIntent = buildAlarmPendingIntent(spec.prayerId, spec.isPreReminder)
            val isAdhanMainAlarm = !spec.isPreReminder &&
                !preferences.notifications.masterMute &&
                preferences.notifications.configFor(spec.prayerId).mode == PrayerAlertMode.ADHAN
            scheduleSingle(am, spec.triggerAtMillis, pendingIntent, useAlarmClock = isAdhanMainAlarm)
        }
    }

    fun scheduleTestAlarmInSeconds(seconds: Int, prayerId: PrayerId = PrayerId.DHUHR) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_TEST_ALARM
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, prayerId.name)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_TEST_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSingle(am, System.currentTimeMillis() + seconds * 1000L, pi, useAlarmClock = true)
    }

    private fun scheduleSingle(
        am: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        useAlarmClock: Boolean = false
    ) {
        if (canScheduleExactAlarms()) {
            if (useAlarmClock) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    REQ_SHOW_APP,
                    Intent(context, com.example.MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), pendingIntent)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelAll(am: AlarmManager) {
        PrayerId.entries.forEach { id ->
            am.cancel(buildAlarmPendingIntent(id, isPreReminder = false))
            am.cancel(buildAlarmPendingIntent(id, isPreReminder = true))
        }
    }

    private fun buildAlarmPendingIntent(
        prayerId: PrayerId,
        isPreReminder: Boolean
    ): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = if (isPreReminder) {
                PrayerAlarmReceiver.ACTION_PRE_PRAYER_REMINDER
            } else {
                PrayerAlarmReceiver.ACTION_PRAYER_ALARM
            }
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, prayerId.name)
        }
        val reqCode = if (isPreReminder) 1100 + prayerId.ordinal else 1000 + prayerId.ordinal
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val REQ_TEST_ALARM = 1999
        private const val REQ_SHOW_APP = 1998
    }
}
