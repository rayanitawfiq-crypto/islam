package com.example.ui.prayer

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.localization.LocaleHelper
import com.example.data.local.db.CityEntity
import com.example.data.location.CityCatalogItem
import com.example.data.location.LocationRepository
import com.example.data.preferences.LocationSourceMode
import com.example.data.preferences.SelectedLocation
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.quran.QuranCacheStats
import com.example.data.quran.QuranRepository
import com.example.domain.notifications.AdhanSoundId
import com.example.domain.notifications.PrayerAlertMode
import com.example.domain.notifications.PrayerNotificationConfig
import com.example.domain.notifications.SoundCategory
import com.example.domain.prayer.AsrMadhabOption
import com.example.domain.prayer.CalculationMethodOption
import com.example.domain.prayer.DailyPrayerSchedule
import com.example.domain.prayer.HighLatitudeOption
import com.example.domain.prayer.MonthlyDayRow
import com.example.domain.prayer.PrayerId
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.domain.prayer.RegionalPrayerDefaults
import com.example.notifications.AdhanPlaybackController
import com.example.notifications.PlaybackStatus
import com.example.notifications.PrayerAlarmReceiver
import com.example.notifications.PrayerAlarmScheduler
import com.example.widget.PrayerGlanceWidget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.util.Locale

