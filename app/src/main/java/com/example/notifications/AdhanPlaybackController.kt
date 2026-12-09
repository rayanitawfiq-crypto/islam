package com.example.notifications

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.domain.notifications.AdhanSoundId
import com.example.domain.prayer.PrayerId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackStatus(
    val isPlaying: Boolean = false,
    val isPreview: Boolean = false,
    val prayerId: PrayerId? = null,
    val soundId: AdhanSoundId? = null,
    val isUsingFallbackTone: Boolean = false
)

object AdhanPlaybackController {
    private val _status = MutableStateFlow(PlaybackStatus())
    val status: StateFlow<PlaybackStatus> = _status.asStateFlow()

    internal fun updateStatus(status: PlaybackStatus) {
        _status.value = status
    }

    fun startAdhanPlayback(
        context: Context,
        prayerId: PrayerId,
        soundId: AdhanSoundId,
        isPreview: Boolean
    ) {
        val intent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_PLAY
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_ID, prayerId.name)
            putExtra(AdhanPlaybackService.EXTRA_SOUND_ID, soundId.name)
            putExtra(AdhanPlaybackService.EXTRA_IS_PREVIEW, isPreview)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stopPlayback(context: Context) {
        if (!_status.value.isPlaying) return
        val intent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_STOP
        }
        runCatching { context.startService(intent) }
    }
}
