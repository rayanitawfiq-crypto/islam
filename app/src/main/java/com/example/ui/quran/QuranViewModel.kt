package com.example.ui.quran

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.db.QuranAyahEntity
import com.example.data.local.db.QuranBookmarkEntity
import com.example.data.preferences.QuranReaderTheme
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.quran.QuranDownloadResult
import com.example.data.quran.QuranRepository
import com.example.domain.quran.QuranMetadata
import com.example.domain.quran.QuranRepeatMode
import com.example.quran.QuranAudioController
import com.example.quran.QuranAudioState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class QuranViewModel(
    private val appContext: Context,
    private val prefsRepo: UserPreferencesRepository,
    private val quranRepo: QuranRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    private val _initialSavedPage = MutableStateFlow<Int?>(null)
    val initialSavedPage: StateFlow<Int?> = _initialSavedPage.asStateFlow()

    private val _currentPage = MutableStateFlow(1)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    val pageAyahs: StateFlow<List<QuranAyahEntity>> = _currentPage
        .flatMapLatest { page -> quranRepo.observePageAyahs(page) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarks: StateFlow<List<QuranBookmarkEntity>> = quranRepo.observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cachedPageCount: StateFlow<Int> = quranRepo.observeCachedPageCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<QuranAyahEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) quranRepo.observePageAyahs(-1) else quranRepo.searchAyahs(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val audioState: StateFlow<QuranAudioState> = QuranAudioController.state

    private val _isAudioMode = MutableStateFlow(true)
    val isAudioMode: StateFlow<Boolean> = _isAudioMode.asStateFlow()

    private val _downloadProgressText = MutableStateFlow<String?>(null)
    val downloadProgressText: StateFlow<String?> = _downloadProgressText.asStateFlow()

    private val _isPageLoading = MutableStateFlow(false)
    val isPageLoading: StateFlow<Boolean> = _isPageLoading.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _savedConfirmationVisible = MutableStateFlow(false)
    val savedConfirmationVisible: StateFlow<Boolean> = _savedConfirmationVisible.asStateFlow()

    private var autoLoadJob: Job? = null
    private var savedToastJob: Job? = null

    init {
        viewModelScope.launch {
            quranRepo.tryLoadBundledMushafAssetIfPresent()
            val savedPrefs = prefsRepo.preferencesFlow.first()
            val restoredPage = savedPrefs.quranPage.coerceIn(1, 604)
            _currentPage.value = restoredPage
            _initialSavedPage.value = restoredPage
            ensurePageLoadedAndPrefetch(restoredPage)
        }
    }

    fun onPageSelected(page: Int) {
        if (_initialSavedPage.value == null) return
        val clamped = page.coerceIn(1, 604)
        if (_currentPage.value != clamped) {
            _currentPage.value = clamped
            viewModelScope.launch {
                val ayahs = quranRepo.getPageAyahsOnce(clamped)
                val firstKey = ayahs.firstOrNull()?.ayahKey
                prefsRepo.setQuranReadingPosition(clamped, firstKey)
            }
            ensurePageLoadedAndPrefetch(clamped)
        }
    }

    private fun ensurePageLoadedAndPrefetch(page: Int) {
        autoLoadJob?.cancel()
        autoLoadJob = viewModelScope.launch {
            val cached = quranRepo.getPageAyahsOnce(page)
            if (cached.isEmpty()) {
                if (quranRepo.isOnline()) {
                    _isPageLoading.value = true
                    _statusBanner.value = null
                    when (val res = quranRepo.downloadPage(page)) {
                        is QuranDownloadResult.Error -> _statusBanner.value = res.message
                        is QuranDownloadResult.NoInternet -> Unit
                        is QuranDownloadResult.Success -> _statusBanner.value = null
                    }
                    _isPageLoading.value = false
                }
            } else {
                _isPageLoading.value = false
            }

            // Silently prefetch the next page so swiping feels instantaneous
            if (page < 604 && quranRepo.isOnline()) {
                val nextCached = quranRepo.getPageAyahsOnce(page + 1)
                if (nextCached.isEmpty()) {
                    runCatching { quranRepo.downloadPage(page + 1) }
                }
            }
        }
    }

    fun saveReadingPosition(ayahKey: String? = null, page: Int = _currentPage.value) {
        val resolvedKey = ayahKey
            ?: audioState.value.activeAyahKey?.takeIf { audioState.value.pageNumber == page }
            ?: pageAyahs.value.firstOrNull()?.ayahKey
            ?: preferences.value.quranSavedAyahKey

        viewModelScope.launch {
            prefsRepo.setQuranReadingPosition(page, resolvedKey)
            _savedConfirmationVisible.value = true
            savedToastJob?.cancel()
            savedToastJob = launch {
                delay(2400)
                _savedConfirmationVisible.value = false
            }
        }
    }

    fun saveOnLifecycleStop() {
        if (_initialSavedPage.value == null) return
        val page = _currentPage.value
        val activeKey = audioState.value.activeAyahKey?.takeIf { audioState.value.pageNumber == page }
            ?: preferences.value.quranSavedAyahKey.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            prefsRepo.setQuranReadingPosition(page, activeKey)
        }
    }

    fun setAudioMode(enabled: Boolean) {
        _isAudioMode.value = enabled
    }

    fun setFontSize(sizeSp: Float) {
        viewModelScope.launch { prefsRepo.setQuranFontSizeSp(sizeSp) }
    }

    fun setFontId(fontId: String) {
        viewModelScope.launch { prefsRepo.setQuranFontId(fontId) }
    }

    fun setReaderTheme(theme: QuranReaderTheme) {
        viewModelScope.launch { prefsRepo.setQuranTheme(theme) }
    }

    fun setReciter(reciterId: String) {
        viewModelScope.launch { prefsRepo.setQuranReciter(reciterId) }
        QuranAudioController.changeReciter(appContext, reciterId)
    }

    fun setShowTranslation(show: Boolean) {
        viewModelScope.launch { prefsRepo.setQuranShowTranslation(show) }
    }

    fun cycleRepeatMode() {
        val next = when (audioState.value.repeatMode) {
            QuranRepeatMode.OFF -> QuranRepeatMode.AYAH
            QuranRepeatMode.AYAH -> QuranRepeatMode.PAGE
            QuranRepeatMode.PAGE -> QuranRepeatMode.OFF
        }
        QuranAudioController.setRepeatMode(next)
    }

    fun toggleStopAtAyahEnd() {
        QuranAudioController.toggleStopAtAyahEnd()
    }

    fun toggleBookmark(page: Int, currentlyBookmarked: Boolean) {
        val surah = QuranMetadata.primarySurahForPage(page)
        val label = "${surah.englishName} · ${surah.arabicName} · $page"
        viewModelScope.launch {
            quranRepo.toggleBookmark(page, label, currentlyBookmarked)
        }
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun downloadCurrentPage() {
        val page = _currentPage.value
        viewModelScope.launch {
            _isPageLoading.value = true
            _downloadProgressText.value = appContext.getString(R.string.quran_downloading)
            _statusBanner.value = null
            when (val res = quranRepo.downloadPage(page)) {
                is QuranDownloadResult.Success -> _statusBanner.value = null
                is QuranDownloadResult.NoInternet ->
                    _statusBanner.value = appContext.getString(R.string.quran_no_internet)
                is QuranDownloadResult.Error ->
                    _statusBanner.value = res.message
            }
            _downloadProgressText.value = null
            _isPageLoading.value = false
        }
    }

    fun downloadFullQuran() {
        viewModelScope.launch {
            _statusBanner.value = null
            val res = quranRepo.downloadPagesRange(1, 604) { done, total ->
                _downloadProgressText.value = "$done / $total"
            }
            when (res) {
                is QuranDownloadResult.NoInternet ->
                    _statusBanner.value = appContext.getString(R.string.quran_no_internet)
                is QuranDownloadResult.Error ->
                    _statusBanner.value = res.message
                is QuranDownloadResult.Success -> Unit
            }
            _downloadProgressText.value = null
        }
    }

    fun playFromAyah(ayah: QuranAyahEntity) {
        val list = pageAyahs.value
        if (list.isEmpty()) return
        _isAudioMode.value = true
        saveReadingPosition(ayah.ayahKey, ayah.pageNumber)
        QuranAudioController.playFromAyah(
            context = appContext,
            ayahsOnPage = list,
            startAyahKey = ayah.ayahKey,
            reciterId = preferences.value.quranReciterId,
            repeatMode = audioState.value.repeatMode
        )
    }

    fun playOrResumeCurrentPage() {
        val st = audioState.value
        if (st.isPaused && st.pageNumber == _currentPage.value) {
            QuranAudioController.resume(appContext)
            return
        }
        val list = pageAyahs.value
        if (list.isEmpty()) return
        val savedKey = preferences.value.quranSavedAyahKey
        val startAyah = list.firstOrNull { it.ayahKey == savedKey } ?: list.first()
        playFromAyah(startAyah)
    }

    fun pauseAudio() {
        QuranAudioController.pause(appContext)
        val st = audioState.value
        saveReadingPosition(st.activeAyahKey, st.pageNumber)
    }

    fun nextAyah() {
        QuranAudioController.stepNext(appContext)
    }

    fun prevAyah() {
        QuranAudioController.stepPrev(appContext)
    }

    fun stopAudio() {
        val st = audioState.value
        saveReadingPosition(st.activeAyahKey, st.pageNumber)
        QuranAudioController.stop(appContext)
    }

    fun downloadCurrentPageAudio() {
        val ayahs = pageAyahs.value
        if (ayahs.isEmpty()) return
        val reciter = QuranMetadata.reciterById(preferences.value.quranReciterId)
        viewModelScope.launch {
            _downloadProgressText.value = appContext.getString(R.string.quran_downloading)
            when (val res = quranRepo.downloadAudioForAyahs(reciter, ayahs)) {
                is QuranDownloadResult.NoInternet ->
                    _statusBanner.value = appContext.getString(R.string.quran_no_internet)
                is QuranDownloadResult.Error ->
                    _statusBanner.value = res.message
                is QuranDownloadResult.Success -> Unit
            }
            _downloadProgressText.value = null
        }
    }
}
