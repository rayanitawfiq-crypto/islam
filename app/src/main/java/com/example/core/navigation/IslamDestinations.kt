package com.example.core.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R
import kotlinx.serialization.Serializable

sealed interface IslamRoute {
    @Serializable data object Prayer : IslamRoute
    @Serializable data object Quran : IslamRoute
    @Serializable data object Qibla : IslamRoute
    @Serializable data object Dhikr : IslamRoute
    @Serializable data object Learn : IslamRoute

    @Serializable data object CitySearch : IslamRoute
    @Serializable data object MonthlyTimetable : IslamRoute
    @Serializable data object CalculationSettings : IslamRoute
    @Serializable data object NotificationSettings : IslamRoute
    @Serializable data class SoundPicker(val prayerName: String? = null) : IslamRoute
    @Serializable data object NearbyMosques : IslamRoute
    @Serializable data object Settings : IslamRoute
    @Serializable data object Donate : IslamRoute
    @Serializable data object ZakatOverview : IslamRoute
    @Serializable data object ZakatSend : IslamRoute
    @Serializable data object ZakatAdmin : IslamRoute
}

enum class TopLevelTab(
    val route: IslamRoute,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val testTag: String
) {
    PRAYER(IslamRoute.Prayer, R.string.nav_prayer, R.drawable.ms_mosque, "tab_prayer"),
    QURAN(IslamRoute.Quran, R.string.nav_quran, R.drawable.ms_quran_book, "tab_quran"),
    QIBLA(IslamRoute.Qibla, R.string.nav_qibla, R.drawable.ms_qibla_kaaba, "tab_qibla"),
    DHIKR(IslamRoute.Dhikr, R.string.nav_dhikr, R.drawable.ms_dhikr_hands, "tab_dhikr"),
    LEARN(IslamRoute.Learn, R.string.nav_learn, R.drawable.ms_school, "tab_learn")
}
