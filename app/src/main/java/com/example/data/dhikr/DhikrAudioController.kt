package com.example.data.dhikr

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.notifications.AdhanPlaybackController
import com.example.quran.QuranAudioController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

enum class SaudiAdhkarReciter(
    val id: String,
    val arabicName: String,
    val everyAyahFolder: String
) {
    SAAD_AL_GHAMDI("ghamdi", "الشيخ سعد الغامدي", "Ghamadi_40kbps"),
    MAHER_AL_MUAIQLY("muaiqly", "الشيخ ماهر المعيقلي", "MaherAlMuaiqly128kbps"),
    AL_SUDAIS("sudais", "الشيخ عبد الرحمن السديس", "Abdurrahmaan_As-Sudais_192kbps")
}

data class DhikrAudioTrack(
    val itemId: String,
    val cacheKey: String,
    val url: String
)

data class DhikrAudioUiState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val sessionKey: String? = null,
    val activeItemId: String? = null,
    val reciter: SaudiAdhkarReciter = SaudiAdhkarReciter.MAHER_AL_MUAIQLY,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val trackIndex: Int = 0,
    val totalTracks: Int = 0,
    val errorOccurred: Boolean = false
)

class DhikrAudioController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val http = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "IslamApp/1.0 (Android)")
                .build()
            chain.proceed(req)
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val audioCacheDir = File(context.cacheDir, "adhkar_audio").apply { mkdirs() }
    private val hisnMetaCacheFile = File(audioCacheDir, "hisn_27_ar_v2.json")

    private val _state = MutableStateFlow(DhikrAudioUiState())
    val state: StateFlow<DhikrAudioUiState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var positionTickerJob: Job? = null
    private var playJob: Job? = null
    private var activeQueue: List<DhikrAudioTrack> = emptyList()
    private var currentQueueIndex: Int = 0
    private var lastSessionItems: List<AdhkarItem>? = null
    private var lastSessionKey: String? = null
    private var lastQuranDua: QuranDuaItem? = null

    @Volatile
    private var playToken: Long = 0L

    @Volatile
    private var cachedHisnUrls: List<String>? = null

    fun setReciter(reciter: SaudiAdhkarReciter) {
        val prev = _state.value.reciter
        _state.update { it.copy(reciter = reciter) }
        if (prev == reciter) return

        val cur = _state.value
        val dua = lastQuranDua
        val items = lastSessionItems
        val key = lastSessionKey
        if ((cur.isPlaying || cur.isLoading) && cur.sessionKey != null) {
            when {
                dua != null && cur.sessionKey == dua.id -> startQuranDua(dua)
                items != null && key != null && cur.sessionKey == key && items.any { it.ayahCodes.isNotEmpty() } -> {
                    startAdhkarSession(key, items, startItemId = cur.activeItemId)
                }
            }
        }
    }

    fun toggleSession(category: AdhkarCategory, items: List<AdhkarItem>) {
        val key = "session_${category.jsonKey}"
        val cur = _state.value
        if (cur.sessionKey == key && (cur.isPlaying || cur.isLoading)) {
            pause()
            return
        }
        if (cur.sessionKey == key && mediaPlayer != null && !cur.isPlaying) {
            resume()
            return
        }
        startAdhkarSession(key, items)
    }

    fun toggleItem(item: AdhkarItem) {
        val cur = _state.value
        if (cur.activeItemId == item.id && cur.sessionKey == item.id) {
            if (cur.isPlaying) pause() else if (mediaPlayer != null) resume() else startAdhkarSession(item.id, listOf(item))
            return
        }
        startAdhkarSession(item.id, listOf(item))
    }

    fun toggleQuranDua(dua: QuranDuaItem) {
        val cur = _state.value
        if (cur.activeItemId == dua.id && cur.sessionKey == dua.id) {
            if (cur.isPlaying) pause() else if (mediaPlayer != null) resume() else startQuranDua(dua)
            return
        }
        startQuranDua(dua)
    }

    private fun startQuranDua(dua: QuranDuaItem) {
        lastQuranDua = dua
        lastSessionItems = null
        lastSessionKey = null
        playJob?.cancel()
        val token = ++playToken
        stopCompetingPlayers()
        playJob = scope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    sessionKey = dua.id,
                    activeItemId = dua.id,
                    errorOccurred = false
                )
            }
            val reciter = _state.value.reciter
            val tracks = dua.ayahNumbers.map { ayah ->
                val code = "%03d%03d".format(dua.surahNumber, ayah)
                DhikrAudioTrack(
                    itemId = dua.id,
                    cacheKey = "${reciter.id}_$code",
                    url = "https://everyayah.com/data/${reciter.everyAyahFolder}/$code.mp3"
                )
            }
            if (token != playToken) return@launch
            if (tracks.isEmpty()) {
                _state.update { it.copy(isLoading = false, errorOccurred = true) }
                return@launch
            }
            activeQueue = tracks
            currentQueueIndex = 0
            playTrackAtIndex(0, token)
        }
    }

    fun seekBySeconds(deltaSeconds: Int) {
        val mp = mediaPlayer ?: return
        runCatching {
            val dur = mp.duration.coerceAtLeast(0)
            val target = (mp.currentPosition + deltaSeconds * 1000).coerceIn(0, dur)
            mp.seekTo(target)
            _state.update { it.copy(positionMs = target.toLong(), durationMs = dur.toLong()) }
        }
    }

    fun pause() {
        playJob?.cancel()
        ++playToken
        runCatching { mediaPlayer?.pause() }
        positionTickerJob?.cancel()
        abandonAudioFocus()
        _state.update { it.copy(isPlaying = false, isLoading = false) }
    }

    fun resume() {
        val mp = mediaPlayer ?: return
        stopCompetingPlayers()
        requestAudioFocus()
        runCatching {
            mp.start()
            _state.update { it.copy(isPlaying = true, errorOccurred = false) }
            startTicker()
        }
    }

    fun stop() {
        playJob?.cancel()
        ++playToken
        positionTickerJob?.cancel()
        releasePlayer()
        activeQueue = emptyList()
        currentQueueIndex = 0
        lastSessionItems = null
        lastSessionKey = null
        lastQuranDua = null
        _state.update {
            it.copy(
                isPlaying = false,
                isLoading = false,
                sessionKey = null,
                activeItemId = null,
                positionMs = 0L,
                durationMs = 0L,
                trackIndex = 0,
                totalTracks = 0
            )
        }
    }

    private fun startAdhkarSession(
        sessionKey: String,
        items: List<AdhkarItem>,
        startItemId: String? = null
    ) {
        lastQuranDua = null
        lastSessionItems = items
        lastSessionKey = sessionKey
        playJob?.cancel()
        val token = ++playToken
        stopCompetingPlayers()
        playJob = scope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    sessionKey = sessionKey,
                    activeItemId = startItemId ?: items.firstOrNull()?.id,
                    errorOccurred = false
                )
            }

            val needHisnMeta = items.any { it.ayahCodes.isEmpty() && it.audioUrl.isBlank() && it.hisnOrder > 0 }
            val hisnUrls = if (needHisnMeta) loadHisnMorningEveningUrls() else emptyList()
            if (token != playToken) return@launch

            val reciter = _state.value.reciter
            val tracks = buildList {
                for (item in items) {
                    if (item.ayahCodes.isNotEmpty()) {
                        item.ayahCodes.forEach { code ->
                            add(
                                DhikrAudioTrack(
                                    itemId = item.id,
                                    cacheKey = "${reciter.id}_$code",
                                    url = "https://everyayah.com/data/${reciter.everyAyahFolder}/$code.mp3"
                                )
                            )
                        }
                    } else if (item.audioUrl.isNotBlank()) {
                        val safeId = item.audioUrl.substringAfterLast('/').substringBefore('.').ifBlank { item.id }
                        add(
                            DhikrAudioTrack(
                                itemId = item.id,
                                cacheKey = "hisn_ar_$safeId",
                                url = item.audioUrl
                            )
                        )
                    } else if (item.hisnOrder in 1..hisnUrls.size) {
                        val rawUrl = hisnUrls[item.hisnOrder - 1]
                        val safeId = rawUrl.substringAfterLast('/').substringBefore('.').ifBlank { "o_${item.hisnOrder}" }
                        add(
                            DhikrAudioTrack(
                                itemId = item.id,
                                cacheKey = "hisn_ar_$safeId",
                                url = rawUrl
                            )
                        )
                    }
                }
            }

            if (tracks.isEmpty()) {
                _state.update { it.copy(isLoading = false, isPlaying = false, errorOccurred = true) }
                return@launch
            }
            activeQueue = tracks
            val startIndex = if (startItemId != null) {
                tracks.indexOfFirst { it.itemId == startItemId }.coerceAtLeast(0)
            } else {
                0
            }
            currentQueueIndex = startIndex
            playTrackAtIndex(startIndex, token)
        }
    }

    private suspend fun playTrackAtIndex(index: Int, token: Long) {
        if (token != playToken) return
        if (index !in activeQueue.indices) {
            stop()
            return
        }
        currentQueueIndex = index
        val track = activeQueue[index]
        _state.update {
            it.copy(
                isLoading = true,
                activeItemId = track.itemId,
                trackIndex = index,
                totalTracks = activeQueue.size,
                errorOccurred = false
            )
        }

        val cachedFile = fetchAndCacheAudio(track)
        if (token != playToken) return

        if (cachedFile == null) {
            if (index + 1 < activeQueue.size) {
                playTrackAtIndex(index + 1, token)
            } else {
                _state.update {
                    it.copy(isLoading = false, isPlaying = false, errorOccurred = true)
                }
            }
            return
        }

        releasePlayer()
        requestAudioFocus()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(speechAudioAttributes())
                setDataSource(cachedFile.absolutePath)
                setOnPreparedListener { prepared ->
                    if (token != playToken) {
                        runCatching { prepared.release() }
                        return@setOnPreparedListener
                    }
                    val dur = prepared.duration.coerceAtLeast(0).toLong()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isPlaying = true,
                            positionMs = 0L,
                            durationMs = dur,
                            errorOccurred = false
                        )
                    }
                    prepared.start()
                    startTicker()
                }
                setOnCompletionListener {
                    if (token != playToken) return@setOnCompletionListener
                    positionTickerJob?.cancel()
                    val next = currentQueueIndex + 1
                    if (next < activeQueue.size) {
                        scope.launch { playTrackAtIndex(next, token) }
                    } else {
                        stop()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (token != playToken) return@setOnErrorListener true
                    positionTickerJob?.cancel()
                    _state.update { it.copy(isLoading = false, isPlaying = false, errorOccurred = true) }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            _state.update { it.copy(isLoading = false, isPlaying = false, errorOccurred = true) }
        }
    }

    private fun startTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(250L)
            }
        }
    }

    private fun stopCompetingPlayers() {
        AdhanPlaybackController.stopPlayback(context)
        QuranAudioController.stop(context)
    }

    private fun speechAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private fun requestAudioFocus() {
        abandonAudioFocus()
        val audioManager = context.getSystemService(AudioManager::class.java) ?: return
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(speechAudioAttributes())
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                ) {
                    pause()
                }
            }
            .build()
        audioFocusRequest = req
        audioManager.requestAudioFocus(req)
    }

    private fun abandonAudioFocus() {
        audioFocusRequest?.let { req ->
            context.getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(req)
        }
        audioFocusRequest = null
    }

    private fun releasePlayer() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        abandonAudioFocus()
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private suspend fun fetchAndCacheAudio(track: DhikrAudioTrack): File? = withContext(Dispatchers.IO) {
        val out = File(audioCacheDir, "${track.cacheKey}.mp3")
        if (out.exists() && out.length() > 1024L) return@withContext out
        if (!isOnline()) return@withContext null

        val candidateUrls = buildList {
            if (track.url.startsWith("http://")) {
                add(track.url.replaceFirst("http://", "https://"))
            }
            add(track.url)
        }.distinct()

        for (candidate in candidateUrls) {
            val ok = runCatching {
                val req = Request.Builder().url(candidate).build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val body = resp.body ?: return@use false
                    val bytes = body.bytes()
                    if (bytes.size < 1024) return@use false
                    out.writeBytes(bytes)
                    true
                }
            }.getOrDefault(false)
            if (ok) return@withContext out
        }
        null
    }

    private suspend fun loadHisnMorningEveningUrls(): List<String> = withContext(Dispatchers.IO) {
        cachedHisnUrls?.let { return@withContext it }

        val rawJson = runCatching {
            if (!isOnline()) return@runCatching null
            val req = Request.Builder().url("https://www.hisnmuslim.com/api/ar/27.json").build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    resp.body?.string()?.trimStart('\uFEFF')?.trim()?.also { body ->
                        if (body.length > 100) hisnMetaCacheFile.writeText(body)
                    }
                } else null
            }
        }.getOrNull() ?: runCatching {
            if (hisnMetaCacheFile.exists()) {
                hisnMetaCacheFile.readText().trimStart('\uFEFF').trim()
            } else null
        }.getOrNull() ?: return@withContext emptyList()

        val parsed = runCatching {
            val root = JSONObject(rawJson)
            val firstKey = root.keys().asSequence().firstOrNull() ?: return@runCatching emptyList()
            val arr = root.getJSONArray(firstKey)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val audio = obj.optString("AUDIO", "")
                    if (audio.isNotBlank()) add(audio)
                }
            }
        }.getOrDefault(emptyList())

        if (parsed.isNotEmpty()) {
            cachedHisnUrls = parsed
        }
        parsed
    }
}
