package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.IslamApplication
import com.example.MainActivity
import com.example.domain.prayer.DailyPrayerSchedule
import com.example.domain.prayer.PrayerId
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.util.Locale

class PrayerGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as IslamApplication
        val prefs = app.container.preferencesRepository.preferencesFlow.first()
        val locale = Locale.forLanguageTag(prefs.languageTag)
        val schedule = app.container.prayerTimeCalculator.calculateDaySchedule(
            now = Instant.now(),
            preferences = prefs,
            locale = locale
        )
        val city = prefs.selectedLocation.cityName

        provideContent {
            GlanceTheme {
                WidgetContent(context = context, city = city, schedule = schedule)
            }
        }
    }

    companion object {
        suspend fun requestUpdate(context: Context) {
            runCatching {
                val manager = GlanceAppWidgetManager(context)
                val ids = manager.getGlanceIds(PrayerGlanceWidget::class.java)
                ids.forEach { PrayerGlanceWidget().update(context, it) }
            }
        }
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    city: String,
    schedule: DailyPrayerSchedule
) {
    val nextName = context.getString(schedule.nextCountdown.nextPrayerId.labelRes)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(20.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "$city · ${schedule.hijriDateFormatted}",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
                Text(
                    text = "$nextName · ${schedule.nextCountdown.nextPrayerTimeFormatted}",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            schedule.entries
                .filter { it.id != PrayerId.SUNRISE }
                .forEach { entry ->
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = context.getString(entry.id.labelRes),
                            style = TextStyle(
                                color = if (entry.isNext) GlanceTheme.colors.primary else GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = if (entry.isNext) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                        Text(
                            text = entry.formattedTime,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 11.sp,
                                fontWeight = if (entry.isNext) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
        }
    }
}

class PrayerGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerGlanceWidget()
}
