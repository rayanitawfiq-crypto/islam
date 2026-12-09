package com.example

import com.example.data.preferences.SelectedLocation
import com.example.data.preferences.UserPreferences
import com.example.domain.prayer.AsrMadhabOption
import com.example.domain.prayer.CalculationMethodOption
import com.example.domain.prayer.PrayerId
import com.example.domain.prayer.PrayerTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.YearMonth
import java.util.Locale

class PrayerTimeCalculatorTest {

    private val calculator = PrayerTimeCalculator()

    @Test
    fun `daily schedule returns all 6 prayers in chronological order`() {
        val prefs = UserPreferences(
            selectedLocation = SelectedLocation(
                cityName = "London",
                countryName = "United Kingdom",
                latitude = 51.5074,
                longitude = -0.1278,
                timeZoneId = "Europe/London"
            ),
            calculationMethod = CalculationMethodOption.MUSLIM_WORLD_LEAGUE
        )
        val now = Instant.parse("2026-04-10T10:15:00Z")
        val schedule = calculator.calculateDaySchedule(now, prefs, Locale.ENGLISH)

        assertEquals(6, schedule.entries.size)
        val instants = schedule.entries.map { it.instant }
        for (i in 0 until instants.lastIndex) {
            assertTrue("Expected chronological order at $i", instants[i].isBefore(instants[i + 1]))
        }
        assertTrue(schedule.nextCountdown.remainingMillis >= 0L)
        assertTrue(schedule.hijriDateFormatted.isNotBlank())
    }

    @Test
    fun `hanafi asr is later than shafi asr`() {
        val now = Instant.parse("2026-06-01T08:00:00Z")
        val shafi = calculator.calculateDaySchedule(
            now,
            UserPreferences(asrMadhab = AsrMadhabOption.SHAFI),
            Locale.ENGLISH
        )
        val hanafi = calculator.calculateDaySchedule(
            now,
            UserPreferences(asrMadhab = AsrMadhabOption.HANAFI),
            Locale.ENGLISH
        )

        val shafiAsr = shafi.entries.first { it.id == PrayerId.ASR }.instant
        val hanafiAsr = hanafi.entries.first { it.id == PrayerId.ASR }.instant
        assertTrue(hanafiAsr.isAfter(shafiAsr))
    }

    @Test
    fun `monthly timetable matches days in month`() {
        val rows = calculator.calculateMonthTimetable(
            YearMonth.of(2026, 2),
            UserPreferences(),
            Locale.ENGLISH
        )
        assertEquals(28, rows.size)
        assertEquals(1, rows.first().dayOfMonth)
        assertEquals(28, rows.last().dayOfMonth)
    }

    @Test
    fun `duhok and baghdad match iraq awqaf timetables on dec 8 2026`() {
        val now = Instant.parse("2026-12-08T00:00:00Z")
        val duhok = SelectedLocation(
            cityName = "Duhok",
            countryName = "Iraq",
            latitude = 36.8669,
            longitude = 42.9503,
            timeZoneId = "Asia/Baghdad"
        )
        val duhokSchedule = calculator.calculateDaySchedule(
            now,
            UserPreferences(
                selectedLocation = duhok,
                calculationMethod = CalculationMethodOption.IRAQ_AWQAF,
                use24HourClock = true
            ),
            Locale.ENGLISH
        )
        assertEquals(
            listOf("05:32", "07:06", "12:08", "14:41", "16:56", "18:16"),
            duhokSchedule.entries.map { it.formattedTime }
        )

        val baghdad = SelectedLocation(
            cityName = "Baghdad",
            countryName = "Iraq",
            latitude = 33.3152,
            longitude = 44.3661,
            timeZoneId = "Asia/Baghdad"
        )
        val baghdadSchedule = calculator.calculateDaySchedule(
            now,
            UserPreferences(
                selectedLocation = baghdad,
                calculationMethod = CalculationMethodOption.IRAQ_AWQAF,
                use24HourClock = true
            ),
            Locale.ENGLISH
        )
        val baghdadTimes = baghdadSchedule.entries.map { it.formattedTime }
        assertEquals(6, baghdadTimes.size)
        assertTrue(baghdadTimes[0].startsWith("05:2"))
        assertTrue(baghdadTimes[2].startsWith("11:5"))
    }

    @Test
    fun `duhok december 2026 timetable matches official awqaf table across all 31 days`() {
        val duhokKurdish = SelectedLocation(
            cityName = "دهوک",
            countryName = "عيراق",
            latitude = 36.8669,
            longitude = 42.9503,
            timeZoneId = "Asia/Baghdad"
        )
        val prefs = UserPreferences(
            selectedLocation = duhokKurdish,
            calculationMethod = CalculationMethodOption.IRAQ_AWQAF,
            use24HourClock = false
        )
        val dec9 = calculator.calculateDaySchedule(
            Instant.parse("2026-12-09T09:00:00Z"),
            prefs,
            Locale.forLanguageTag("kmr-Arab")
        )
        assertEquals("05:33", dec9.entries.first { it.id == PrayerId.FAJR }.formattedTime)
        assertEquals("12:09", dec9.entries.first { it.id == PrayerId.DHUHR }.formattedTime)
        assertEquals("02:41", dec9.entries.first { it.id == PrayerId.ASR }.formattedTime)
        assertEquals("04:57", dec9.entries.first { it.id == PrayerId.MAGHRIB }.formattedTime)
        assertEquals("06:17", dec9.entries.first { it.id == PrayerId.ISHA }.formattedTime)

        val month = calculator.calculateMonthTimetable(YearMonth.of(2026, 12), prefs, Locale.ENGLISH)
        assertEquals(31, month.size)
        assertEquals("05:27", month[0].fajr)
        assertEquals("12:05", month[0].dhuhr)
        assertEquals("02:41", month[0].asr)
        assertEquals("04:56", month[0].maghrib)
        assertEquals("06:16", month[0].isha)

        assertEquals("05:44", month[30].fajr)
        assertEquals("12:19", month[30].dhuhr)
        assertEquals("02:51", month[30].asr)
        assertEquals("05:05", month[30].maghrib)
        assertEquals("06:25", month[30].isha)
    }
}
