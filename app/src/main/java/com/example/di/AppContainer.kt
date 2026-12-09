package com.example.di

import android.content.Context
import com.example.data.dhikr.DhikrAudioController
import com.example.data.dhikr.DhikrRepository
import com.example.data.learn.LearnRepository
import com.example.data.local.db.IslamDatabase
import com.example.data.location.LocationRepository
import com.example.data.mosque.MosqueRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.quran.QuranRepository
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.notifications.PrayerAlarmScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: IslamDatabase = IslamDatabase.getInstance(appContext)
    val preferencesRepository = UserPreferencesRepository(appContext)
    val locationRepository = LocationRepository(appContext, database.cityDao())
    val mosqueRepository = MosqueRepository(appContext)
    val prayerTimeCalculator = PrayerTimeCalculator()
    val alarmScheduler = PrayerAlarmScheduler(appContext, prayerTimeCalculator)
    val quranRepository = QuranRepository(appContext, database.quranDao())
    val dhikrRepository = DhikrRepository(appContext, database.dhikrDao())
    val dhikrAudioController = DhikrAudioController(appContext)
    val learnRepository = LearnRepository(appContext, database.learnDao())
}
