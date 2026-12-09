package com.example.domain.prayer

import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale

object HijriCalendarHelper {
    fun formatFullHijriDate(
        gregorianDate: LocalDate,
        offsetDays: Int,
        locale: Locale
    ): String {
        val adjusted = gregorianDate.plusDays(offsetDays.toLong())
        val hijrahDate: HijrahDate = HijrahChronology.INSTANCE.date(adjusted)
        val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
            .withChronology(HijrahChronology.INSTANCE)
        return hijrahDate.format(formatter) + " AH"
    }

    fun formatDashedHijriDate(
        gregorianDate: LocalDate,
        offsetDays: Int,
        locale: Locale
    ): String {
        val adjusted = gregorianDate.plusDays(offsetDays.toLong())
        val hijrahDate: HijrahDate = HijrahChronology.INSTANCE.date(adjusted)
        val monthName = DateTimeFormatter.ofPattern("MMMM", locale)
            .withChronology(HijrahChronology.INSTANCE)
            .format(hijrahDate)
        val day = hijrahDate.get(ChronoField.DAY_OF_MONTH)
        val year = hijrahDate.get(ChronoField.YEAR)
        return "$day - $monthName - $year"
    }

    fun formatShortHijriDay(
        gregorianDate: LocalDate,
        offsetDays: Int
    ): String {
        val adjusted = gregorianDate.plusDays(offsetDays.toLong())
        val hijrahDate = HijrahChronology.INSTANCE.date(adjusted)
        val day = hijrahDate.get(ChronoField.DAY_OF_MONTH)
        val month = hijrahDate.get(ChronoField.MONTH_OF_YEAR)
        return "$day/$month"
    }
}
