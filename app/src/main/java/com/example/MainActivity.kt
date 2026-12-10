package com.example

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.IslamTheme
import com.example.core.designsystem.IslamicSplashOverlay
import com.example.core.navigation.IslamAppRoot
import com.example.data.preferences.UserPreferences
import com.example.ui.dhikr.DhikrViewModel
import com.example.ui.learn.LearnViewModel
import com.example.ui.mosques.NearbyMosquesViewModel
import com.example.ui.prayer.PrayerViewModel
import com.example.ui.qibla.QiblaViewModel
import com.example.ui.quran.QuranViewModel

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as IslamApplication
        val c = app.container

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when (modelClass) {
                    PrayerViewModel::class.java -> PrayerViewModel(
                        appContext = app,
                        prefsRepo = c.preferencesRepository,
                        locationRepo = c.locationRepository,
                        calculator = c.prayerTimeCalculator,
                        alarmScheduler = c.alarmScheduler,
                        quranRepo = c.quranRepository
                    ) as T
                    QuranViewModel::class.java -> QuranViewModel(
                        appContext = app,
                        prefsRepo = c.preferencesRepository,
                        quranRepo = c.quranRepository
                    ) as T
                    QiblaViewModel::class.java -> QiblaViewModel(
                        appContext = app,
                        prefsRepo = c.preferencesRepository
                    ) as T
                    DhikrViewModel::class.java -> DhikrViewModel(
                        dhikrRepo = c.dhikrRepository,
                        audioController = c.dhikrAudioController,
                        prefsRepo = c.preferencesRepository
                    ) as T
                    LearnViewModel::class.java -> LearnViewModel(
                        learnRepo = c.learnRepository
                    ) as T
                    NearbyMosquesViewModel::class.java -> NearbyMosquesViewModel(
                        appContext = app,
                        prefsRepo = c.preferencesRepository,
                        locationRepo = c.locationRepository,
                        mosqueRepo = c.mosqueRepository
                    ) as T
                    else -> error("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }

        val prayerVm = ViewModelProvider(this, factory)[PrayerViewModel::class.java]
        val quranVm = ViewModelProvider(this, factory)[QuranViewModel::class.java]
        val qiblaVm = ViewModelProvider(this, factory)[QiblaViewModel::class.java]
        val dhikrVm = ViewModelProvider(this, factory)[DhikrViewModel::class.java]
        val learnVm = ViewModelProvider(this, factory)[LearnViewModel::class.java]
        val nearbyMosquesVm = ViewModelProvider(this, factory)[NearbyMosquesViewModel::class.java]

        setContent {
            val uiState by prayerVm.uiState.collectAsStateWithLifecycle()
            val prefs: UserPreferences = uiState.preferences

            IslamTheme(
                themeMode = prefs.themeMode,
                languageTag = prefs.languageTag
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    IslamAppRoot(
                        prayerViewModel = prayerVm,
                        quranViewModel = quranVm,
                        qiblaViewModel = qiblaVm,
                        dhikrViewModel = dhikrVm,
                        learnViewModel = learnVm,
                        nearbyMosquesViewModel = nearbyMosquesVm
                    )
                    IslamicSplashOverlay()
                }
            }
        }
    }
}
