package com.example.ui.mosques

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.location.LocationRepository
import com.example.data.mosque.MosqueRepository
import com.example.data.preferences.LocationSourceMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.mosque.MosqueJsonParser
import com.example.domain.mosque.MosqueViewTab
import com.example.domain.mosque.NearbyMosque
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NearbyMosquesUiState(
    val isLoading: Boolean = true,
    val mosques: List<NearbyMosque> = emptyList(),
    val userLatitude: Double = 36.8669,
    val userLongitude: Double = 42.9503,
    val cityName: String = "Duhok",
    val usingGps: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val activeTab: MosqueViewTab = MosqueViewTab.LIST,
    val selectedMosque: NearbyMosque? = null,
    val errorOccurred: Boolean = false
)

class NearbyMosquesViewModel(
    private val appContext: Context,
    private val prefsRepo: UserPreferencesRepository,
    private val locationRepo: LocationRepository,
    private val mosqueRepo: MosqueRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        NearbyMosquesUiState(hasLocationPermission = locationRepo.hasLocationPermission())
    )
    val uiState: StateFlow<NearbyMosquesUiState> = _uiState.asStateFlow()

    private var activeLoadJob: Job? = null
    private var liveTrackingJob: Job? = null
    private var hasCompletedSearch = false
    private var lastSearchLat: Double = Double.NaN
    private var lastSearchLon: Double = Double.NaN
    private var lastLanguageTag: String = "en"
    private var isWritingGpsLocation = false

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow
                .distinctUntilChangedBy {
                    Triple(
                        it.selectedLocation.latitude,
                        it.selectedLocation.longitude,
                        it.languageTag
                    )
                }
                .collect { prefs ->
                    val loc = prefs.selectedLocation
                    val perm = locationRepo.hasLocationPermission()
                    val languageChanged = lastLanguageTag != prefs.languageTag
                    lastLanguageTag = prefs.languageTag

                    if (isWritingGpsLocation) {
                        isWritingGpsLocation = false
                        return@collect
                    }

                    val movedSignificantly = lastSearchLat.isNaN() ||
                        MosqueJsonParser.haversineDistanceMeters(
                            lastSearchLat,
                            lastSearchLon,
                            loc.latitude,
                            loc.longitude
                        ) > 500

                    _uiState.update {
                        it.copy(
                            userLatitude = loc.latitude,
                            userLongitude = loc.longitude,
                            cityName = loc.cityName,
                            usingGps = loc.mode == LocationSourceMode.GPS,
                            hasLocationPermission = perm
                        )
                    }

                    if (!hasCompletedSearch || movedSignificantly || languageChanged) {
                        loadNearbyMosques(
                            fallbackLat = loc.latitude,
                            fallbackLon = loc.longitude,
                            fallbackCity = loc.cityName,
                            languageTag = prefs.languageTag,
                            tryGpsFirst = perm
                        )
                    }
                }
        }
    }

    fun hasLocationPermission(): Boolean = locationRepo.hasLocationPermission()

    fun startLiveTracking() {
        if (!locationRepo.hasLocationPermission()) return
        liveTrackingJob?.cancel()
        liveTrackingJob = viewModelScope.launch {
            locationRepo.observeLiveLocation().collect { (liveLat, liveLon) ->
                val updatedMosques = _uiState.value.mosques
                    .map { mosque ->
                        val dist = MosqueJsonParser.haversineDistanceMeters(
                            liveLat,
                            liveLon,
                            mosque.latitude,
                            mosque.longitude
                        )
                        mosque.copy(distanceMeters = dist)
                    }
                    .sortedBy { it.distanceMeters }
                    .mapIndexed { idx, mosque -> mosque.copy(isNearest = idx == 0) }

                val selectedId = _uiState.value.selectedMosque?.id
                val updatedSelected = selectedId?.let { id ->
                    updatedMosques.firstOrNull { it.id == id }
                }

                _uiState.update {
                    it.copy(
                        userLatitude = liveLat,
                        userLongitude = liveLon,
                        usingGps = true,
                        hasLocationPermission = true,
                        mosques = updatedMosques,
                        selectedMosque = updatedSelected ?: it.selectedMosque
                    )
                }

                // Re-query Overpass only after initial search finished and user moved > 600 meters
                if (hasCompletedSearch && !lastSearchLat.isNaN() && activeLoadJob?.isActive != true) {
                    val movedMeters = MosqueJsonParser.haversineDistanceMeters(
                        liveLat,
                        liveLon,
                        lastSearchLat,
                        lastSearchLon
                    )
                    if (movedMeters > 600) {
                        loadNearbyMosques(
                            fallbackLat = liveLat,
                            fallbackLon = liveLon,
                            fallbackCity = _uiState.value.cityName,
                            languageTag = lastLanguageTag.ifBlank { "en" },
                            tryGpsFirst = false,
                            force = true
                        )
                    }
                }
            }
        }
    }

    fun stopLiveTracking() {
        liveTrackingJob?.cancel()
        liveTrackingJob = null
    }

    fun refresh() {
        val current = _uiState.value
        val lang = lastLanguageTag.ifBlank { "en" }
        loadNearbyMosques(
            fallbackLat = current.userLatitude,
            fallbackLon = current.userLongitude,
            fallbackCity = current.cityName,
            languageTag = lang,
            tryGpsFirst = locationRepo.hasLocationPermission(),
            force = true
        )
    }

    fun onGpsPermissionGranted() {
        _uiState.update { it.copy(hasLocationPermission = true) }
        startLiveTracking()
        refresh()
    }

    fun selectTab(tab: MosqueViewTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectMosque(mosque: NearbyMosque?) {
        _uiState.update { it.copy(selectedMosque = mosque) }
    }

    private fun loadNearbyMosques(
        fallbackLat: Double,
        fallbackLon: Double,
        fallbackCity: String,
        languageTag: String,
        tryGpsFirst: Boolean,
        force: Boolean = false
    ) {
        if (!force && activeLoadJob?.isActive == true) return
        activeLoadJob?.cancel()
        activeLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorOccurred = false) }

            var targetLat = fallbackLat
            var targetLon = fallbackLon
            var targetCity = fallbackCity
            var usingGps = _uiState.value.usingGps

            if (tryGpsFirst) {
                val gpsLoc = locationRepo.resolveCurrentGpsLocation(languageTag)
                if (gpsLoc != null) {
                    targetLat = gpsLoc.latitude
                    targetLon = gpsLoc.longitude
                    targetCity = gpsLoc.cityName
                    usingGps = true
                    isWritingGpsLocation = true
                    prefsRepo.setLocation(gpsLoc)
                }
            }

            _uiState.update {
                it.copy(
                    userLatitude = targetLat,
                    userLongitude = targetLon,
                    cityName = targetCity,
                    usingGps = usingGps,
                    hasLocationPermission = locationRepo.hasLocationPermission()
                )
            }

            val rawResult = mosqueRepo.fetchNearbyMosquesRaw(targetLat, targetLon, languageTag)
            rawResult.onSuccess { list ->
                hasCompletedSearch = true
                lastSearchLat = targetLat
                lastSearchLon = targetLon
                lastLanguageTag = languageTag

                val currentSelectedId = _uiState.value.selectedMosque?.id
                val preservedSelection = currentSelectedId?.let { id ->
                    list.firstOrNull { it.id == id }
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        mosques = list,
                        selectedMosque = preservedSelection ?: list.firstOrNull(),
                        errorOccurred = false
                    )
                }

                // Enrich missing street names in the background without blocking pins/list
                val enriched = mosqueRepo.enrichStreetNames(list, languageTag)
                val updatedSelected = _uiState.value.selectedMosque?.id?.let { id ->
                    enriched.firstOrNull { it.id == id }
                }
                _uiState.update {
                    it.copy(
                        mosques = enriched,
                        selectedMosque = updatedSelected ?: it.selectedMosque
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorOccurred = true
                    )
                }
            }
        }
    }
}
