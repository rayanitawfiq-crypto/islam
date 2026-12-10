package com.example

import com.example.data.preferences.UserPreferences
import com.example.domain.notifications.AdhanSoundId
import com.example.domain.notifications.NotificationPreferences
import com.example.domain.notifications.PrayerAlertMode
import com.example.domain.notifications.PrayerNotificationConfig
import com.example.domain.notifications.SoundCategory
import com.example.domain.prayer.PrayerId
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.notifications.NextAlarmPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class NextAlarmPlannerTest {

    private val calculator = PrayerTimeCalculator()
    private val planner = NextAlarmPlanner(calculator)

    @Test
    fun `skips OFF prayers and includes pre-reminder when enabled`() {
        val allOffExceptMaghrib = PrayerId.entries.associateWith { id ->
            PrayerNotificationConfig(
                mode = if (id == PrayerId.MAGHRIB) PrayerAlertMode.ADHAN else PrayerAlertMode.OFF
            )
        }
        val prefs = UserPreferences(
            notifications = NotificationPreferences(
                masterMute = false,
                prePrayerReminderMinutes = 15,
                perPrayer = allOffExceptMaghrib
            )
        )
        val now = Instant.parse("2026-04-10T01:00:00Z")
        val alarms = planner.computeNextAlarms(now, prefs)

        assertEquals(2, alarms.size)
        assertEquals(PrayerId.MAGHRIB, alarms[0].prayerId)
        assertEquals(false, alarms[0].isPreReminder)
        assertEquals(PrayerId.MAGHRIB, alarms[1].prayerId)
        assertEquals(true, alarms[1].isPreReminder)
        assertEquals(15 * 60_000L, alarms[0].triggerAtMillis - alarms[1].triggerAtMillis)
    }

    @Test
    fun `returns empty when all prayers are off`() {
        val allOff = PrayerId.entries.associateWith {
            PrayerNotificationConfig(mode = PrayerAlertMode.OFF)
        }
        val prefs = UserPreferences(
            notifications = NotificationPreferences(perPrayer = allOff)
        )
        val alarms = planner.computeNextAlarms(Instant.parse("2026-04-10T01:00:00Z"), prefs)
        assertTrue(alarms.isEmpty())
    }

    @Test
    fun `sound catalog includes 13 famous adhans and 6 distinct tones`() {
        val adhans = AdhanSoundId.entries.filter { it.category == SoundCategory.ADHAN }
        val tones = AdhanSoundId.entries.filter { it.category == SoundCategory.TONE }
        assertEquals(13, adhans.size)
        assertEquals(6, tones.size)
        assertEquals(19, AdhanSoundId.entries.map { it.rawResName }.toSet().size)
        assertTrue(adhans.any { it.isSpecial })
    }
}