data class PrayerUiState(
    val preferences: UserPreferences = UserPreferences(),
    val schedule: DailyPrayerSchedule? = null,
    val isLocatingGps: Boolean = false,
    val locationMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PrayerViewModel(
    private val appContext: Context,
    private val prefsRepo: UserPreferencesRepository,
    private val locationRepo: LocationRepository,
    private val calculator: PrayerTimeCalculator,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val quranRepo: QuranRepository
) : ViewModel() {

    private val tickerFlow = flow {
        while (true) {
            emit(Instant.now())
            delay(1_000L)
        }
    }

    private val isLocating = MutableStateFlow(false)
    private val locationStatusMsg = MutableStateFlow<String?>(null)

    private val _cityQuery = MutableStateFlow("")
    val cityQuery: StateFlow<String> = _cityQuery.asStateFlow()

    val cityResults: StateFlow<List<CityEntity>> = _cityQuery
        .flatMapLatest { q -> locationRepo.searchCities(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cityCatalogResults: StateFlow<List<CityCatalogItem>> = _cityQuery
        .flatMapLatest { q -> locationRepo.searchCatalog(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val quickCities: StateFlow<List<CityCatalogItem>> = locationRepo.observeFeaturedCities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    val monthlyRows: StateFlow<List<MonthlyDayRow>> = combine(
        prefsRepo.preferencesFlow,
        _selectedMonth
    ) { prefs, month ->
        val locale = Locale.forLanguageTag(prefs.languageTag)
        calculator.calculateMonthTimetable(month, prefs, locale)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<PrayerUiState> = combine(
        prefsRepo.preferencesFlow,
        tickerFlow,
        isLocating,
        locationStatusMsg
    ) { prefs, now, locating, msg ->
        val locale = Locale.forLanguageTag(prefs.languageTag)
        val schedule = calculator.calculateDaySchedule(now, prefs, locale)
        PrayerUiState(
            preferences = prefs,
            schedule = schedule,
            isLocatingGps = locating,
            locationMessage = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrayerUiState())

    val playbackStatus: StateFlow<PlaybackStatus> = AdhanPlaybackController.status

    val cachedQuranPagesCount: StateFlow<Int> = quranRepo.observeCachedPageCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _audioCacheStats = MutableStateFlow(QuranCacheStats(0, 0, 0L))
    val audioCacheStats: StateFlow<QuranCacheStats> = _audioCacheStats.asStateFlow()

    init {
        viewModelScope.launch {
            locationRepo.ensureCitiesSeeded()
            refreshCacheStats()
            val firstPrefs = runCatching { prefsRepo.preferencesFlow.first() }.getOrNull()
            if (firstPrefs != null &&
                com.example.domain.prayer.IraqPrayerProfiles.isLocationInIraq(firstPrefs.selectedLocation) &&
                firstPrefs.calculationMethod == CalculationMethodOption.UMM_AL_QURA
            ) {
                prefsRepo.setCalculationMethod(CalculationMethodOption.IRAQ_AWQAF)
            }
            val latestPrefs = runCatching { prefsRepo.preferencesFlow.first() }.getOrNull()
            if (latestPrefs != null) {
                alarmScheduler.rescheduleAll(latestPrefs)
            }
        }
    }

    fun refreshCacheStats() {
        viewModelScope.launch {
            _audioCacheStats.value = quranRepo.getCacheStats()
        }
    }

    fun updateCityQuery(query: String) {
        _cityQuery.value = query
    }

    fun selectCatalogCity(city: CityCatalogItem) {
        viewModelScope.launch {
            val lang = uiState.value.preferences.languageTag
            val loc = city.toSelectedLocation(lang)
            prefsRepo.setLocation(loc)
            prefsRepo.setCalculationMethod(RegionalPrayerDefaults.recommendedMethod(loc))
            prefsRepo.setHighLatitudeRule(RegionalPrayerDefaults.recommendedHighLatitudeRule(loc))
            locationStatusMsg.value = null
            syncSchedulesAndWidget()
        }
    }

    fun selectManualCity(city: CityEntity) {
        viewModelScope.launch {
            val loc = SelectedLocation(
                mode = LocationSourceMode.MANUAL,
                cityName = city.name,
                countryName = city.country,
                latitude = city.latitude,
                longitude = city.longitude,
                timeZoneId = city.timeZoneId
            )
            prefsRepo.setLocation(loc)
            prefsRepo.setCalculationMethod(RegionalPrayerDefaults.recommendedMethod(loc))
            prefsRepo.setHighLatitudeRule(RegionalPrayerDefaults.recommendedHighLatitudeRule(loc))
            locationStatusMsg.value = null
            syncSchedulesAndWidget()
        }
    }

    fun refreshGpsLocation() {
        viewModelScope.launch {
            isLocating.value = true
            locationStatusMsg.value = appContext.getString(R.string.location_updating)
            val lang = uiState.value.preferences.languageTag
            val resolved = locationRepo.resolveCurrentGpsLocation(lang)
            if (resolved != null) {
                prefsRepo.setLocation(resolved)
                prefsRepo.setCalculationMethod(RegionalPrayerDefaults.recommendedMethod(resolved))
                prefsRepo.setHighLatitudeRule(RegionalPrayerDefaults.recommendedHighLatitudeRule(resolved))
                locationStatusMsg.value = null
                syncSchedulesAndWidget()
            } else {
                locationStatusMsg.value = appContext.getString(R.string.location_failed)
            }
            isLocating.value = false
        }
    }

    fun hasLocationPermission(): Boolean = locationRepo.hasLocationPermission()

    fun shiftMonth(delta: Long) {
        _selectedMonth.value = _selectedMonth.value.plusMonths(delta)
    }

    fun setCalculationMethod(method: CalculationMethodOption) {
        viewModelScope.launch {
            prefsRepo.setCalculationMethod(method)
            syncSchedulesAndWidget()
        }
    }

    fun setAsrMadhab(madhab: AsrMadhabOption) {
        viewModelScope.launch {
            prefsRepo.setAsrMadhab(madhab)
            syncSchedulesAndWidget()
        }
    }

    fun setHighLatitudeRule(rule: HighLatitudeOption) {
        viewModelScope.launch {
            prefsRepo.setHighLatitudeRule(rule)
            syncSchedulesAndWidget()
        }
    }

    fun adjustPrayerMinutes(prayerId: PrayerId, delta: Int) {
        viewModelScope.launch {
            val current = uiState.value.preferences.adjustments
            val updated = current.updated(prayerId, current.valueFor(prayerId) + delta)
            prefsRepo.setAdjustments(updated)
            syncSchedulesAndWidget()
        }
    }

    fun setHijriOffsetDays(days: Int) {
        viewModelScope.launch {
            prefsRepo.setHijriOffsetDays(days)
            syncSchedulesAndWidget()
        }
    }

    fun setUse24HourClock(use24h: Boolean) {
        viewModelScope.launch {
            prefsRepo.setUse24HourClock(use24h)
            PrayerGlanceWidget.requestUpdate(appContext)
        }
    }

    fun setMasterMute(muted: Boolean) {
        viewModelScope.launch {
            prefsRepo.setMasterMute(muted)
            syncSchedulesAndWidget()
        }
    }

    fun setPrePrayerReminderMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setPrePrayerReminderMinutes(minutes)
            syncSchedulesAndWidget()
        }
    }

    fun setPrayerAlertMode(prayerId: PrayerId, mode: PrayerAlertMode) {
        viewModelScope.launch {
            val current = uiState.value.preferences.notifications.configFor(prayerId)
            prefsRepo.setPrayerNotificationConfig(prayerId, current.copy(mode = mode))
            syncSchedulesAndWidget()
        }
    }

    fun setPrayerSound(prayerId: PrayerId, soundId: AdhanSoundId) {
        viewModelScope.launch {
            val nextMode = if (soundId.category == SoundCategory.TONE) {
                PrayerAlertMode.DEFAULT
            } else {
                PrayerAlertMode.ADHAN
            }
            prefsRepo.setMasterMute(false)
            prefsRepo.setPrayerNotificationConfig(
                prayerId,
                PrayerNotificationConfig(mode = nextMode, soundId = soundId)
            )
            syncSchedulesAndWidget()
        }
    }

    fun applySoundToAllPrayers(soundId: AdhanSoundId) {
        viewModelScope.launch {
            val nextMode = if (soundId.category == SoundCategory.TONE) {
                PrayerAlertMode.DEFAULT
            } else {
                PrayerAlertMode.ADHAN
            }
            prefsRepo.setMasterMute(false)
            listOf(
                PrayerId.FAJR,
                PrayerId.DHUHR,
                PrayerId.ASR,
                PrayerId.MAGHRIB,
                PrayerId.ISHA
            ).forEach { id ->
                prefsRepo.setPrayerNotificationConfig(
                    id,
                    PrayerNotificationConfig(mode = nextMode, soundId = soundId)
                )
            }
            syncSchedulesAndWidget()
        }
    }

    fun setSinglePrayerSilent(prayerId: PrayerId) {
        viewModelScope.launch {
            stopAdhanPlayback()
            val current = prefsRepo.preferencesFlow.first().notifications.configFor(prayerId)
            prefsRepo.setPrayerNotificationConfig(
                prayerId,
                current.copy(mode = PrayerAlertMode.SILENT)
            )
            syncSchedulesAndWidget()
        }
    }

    fun setAllPrayersSilent() {
        viewModelScope.launch {
            stopAdhanPlayback()
            prefsRepo.setMasterMute(true)
            syncSchedulesAndWidget()
        }
    }

    fun previewSound(prayerId: PrayerId, soundId: AdhanSoundId) {
        val current = playbackStatus.value
        if (current.isPlaying && current.soundId == soundId) {
            stopAdhanPlayback()
        } else {
            AdhanPlaybackController.startAdhanPlayback(
                context = appContext,
                prayerId = prayerId,
                soundId = soundId,
                isPreview = true
            )
        }
    }

    fun stopAdhanPlayback() {
        AdhanPlaybackController.stopPlayback(appContext)
    }

    fun triggerTestNow() {
        val intent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_TEST_ALARM
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, PrayerId.DHUHR.name)
        }
        appContext.sendBroadcast(intent)
    }

    fun triggerTestIn5Seconds() {
        alarmScheduler.scheduleTestAlarmInSeconds(5, PrayerId.DHUHR)
    }

    fun hasNotificationPermission(): Boolean = alarmScheduler.hasNotificationPermission()
    fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExactAlarms()
    fun isIgnoringBatteryOptimizations(): Boolean = alarmScheduler.isIgnoringBatteryOptimizations()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch {
            prefsRepo.setLanguageTag(tag)
            val currentLoc = uiState.value.preferences.selectedLocation
            val matched = locationRepo.loadCatalog().firstOrNull { it.matchesLocation(currentLoc) }
            if (matched != null && currentLoc.mode == LocationSourceMode.MANUAL) {
                prefsRepo.setLocation(matched.toSelectedLocation(tag))
            }
            LocaleHelper.applyLanguage(appContext, tag)
            PrayerGlanceWidget.requestUpdate(appContext)
        }
    }

    fun setDefaultReciter(reciterId: String) {
        viewModelScope.launch { prefsRepo.setQuranReciter(reciterId) }
    }

    fun clearAudioCache() {
        viewModelScope.launch {
            quranRepo.clearAudioCache()
            refreshCacheStats()
        }
    }

    fun clearQuranPagesCache() {
        viewModelScope.launch {
            quranRepo.clearQuranPagesCache()
            refreshCacheStats()
        }
    }

    private fun syncSchedulesAndWidget() {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            alarmScheduler.rescheduleAll(latestPrefs)
            PrayerGlanceWidget.requestUpdate(appContext)
        }
    }
}
