package com.example.quran

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.IslamApplication
import com.example.MainActivity
import com.example.R
import com.example.data.local.db.QuranAyahEntity
import com.example.domain.quran.QuranMetadata
import com.example.domain.quran.QuranRepeatMode
import com.example.notifications.AdhanPlaybackController
import com.example.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuranAudioState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isLoading: Boolean = false,
    val activeAyahKey: String? = null,
    val pageNumber: Int = 1,
    val reciterId: String = "alafasy",
    val repeatMode: QuranRepeatMode = QuranRepeatMode.OFF,
    val stopAtAyahEnd: Boolean = false,
    val errorMessage: String? = null
)

object QuranAudioController {
    private val _state = MutableStateFlow(QuranAudioState())
    val state: StateFlow<QuranAudioState> = _state.asStateFlow()

    internal var currentPlaylist: List<QuranAyahEntity> = emptyList()
    internal var currentIndex: Int = 0

    internal fun update(transform: (QuranAudioState) -> QuranAudioState) {
        _state.value = transform(_state.value)
    }

    fun playFromAyah(
        context: Context,
        ayahsOnPage: List<QuranAyahEntity>,
        startAyahKey: String,
        reciterId: String,
        repeatMode: QuranRepeatMode,
        stopAtAyahEnd: Boolean = _state.value.stopAtAyahEnd
    ) {
        if (ayahsOnPage.isEmpty()) return
        currentPlaylist = ayahsOnPage
        currentIndex = ayahsOnPage.indexOfFirst { it.ayahKey == startAyahKey }.coerceAtLeast(0)
        val startAyah = currentPlaylist[currentIndex]
        _state.value = _state.value.copy(
            isLoading = true,
            isPlaying = false,
            isPaused = false,
            activeAyahKey = startAyah.ayahKey,
            pageNumber = startAyah.pageNumber,
            reciterId = reciterId,
            repeatMode = repeatMode,
            stopAtAyahEnd = stopAtAyahEnd,
            errorMessage = null
        )
        val intent = Intent(context, QuranAudioService::class.java).apply {
            action = QuranAudioService.ACTION_PLAY_INDEX
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun pause(context: Context) {
        val st = _state.value
        if (!st.isPlaying && !st.isLoading) return
        val intent = Intent(context, QuranAudioService::class.java).apply {
            action = QuranAudioService.ACTION_PAUSE
        }
        runCatching { context.startService(intent) }
    }

    fun resume(context: Context) {
        val st = _state.value
        if (st.isPlaying) return
        val intent = Intent(context, QuranAudioService::class.java).apply {
            action = QuranAudioService.ACTION_RESUME
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stepNext(context: Context) {
        val st = _state.value
        if (currentPlaylist.isEmpty() && st.activeAyahKey == null) return
        val intent = Intent(context, QuranAudioService::class.java).apply {
            action = QuranAudioService.ACTION_NEXT_AYAH
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stepPrev(context: Context) {
        val st = _state.value
        if (currentPlaylist.isEmpty() && st.activeAyahKey == null) return
        val intent = Intent(context, QuranAudioService::class.java).apply {
            action = QuranAudioService.ACTION_PREV_AYAH
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun changeReciter(context: Context, reciterId: String) {
        val st = _state.value
        _state.value = st.copy(reciterId = reciterId)
        if ((st.isPlaying || st.isPaused) && currentPlaylist.isNotEmpty()) {
            val intent = Intent(context, QuranAudioService::class.java).apply {
                action = QuranAudioService.ACTION_PLAY_INDEX
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun setRepeatMode(mode: QuranRepeatMode) {
        _state.value = _state.value.copy(repeatMode = mode)
    }

    fun toggleStopAtAyahEnd() {
        _state.value = _state.value.copy(stopAtAyahEnd = !_state.value.stopAtAyahEnd)
    }

    fun stop(context: Context) {
        val st = _state.value
        if (!st.isPlaying && !st.isLoading && !st.isPaused) return
        _state.value = st.copy(
            isPlaying = false,
            isPaused = false,
            isLoading = false,
            stopAtAyahEnd = false
        )
        val intent = Intent(context, QuranAudioService::class.java).apply {
            action = QuranAudioService.ACTION_STOP
        }
        runCatching { context.startService(intent) }
    }
}

class QuranAudioService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    @Volatile
    private var playGeneration: Long = 0L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationChannels.ensureCreated(this)

        when (intent?.action) {
            ACTION_STOP -> {
                persistCurrentPosition()
                stopAndCleanup()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                pausePlayback()
                return START_NOT_STICKY
            }
            ACTION_RESUME -> {
                ensureForeground()
                resumePlayback()
                return START_NOT_STICKY
            }
            ACTION_NEXT_AYAH -> {
                ensureForeground()
                advanceToNextAyah(ignoreRepeat = true)
                return START_NOT_STICKY
            }
            ACTION_PREV_AYAH -> {
                ensureForeground()
                stepToPreviousAyah()
                return START_NOT_STICKY
            }
        }

        ensureForeground()
        playCurrentIndex()
        return START_NOT_STICKY
    }

    private fun ensureForeground() {
        val state = QuranAudioController.state.value
        val notif = buildNotification(state.pageNumber, state.activeAyahKey ?: "", isPaused = state.isPaused)
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notif,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
        )
    }

    private fun pausePlayback() {
        ++playGeneration
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        }
        abandonAudioFocus()
        val st = QuranAudioController.state.value
        QuranAudioController.update {
            it.copy(isPlaying = false, isPaused = true, isLoading = false)
        }
        persistCurrentPosition()
        val notif = buildNotification(st.pageNumber, st.activeAyahKey ?: "", isPaused = true)
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notif,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
        )
    }

    private fun resumePlayback() {
        val mp = mediaPlayer
        if (mp != null) {
            requestAudioFocus()
            runCatching {
                mp.start()
                val st = QuranAudioController.state.value
                QuranAudioController.update {
                    it.copy(isPlaying = true, isPaused = false, isLoading = false, errorMessage = null)
                }
                val notif = buildNotification(st.pageNumber, st.activeAyahKey ?: "", isPaused = false)
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notif,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    } else 0
                )
            }.onFailure {
                playCurrentIndex()
            }
        } else {
            playCurrentIndex()
        }
    }

    private fun persistCurrentPosition() {
        val app = application as? IslamApplication ?: return
        val list = QuranAudioController.currentPlaylist
        val idx = QuranAudioController.currentIndex
        val ayah = list.getOrNull(idx)
        val page = ayah?.pageNumber ?: QuranAudioController.state.value.pageNumber
        val key = ayah?.ayahKey ?: QuranAudioController.state.value.activeAyahKey
        scope.launch {
            app.container.preferencesRepository.setQuranReadingPosition(page, key)
        }
    }

    private fun playCurrentIndex() {
        val list = QuranAudioController.currentPlaylist
        val idx = QuranAudioController.currentIndex
        if (idx !in list.indices) {
            stopAndCleanup()
            return
        }

        val ayah = list[idx]
        val app = application as IslamApplication
        val repo = app.container.quranRepository
        val reciter = QuranMetadata.reciterById(QuranAudioController.state.value.reciterId)
        val localFile = repo.localAudioFile(reciter.id, ayah.surahNumber, ayah.ayahNumber)

        val source = when {
            localFile.exists() && localFile.length() > 1024L -> localFile.absolutePath
            repo.isOnline() -> repo.remoteAudioUrl(reciter, ayah.surahNumber, ayah.ayahNumber)
            else -> {
                QuranAudioController.update {
                    it.copy(
                        isPlaying = false,
                        isPaused = false,
                        isLoading = false,
                        errorMessage = getString(R.string.quran_no_internet)
                    )
                }
                stopAndCleanup()
                return
            }
        }

        val generation = ++playGeneration
        releasePlayer()
        AdhanPlaybackController.stopPlayback(this)
        app.container.dhikrAudioController.stop()
        requestAudioFocus()

        QuranAudioController.update {
            it.copy(
                isLoading = true,
                isPaused = false,
                activeAyahKey = ayah.ayahKey,
                pageNumber = ayah.pageNumber,
                errorMessage = null
            )
        }
        scope.launch {
            app.container.preferencesRepository.setQuranReadingPosition(ayah.pageNumber, ayah.ayahKey)
        }

        val notif = buildNotification(ayah.pageNumber, ayah.ayahKey, isPaused = false)
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notif,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
        )

        scope.launch {
            runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(quranAudioAttributes())
                    setDataSource(source)
                    setOnPreparedListener { mp ->
                        if (generation != playGeneration) {
                            runCatching { mp.release() }
                            return@setOnPreparedListener
                        }
                        mp.start()
                        QuranAudioController.update {
                            it.copy(isPlaying = true, isPaused = false, isLoading = false)
                        }
                    }
                    setOnCompletionListener {
                        if (generation == playGeneration) {
                            handleTrackCompleted()
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        if (generation == playGeneration) {
                            QuranAudioController.update {
                                it.copy(
                                    isPlaying = false,
                                    isPaused = false,
                                    isLoading = false,
                                    errorMessage = "Audio playback error"
                                )
                            }
                            stopAndCleanup()
                        }
                        true
                    }
                    prepareAsync()
                }
                if (generation != playGeneration) {
                    runCatching { player.release() }
                } else {
                    mediaPlayer = player
                }
            }.onFailure { err ->
                if (generation == playGeneration) {
                    QuranAudioController.update {
                        it.copy(
                            isPlaying = false,
                            isPaused = false,
                            isLoading = false,
                            errorMessage = err.localizedMessage
                        )
                    }
                    stopAndCleanup()
                }
            }
        }
    }

    private fun handleTrackCompleted() {
        val st = QuranAudioController.state.value
        val list = QuranAudioController.currentPlaylist
        val finishedAyah = list.getOrNull(QuranAudioController.currentIndex)

        if (st.stopAtAyahEnd) {
            releasePlayer()
            val app = application as? IslamApplication
            if (finishedAyah != null && app != null) {
                scope.launch {
                    app.container.preferencesRepository.setQuranReadingPosition(
                        finishedAyah.pageNumber,
                        finishedAyah.ayahKey
                    )
                }
            }
            QuranAudioController.update {
                it.copy(
                    isPlaying = false,
                    isPaused = true,
                    isLoading = false,
                    stopAtAyahEnd = false
                )
            }
            val notif = buildNotification(st.pageNumber, st.activeAyahKey ?: "", isPaused = true)
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notif,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else 0
            )
            return
        }

        when (st.repeatMode) {
            QuranRepeatMode.AYAH -> playCurrentIndex()
            QuranRepeatMode.PAGE -> {
                QuranAudioController.currentIndex =
                    if (QuranAudioController.currentIndex + 1 < list.size) QuranAudioController.currentIndex + 1 else 0
                playCurrentIndex()
            }
            QuranRepeatMode.OFF -> advanceToNextAyah(ignoreRepeat = false)
        }
    }

    private fun advanceToNextAyah(ignoreRepeat: Boolean) {
        val list = QuranAudioController.currentPlaylist
        val nextIdx = QuranAudioController.currentIndex + 1
        if (nextIdx < list.size) {
            QuranAudioController.currentIndex = nextIdx
            playCurrentIndex()
            return
        }

        val currentPage = list.lastOrNull()?.pageNumber ?: QuranAudioController.state.value.pageNumber
        if (currentPage >= 604) {
            if (!ignoreRepeat) stopAndCleanup()
            return
        }

        val app = application as IslamApplication
        val repo = app.container.quranRepository
        val generation = ++playGeneration
        QuranAudioController.update { it.copy(isLoading = true) }

        scope.launch {
            val nextPageAyahs = repo.getOrFetchPageAyahs(currentPage + 1)
            if (generation != playGeneration) return@launch
            if (nextPageAyahs.isNotEmpty()) {
                QuranAudioController.currentPlaylist = nextPageAyahs
                QuranAudioController.currentIndex = 0
                playCurrentIndex()
            } else {
                QuranAudioController.update {
                    it.copy(isPlaying = false, isPaused = false, isLoading = false)
                }
                stopAndCleanup()
            }
        }
    }

    private fun stepToPreviousAyah() {
        val list = QuranAudioController.currentPlaylist
        val prevIdx = QuranAudioController.currentIndex - 1
        if (prevIdx >= 0) {
            QuranAudioController.currentIndex = prevIdx
            playCurrentIndex()
            return
        }

        val currentPage = list.firstOrNull()?.pageNumber ?: QuranAudioController.state.value.pageNumber
        if (currentPage <= 1) {
            playCurrentIndex()
            return
        }

        val app = application as IslamApplication
        val repo = app.container.quranRepository
        val generation = ++playGeneration
        QuranAudioController.update { it.copy(isLoading = true) }

        scope.launch {
            val prevPageAyahs = repo.getOrFetchPageAyahs(currentPage - 1)
            if (generation != playGeneration) return@launch
            if (prevPageAyahs.isNotEmpty()) {
                QuranAudioController.currentPlaylist = prevPageAyahs
                QuranAudioController.currentIndex = prevPageAyahs.lastIndex
                playCurrentIndex()
            } else {
                QuranAudioController.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun buildNotification(page: Int, ayahKey: String, isPaused: Boolean) = run {
        val openIntent = PendingIntent.getActivity(
            this,
            200,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleAction = if (isPaused) {
            PendingIntent.getService(
                this,
                202,
                Intent(this, QuranAudioService::class.java).apply { action = ACTION_RESUME },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getService(
                this,
                203,
                Intent(this, QuranAudioService::class.java).apply { action = ACTION_PAUSE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val stopIntent = PendingIntent.getService(
            this,
            201,
            Intent(this, QuranAudioService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val reciter = QuranMetadata.reciterById(QuranAudioController.state.value.reciterId)
        NotificationCompat.Builder(this, NotificationChannels.CHANNEL_QURAN_AUDIO)
            .setSmallIcon(R.drawable.ms_menu_book)
            .setContentTitle("${getString(R.string.nav_quran)} · ${reciter.shortName}")
            .setContentText(getString(R.string.quran_page_label, page) + if (ayahKey.isNotBlank()) " · $ayahKey" else "")
            .setContentIntent(openIntent)
            .setOngoing(!isPaused)
            .addAction(
                if (isPaused) R.drawable.ms_play_arrow else R.drawable.ms_pause,
                getString(if (isPaused) R.string.quran_resume_audio else R.string.quran_pause_audio),
                toggleAction
            )
            .addAction(R.drawable.ms_stop, getString(R.string.btn_stop_adhan), stopIntent)
            .build()
    }

    private fun quranAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private fun requestAudioFocus() {
        abandonAudioFocus()
        val am = getSystemService(AudioManager::class.java) ?: return
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(quranAudioAttributes())
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                ) {
                    pausePlayback()
                }
            }
            .build()
        audioFocusRequest = req
        am.requestAudioFocus(req)
    }

    private fun abandonAudioFocus() {
        audioFocusRequest?.let { req ->
            getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(req)
        }
        audioFocusRequest = null
    }

    private fun releasePlayer() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        abandonAudioFocus()
    }

    private fun stopAndCleanup() {
        ++playGeneration
        releasePlayer()
        QuranAudioController.update {
            it.copy(isPlaying = false, isPaused = false, isLoading = false, stopAtAyahEnd = false)
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayer()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_INDEX = "com.example.action.QURAN_PLAY_INDEX"
        const val ACTION_PAUSE = "com.example.action.QURAN_PAUSE"
        const val ACTION_RESUME = "com.example.action.QURAN_RESUME"
        const val ACTION_NEXT_AYAH = "com.example.action.QURAN_NEXT_AYAH"
        const val ACTION_PREV_AYAH = "com.example.action.QURAN_PREV_AYAH"
        const val ACTION_STOP = "com.example.action.QURAN_STOP"
        private const val NOTIFICATION_ID = 2002
    }
}
