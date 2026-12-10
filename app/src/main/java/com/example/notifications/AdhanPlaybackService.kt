package com.example.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.IslamApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.notifications.AdhanSoundId
import com.example.domain.prayer.PrayerId
import com.example.quran.QuranAudioController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AdhanPlaybackService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var safetyStopJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationChannels.ensureCreated(this)

        if (intent?.action == ACTION_STOP) {
            stopAndCleanup()
            return START_NOT_STICKY
        }

        val prayerId = runCatching {
            PrayerId.valueOf(intent?.getStringExtra(EXTRA_PRAYER_ID) ?: PrayerId.FAJR.name)
        }.getOrDefault(PrayerId.FAJR)

        val soundId = runCatching {
            AdhanSoundId.valueOf(intent?.getStringExtra(EXTRA_SOUND_ID) ?: AdhanSoundId.MAKKAH.name)
        }.getOrDefault(AdhanSoundId.MAKKAH)

        val isPreview = intent?.getBooleanExtra(EXTRA_IS_PREVIEW, false) ?: false

        val resolved = AdhanAudioResolver.resolve(this, soundId)
        val notification = buildNotification(prayerId, soundId, isPreview, !resolved.isBundledFilePresent)

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
        )

        (application as? IslamApplication)?.container?.dhikrAudioController?.stop()
        QuranAudioController.stop(this)

        startAudio(resolved.uri, prayerId, soundId, isPreview, !resolved.isBundledFilePresent)
        return START_NOT_STICKY
    }

    private fun buildNotification(
        prayerId: PrayerId,
        soundId: AdhanSoundId,
        isPreview: Boolean,
        usingFallback: Boolean
    ) = run {
        val openIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, AdhanPlaybackService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prayerName = getString(prayerId.labelRes)
        val title = if (isPreview) {
            getString(R.string.notif_preview_title, prayerName)
        } else {
            getString(R.string.notif_prayer_title, prayerName)
        }
        val body = if (usingFallback) {
            getString(R.string.notif_fallback_body)
        } else {
            "${getString(R.string.notif_adhan_playing_body)} · ${getString(soundId.subtitleRes)}"
        }

        NotificationCompat.Builder(this, NotificationChannels.CHANNEL_ADHAN_PLAYBACK)
            .setSmallIcon(R.drawable.ms_mosque)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(
                R.drawable.ms_stop,
                getString(R.string.btn_stop_adhan),
                stopIntent
            )
            .build()
    }

    private fun startAudio(
        uri: Uri,
        prayerId: PrayerId,
        soundId: AdhanSoundId,
        isPreview: Boolean,
        usingFallback: Boolean
    ) {
        releasePlayerOnly()
        if (uri == Uri.EMPTY) {
            stopAndCleanup()
            return
        }

        val audioManager = getSystemService(AudioManager::class.java)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                ) {
                    stopAndCleanup()
                }
            }
            .build()
        audioFocusRequest = focusReq
        audioManager?.requestAudioFocus(focusReq)

        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(this@AdhanPlaybackService, uri)
                isLooping = false
                setOnCompletionListener { stopAndCleanup() }
                setOnErrorListener { _, _, _ ->
                    stopAndCleanup()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player

            AdhanPlaybackController.updateStatus(
                PlaybackStatus(
                    isPlaying = true,
                    isPreview = isPreview,
                    prayerId = prayerId,
                    soundId = soundId,
                    isUsingFallbackTone = usingFallback
                )
            )

            val capMs = if (isPreview || usingFallback) 20_000L else 300_000L
            safetyStopJob?.cancel()
            safetyStopJob = serviceScope.launch {
                delay(capMs)
                stopAndCleanup()
            }
        }.onFailure {
            stopAndCleanup()
        }
    }

    private fun releasePlayerOnly() {
        safetyStopJob?.cancel()
        safetyStopJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        audioFocusRequest?.let { req ->
            getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(req)
        }
        audioFocusRequest = null
    }

    private fun stopAndCleanup() {
        releasePlayerOnly()
        AdhanPlaybackController.updateStatus(PlaybackStatus(isPlaying = false))
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayerOnly()
        AdhanPlaybackController.updateStatus(PlaybackStatus(isPlaying = false))
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.example.action.PLAY_ADHAN"
        const val ACTION_STOP = "com.example.action.STOP_ADHAN"
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
        const val EXTRA_SOUND_ID = "extra_sound_id"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"
        private const val NOTIFICATION_ID = 2001
    }
}
