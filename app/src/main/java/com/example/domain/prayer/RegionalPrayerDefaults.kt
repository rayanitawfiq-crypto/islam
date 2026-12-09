package com.example.domain.prayer

import com.example.data.preferences.SelectedLocation
import kotlin.math.abs

/**
 * Selects the authoritative regional prayer calculation method and high-latitude rule
 * whenever the user switches countries/regions (Iraq, UK/Wales/Scotland, Europe, US/Canada, etc.)
 * so times remain accurate worldwide without manual angle configuration.
 */
object RegionalPrayerDefaults {

    fun recommendedMethod(location: SelectedLocation): CalculationMethodOption {
        if (IraqPrayerProfiles.isLocationInIraq(location)) {
            return CalculationMethodOption.IRAQ_AWQAF
        }

        val c = location.countryName.trim().lowercase()
        val tz = location.timeZoneId
        return when {
            tz.startsWith("America/") ||
                "united states" in c || "canada" in c || "usa" in c ->
                CalculationMethodOption.NORTH_AMERICA

            tz == "Europe/Istanbul" || "turkey" in c ->
                CalculationMethodOption.TURKEY

            tz.startsWith("Europe/") || tz == "Atlantic/Reykjavik" ||
                "united kingdom" in c || "wales" in c || "scotland" in c || "ireland" in c ||
                "germany" in c || "france" in c || "netherlands" in c || "belgium" in c ||
                "sweden" in c || "norway" in c || "denmark" in c || "finland" in c ||
                "switzerland" in c || "austria" in c || "italy" in c || "spain" in c ->
                CalculationMethodOption.MUSLIM_WORLD_LEAGUE

            tz == "Asia/Riyadh" || "saudi" in c -> CalculationMethodOption.UMM_AL_QURA
            tz == "Asia/Dubai" || "uae" in c -> CalculationMethodOption.DUBAI
            tz == "Asia/Qatar" || "qatar" in c -> CalculationMethodOption.QATAR
            tz == "Asia/Kuwait" || "kuwait" in c -> CalculationMethodOption.KUWAIT
            tz in setOf("Africa/Cairo", "Asia/Amman", "Asia/Beirut", "Asia/Damascus", "Asia/Jerusalem") ->
                CalculationMethodOption.EGYPTIAN
            tz in setOf("Asia/Karachi", "Asia/Kolkata", "Asia/Dhaka") ->
                CalculationMethodOption.KARACHI
            tz in setOf("Asia/Jakarta", "Asia/Kuala_Lumpur", "Asia/Singapore") ->
                CalculationMethodOption.SINGAPORE
            else -> CalculationMethodOption.MUSLIM_WORLD_LEAGUE
        }
    }

    fun recommendedHighLatitudeRule(location: SelectedLocation): HighLatitudeOption {
        return if (abs(location.latitude) >= 46.5) {
            HighLatitudeOption.TWILIGHT_ANGLE
        } else {
            HighLatitudeOption.MIDDLE_OF_THE_NIGHT
        }
    }
}
