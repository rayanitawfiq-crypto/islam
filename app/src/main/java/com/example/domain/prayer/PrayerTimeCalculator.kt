package com.example.domain.prayer

import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import com.example.data.preferences.UserPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class PrayerTimeCalculator {

    fun calculateDaySchedule(
        now: Instant,
        preferences: UserPreferences,
        locale: Locale
    ): DailyPrayerSchedule {
        val zoneId = runCatching { ZoneId.of(preferences.selectedLocation.timeZoneId) }
            .getOrDefault(ZoneId.systemDefault())
        val today = now.atZone(zoneId).toLocalDate()
        val coordinates = Coordinates(
            preferences.selectedLocation.latitude,
            preferences.selectedLocation.longitude
        )

        val params = buildParameters(preferences)
        val todayInstants = computeDayInstants(today, zoneId, coordinates, params, preferences)
        val tomorrow = today.plusDays(1)
        val tomorrowInstants = computeDayInstants(tomorrow, zoneId, coordinates, params, preferences)
        val yesterday = today.minusDays(1)
        val yesterdayInstants = computeDayInstants(yesterday, zoneId, coordinates, params, preferences)

        // Format prayer times cleanly as hh:mm (or HH:mm) with Western digits for crisp readability
        val numLocale = Locale.US
        val timeFormatter = DateTimeFormatter.ofPattern(
            if (preferences.use24HourClock) "HH:mm" else "hh:mm",
            numLocale
        ).withZone(zoneId)
        val clockFormatter = DateTimeFormatter.ofPattern(
            if (preferences.use24HourClock) "HH:mm:ss" else "hh:mm:ss",
            numLocale
        ).withZone(zoneId)

        val todayPairs = listOf(
            PrayerId.FAJR to todayInstants.getValue(PrayerId.FAJR),
            PrayerId.SUNRISE to todayInstants.getValue(PrayerId.SUNRISE),
            PrayerId.DHUHR to todayInstants.getValue(PrayerId.DHUHR),
            PrayerId.ASR to todayInstants.getValue(PrayerId.ASR),
            PrayerId.MAGHRIB to todayInstants.getValue(PrayerId.MAGHRIB),
            PrayerId.ISHA to todayInstants.getValue(PrayerId.ISHA)
        )

        val nowMillis = now.toEpochMilli()
        val nextIndex = todayPairs.indexOfFirst { it.second.toEpochMilli() > nowMillis }

        val currentPrayerId: PrayerId
        val nextPrayerId: PrayerId
        val nextInstant: Instant
        val prevInstant: Instant
        val isTomorrow: Boolean

        when {
            nextIndex == 0 -> {
                currentPrayerId = PrayerId.ISHA
                nextPrayerId = PrayerId.FAJR
                nextInstant = todayPairs[0].second
                prevInstant = yesterdayInstants.getValue(PrayerId.ISHA)
                isTomorrow = false
            }
            nextIndex > 0 -> {
                currentPrayerId = todayPairs[nextIndex - 1].first
                nextPrayerId = todayPairs[nextIndex].first
                nextInstant = todayPairs[nextIndex].second
                prevInstant = todayPairs[nextIndex - 1].second
                isTomorrow = false
            }
            else -> {
                currentPrayerId = PrayerId.ISHA
                nextPrayerId = PrayerId.FAJR
                nextInstant = tomorrowInstants.getValue(PrayerId.FAJR)
                prevInstant = todayPairs.last().second
                isTomorrow = true
            }
        }

        val totalSpan = (nextInstant.toEpochMilli() - prevInstant.toEpochMilli()).coerceAtLeast(1L)
        val elapsed = (nowMillis - prevInstant.toEpochMilli()).coerceIn(0L, totalSpan)
        val remaining = (nextInstant.toEpochMilli() - nowMillis).coerceAtLeast(0L)

        val entries = todayPairs.map { (id, instant) ->
            PrayerTimeEntry(
                id = id,
                instant = instant,
                formattedTime = timeFormatter.format(instant),
                isCurrent = id == currentPrayerId,
                isNext = !isTomorrow && id == nextPrayerId
            )
        }

        val gregorianFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale)
        val weekdayName = DateTimeFormatter.ofPattern("EEEE", locale).format(today)
        val dateNum = DateTimeFormatter.ofPattern("dd-MM-yyyy", numLocale).format(today)
        val monthName = DateTimeFormatter.ofPattern("MMMM", locale).format(today)

        return DailyPrayerSchedule(
            date = today,
            hijriDateFormatted = HijriCalendarHelper.formatFullHijriDate(
                gregorianDate = today,
                offsetDays = preferences.hijriOffsetDays,
                locale = locale
            ),
            hijriDashedFormatted = HijriCalendarHelper.formatDashedHijriDate(
                gregorianDate = today,
                offsetDays = preferences.hijriOffsetDays,
                locale = locale
            ),
            gregorianDateFormatted = today.format(gregorianFormatter),
            gregorianWeekdayAndDate = "$weekdayName $dateNum",
            currentClockFormatted = clockFormatter.format(now),
            monthNameFormatted = monthName,
            entries = entries,
            nextCountdown = NextPrayerCountdown(
                previousPrayerId = currentPrayerId,
                previousPrayerTimeFormatted = timeFormatter.format(prevInstant),
                nextPrayerId = nextPrayerId,
                nextPrayerTimeFormatted = timeFormatter.format(nextInstant),
                isTomorrow = isTomorrow,
                remainingMillis = remaining,
                progressFraction = (elapsed.toFloat() / totalSpan.toFloat()).coerceIn(0f, 1f)
            )
        )
    }

    fun calculateMonthTimetable(
        yearMonth: YearMonth,
        preferences: UserPreferences,
        locale: Locale
    ): List<MonthlyDayRow> {
        val zoneId = runCatching { ZoneId.of(preferences.selectedLocation.timeZoneId) }
            .getOrDefault(ZoneId.systemDefault())
        val today = LocalDate.now(zoneId)
        val coordinates = Coordinates(
            preferences.selectedLocation.latitude,
            preferences.selectedLocation.longitude
        )
        val params = buildParameters(preferences)
        val fmt = DateTimeFormatter.ofPattern(
            if (preferences.use24HourClock) "HH:mm" else "hh:mm",
            Locale.US
        ).withZone(zoneId)

        return (1..yearMonth.lengthOfMonth()).map { day ->
            val date = yearMonth.atDay(day)
            val dayInstants = computeDayInstants(date, zoneId, coordinates, params, preferences)
            MonthlyDayRow(
                date = date,
                dayOfMonth = day,
                hijriDayLabel = HijriCalendarHelper.formatShortHijriDay(date, preferences.hijriOffsetDays),
                fajr = fmt.format(dayInstants.getValue(PrayerId.FAJR)),
                sunrise = fmt.format(dayInstants.getValue(PrayerId.SUNRISE)),
                dhuhr = fmt.format(dayInstants.getValue(PrayerId.DHUHR)),
                asr = fmt.format(dayInstants.getValue(PrayerId.ASR)),
                maghrib = fmt.format(dayInstants.getValue(PrayerId.MAGHRIB)),
                isha = fmt.format(dayInstants.getValue(PrayerId.ISHA)),
                isToday = date == today
            )
        }
    }

    private fun computeDayInstants(
        date: LocalDate,
        zoneId: ZoneId,
        coordinates: Coordinates,
        params: com.batoulapps.adhan2.CalculationParameters,
        preferences: UserPreferences
    ): Map<PrayerId, Instant> {
        val pt = PrayerTimes(
            coordinates,
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params
        )
        val sunriseInstant = Instant.ofEpochMilli(pt.sunrise.toEpochMilliseconds())
        if (preferences.calculationMethod == CalculationMethodOption.IRAQ_AWQAF &&
            preferences.asrMadhab == AsrMadhabOption.SHAFI
        ) {
            val official = IraqPrayerProfiles.officialTimetableOverride(
                location = preferences.selectedLocation,
                date = date,
                zoneId = zoneId,
                computedSunrise = sunriseInstant,
                userAdjustments = preferences.adjustments
            )
            if (official != null) return official
        }
        return mapOf(
            PrayerId.FAJR to Instant.ofEpochMilli(pt.fajr.toEpochMilliseconds()),
            PrayerId.SUNRISE to sunriseInstant,
            PrayerId.DHUHR to Instant.ofEpochMilli(pt.dhuhr.toEpochMilliseconds()),
            PrayerId.ASR to Instant.ofEpochMilli(pt.asr.toEpochMilliseconds()),
            PrayerId.MAGHRIB to Instant.ofEpochMilli(pt.maghrib.toEpochMilliseconds()),
            PrayerId.ISHA to Instant.ofEpochMilli(pt.isha.toEpochMilliseconds())
        )
    }

    private fun buildParameters(preferences: UserPreferences) = run {
        val baseParams = preferences.calculationMethod.adhanMethod.parameters
        val regionalAdjustments = if (preferences.calculationMethod == CalculationMethodOption.IRAQ_AWQAF) {
            IraqPrayerProfiles.methodAdjustmentsFor(preferences.selectedLocation)
        } else {
            baseParams.methodAdjustments
        }
        baseParams.copy(
            madhab = preferences.asrMadhab.adhanMadhab,
            highLatitudeRule = preferences.highLatitudeRule.adhanRule,
            methodAdjustments = regionalAdjustments,
            prayerAdjustments = PrayerAdjustments(
                fajr = preferences.adjustments.fajr,
                sunrise = preferences.adjustments.sunrise,
                dhuhr = preferences.adjustments.dhuhr,
                asr = preferences.adjustments.asr,
                maghrib = preferences.adjustments.maghrib,
                isha = preferences.adjustments.isha
            )
        )
    }
}
