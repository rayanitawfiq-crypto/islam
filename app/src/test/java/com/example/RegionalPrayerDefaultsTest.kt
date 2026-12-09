package com.example

import com.example.data.location.CityCatalogItem
import com.example.data.location.CitySearchNormalizer
import com.example.data.preferences.LocationSourceMode
import com.example.data.preferences.SelectedLocation
import com.example.data.preferences.UserPreferences
import com.example.domain.prayer.CalculationMethodOption
import com.example.domain.prayer.HighLatitudeOption
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.domain.prayer.RegionalPrayerDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.Locale

class RegionalPrayerDefaultsTest {

    @Test
    fun iraqUkWalesScotlandEuropeUsReturnAuthoritativeRules() {
        val duhok = SelectedLocation(LocationSourceMode.MANUAL, "دهوك", "Iraq", 36.8669, 42.9503, "Asia/Baghdad")
        val cardiff = SelectedLocation(LocationSourceMode.MANUAL, "Cardiff", "Wales (UK)", 51.4816, -3.1791, "Europe/London")
        val edinburgh = SelectedLocation(LocationSourceMode.MANUAL, "Edinburgh", "Scotland (UK)", 55.9533, -3.1883, "Europe/London")
        val berlin = SelectedLocation(LocationSourceMode.MANUAL, "Berlin", "Germany", 52.5200, 13.4050, "Europe/Berlin")
        val newYork = SelectedLocation(LocationSourceMode.MANUAL, "New York", "United States", 40.7128, -74.0060, "America/New_York")

        assertEquals(CalculationMethodOption.IRAQ_AWQAF, RegionalPrayerDefaults.recommendedMethod(duhok))
        assertEquals(HighLatitudeOption.MIDDLE_OF_THE_NIGHT, RegionalPrayerDefaults.recommendedHighLatitudeRule(duhok))

        assertEquals(CalculationMethodOption.MUSLIM_WORLD_LEAGUE, RegionalPrayerDefaults.recommendedMethod(cardiff))
        assertEquals(HighLatitudeOption.TWILIGHT_ANGLE, RegionalPrayerDefaults.recommendedHighLatitudeRule(cardiff))

        assertEquals(CalculationMethodOption.MUSLIM_WORLD_LEAGUE, RegionalPrayerDefaults.recommendedMethod(edinburgh))
        assertEquals(HighLatitudeOption.TWILIGHT_ANGLE, RegionalPrayerDefaults.recommendedHighLatitudeRule(edinburgh))

        assertEquals(CalculationMethodOption.MUSLIM_WORLD_LEAGUE, RegionalPrayerDefaults.recommendedMethod(berlin))
        assertEquals(HighLatitudeOption.TWILIGHT_ANGLE, RegionalPrayerDefaults.recommendedHighLatitudeRule(berlin))

        assertEquals(CalculationMethodOption.NORTH_AMERICA, RegionalPrayerDefaults.recommendedMethod(newYork))
        assertEquals(HighLatitudeOption.MIDDLE_OF_THE_NIGHT, RegionalPrayerDefaults.recommendedHighLatitudeRule(newYork))
    }

    @Test
    fun kurdishAndGlobalSearchNormalizerMatchesVariants() {
        val sample = listOf(
            CityCatalogItem("Erbil", "هەولێر", "أربيل", "Iraq", "عيراق", 36.1911, 44.0092, "Asia/Baghdad", true, "hawler kurdistan"),
            CityCatalogItem("Duhok", "دهوك", "دهوك", "Iraq", "عيراق", 36.8669, 42.9503, "Asia/Baghdad", true, "duhok دهوک دهۆک"),
            CityCatalogItem("Zakho", "زاخو", "زاخو", "Iraq", "عيراق", 37.1436, 42.6858, "Asia/Baghdad", true, "زاخۆ"),
            CityCatalogItem("Cardiff", "کاردیف", "كارديف", "Wales (UK)", "وێلس · بریتانیا", 51.4816, -3.1791, "Europe/London", false, "wales uk"),
            CityCatalogItem("Edinburgh", "ئێدینبۆرۆ", "إدنبرة", "Scotland (UK)", "سکوتلەندا · بریتانیا", 55.9533, -3.1883, "Europe/London", false, "scotland uk"),
            CityCatalogItem("New York", "نیویۆرک", "نيويورك", "United States", "ئەمریکا", 40.7128, -74.0060, "America/New_York", false, "usa america")
        )

        val duhokHits = CitySearchNormalizer.filterAndRank(sample, "دهوک")
        assertEquals("Duhok", duhokHits.first().name)

        val zakhoHits = CitySearchNormalizer.filterAndRank(sample, "زاخۆ")
        assertEquals("Zakho", zakhoHits.first().name)

        val walesHits = CitySearchNormalizer.filterAndRank(sample, "wales")
        assertEquals(listOf("Cardiff"), walesHits.map { it.name })

        val scotlandHits = CitySearchNormalizer.filterAndRank(sample, "سکوتلەندا")
        assertEquals(listOf("Edinburgh"), scotlandHits.map { it.name })

        val iraqHits = CitySearchNormalizer.filterAndRank(sample, "عیراق")
        assertEquals(3, iraqHits.size)
    }

    @Test
    fun worldwidePrayerTimesAreChronologicallyValid() {
        val calc = PrayerTimeCalculator()
        val now = Instant.parse("2026-06-15T12:00:00Z")
        val testCities = listOf(
            SelectedLocation(LocationSourceMode.MANUAL, "دهوك", "Iraq", 36.8669, 42.9503, "Asia/Baghdad"),
            SelectedLocation(LocationSourceMode.MANUAL, "Cardiff", "Wales (UK)", 51.4816, -3.1791, "Europe/London"),
            SelectedLocation(LocationSourceMode.MANUAL, "Edinburgh", "Scotland (UK)", 55.9533, -3.1883, "Europe/London"),
            SelectedLocation(LocationSourceMode.MANUAL, "Berlin", "Germany", 52.5200, 13.4050, "Europe/Berlin"),
            SelectedLocation(LocationSourceMode.MANUAL, "New York", "United States", 40.7128, -74.0060, "America/New_York")
        )
        for (loc in testCities) {
            val prefs = UserPreferences(
                selectedLocation = loc,
                calculationMethod = RegionalPrayerDefaults.recommendedMethod(loc),
                highLatitudeRule = RegionalPrayerDefaults.recommendedHighLatitudeRule(loc)
            )
            val sched = calc.calculateDaySchedule(now, prefs, Locale.US)
            assertEquals(6, sched.entries.size)
            for (i in 0 until sched.entries.lastIndex) {
                assertTrue(
                    "${loc.cityName} prayer ${sched.entries[i].id} must precede ${sched.entries[i + 1].id}",
                    sched.entries[i].instant.isBefore(sched.entries[i + 1].instant)
                )
            }
        }
    }
}
