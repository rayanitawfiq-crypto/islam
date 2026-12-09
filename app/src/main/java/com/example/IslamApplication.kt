package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class IslamApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.ensureCreated(this)
        appScope.launch {
            runCatching {
                val prefs = container.preferencesRepository.preferencesFlow.first()
                container.alarmScheduler.rescheduleAll(prefs)
            }
        }
    }
}

