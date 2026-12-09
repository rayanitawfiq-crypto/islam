package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.IslamApplication
import com.example.widget.PrayerGlanceWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as IslamApplication
        NotificationChannels.ensureCreated(app)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app.container.preferencesRepository.preferencesFlow.first()
                app.container.alarmScheduler.rescheduleAll(prefs)
                PrayerGlanceWidget.requestUpdate(app)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
