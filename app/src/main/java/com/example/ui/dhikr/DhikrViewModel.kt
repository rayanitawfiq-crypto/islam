package com.example.ui.dhikr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.dhikr.AdhkarCategory
import com.example.data.dhikr.AdhkarItem
import com.example.data.dhikr.DhikrAudioController
import com.example.data.dhikr.DhikrAudioUiState
import com.example.data.dhikr.DhikrRepository
import com.example.data.dhikr.QuranDuaItem
import com.example.data.dhikr.SaudiAdhkarReciter
import com.example.data.dhikr.TasbihPhrase
import com.example.data.dhikr.TasbihUiData
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DhikrSectionTab {
    ADHKAR,
    QURAN_DUAS,
    TASBIH
}

enum class QuranDuaFilter {
    ALL,
    RABBANA,
    FAVORITES
}

data class DhikrScreenState(
    val sectionTab: DhikrSectionTab = DhikrSectionTab.ADHKAR,
    val selectedCategory: AdhkarCategory = AdhkarCategory.MORNING,
    val allAdhkar: List<AdhkarItem> = emptyList(),
    val quranDuas: List<QuranDuaItem> = emptyList(),
    val duaFilter: QuranDuaFilter = QuranDuaFilter.ALL,
    val adhkarProgress: Map<String, Int> = emptyMap(),
    val duaCounts: Map<String, Int> = emptyMap(),
    val favoriteDuaIds: Set<String> = emptySet(),
    val fontSizeSp: Float = 20f,
    val languageTag: String = "en",
    val audio: DhikrAudioUiState = DhikrAudioUiState(),
    val tasbih: TasbihUiData = TasbihUiData(),
    val tasbihTarget: Int = 33,
    val tasbihHapticEnabled: Boolean = true
) {
    val filteredAdhkar: List<AdhkarItem>
        get() = allAdhkar.filter { it.category == selectedCategory }

    val completedAdhkarCount: Int
        get() = filteredAdhkar.count { (adhkarProgress[it.id] ?: 0) >= it.repeatTarget }

    val filteredDuas: List<QuranDuaItem>
        get() = when (duaFilter) {
            QuranDuaFilter.ALL -> quranDuas
            QuranDuaFilter.RABBANA -> quranDuas.filter { it.isRabbana }
            QuranDuaFilter.FAVORITES -> quranDuas.filter { it.id in favoriteDuaIds }
        }

    val completedDuasCount: Int
        get() = filteredDuas.count { (duaCounts[it.id] ?: 0) > 0 }
}

private data class DhikrUiLocalState(
    val sectionTab: DhikrSectionTab = DhikrSectionTab.ADHKAR,
    val selectedCategory: AdhkarCategory = AdhkarCategory.MORNING,
    val duaFilter: QuranDuaFilter = QuranDuaFilter.ALL,
    val adhkarProgress: Map<String, Int> = emptyMap(),
    val duaCounts: Map<String, Int> = emptyMap(),
    val favoriteDuaIds: Set<String> = emptySet(),
    val fontSizeSp: Float = 20f
)

class DhikrViewModel(
    private val dhikrRepo: DhikrRepository,
    private val audioController: DhikrAudioController,
    private val prefsRepo: UserPreferencesRepository
) : ViewModel() {

    private val _local = MutableStateFlow(DhikrUiLocalState())
    private val _allAdhkar = MutableStateFlow<List<AdhkarItem>>(emptyList())
    private val _quranDuas = MutableStateFlow<List<QuranDuaItem>>(emptyList())

    val phrases: List<TasbihPhrase> = dhikrRepo.tasbihPhrases

    val uiState: StateFlow<DhikrScreenState> = combine(
        _local,
        _allAdhkar,
        _quranDuas,
        combine(
            audioController.state,
            dhikrRepo.tasbihStateFlow,
            prefsRepo.preferencesFlow
        ) { audio, tasbih, prefs -> Triple(audio, tasbih, prefs) }
    ) { local, adhkar, duas, (audio, tasbih, prefs) ->
        DhikrScreenState(
            sectionTab = local.sectionTab,
            selectedCategory = local.selectedCategory,
            allAdhkar = adhkar,
            quranDuas = duas,
            duaFilter = local.duaFilter,
            adhkarProgress = local.adhkarProgress,
            duaCounts = local.duaCounts,
            favoriteDuaIds = local.favoriteDuaIds,
            fontSizeSp = local.fontSizeSp,
            languageTag = prefs.languageTag,
            audio = audio,
            tasbih = tasbih,
            tasbihTarget = prefs.tasbihTarget,
            tasbihHapticEnabled = prefs.tasbihHapticEnabled
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DhikrScreenState())

    init {
        viewModelScope.launch {
            _allAdhkar.value = dhikrRepo.loadVerifiedAdhkarPack()
            _quranDuas.value = dhikrRepo.loadQuranDuasPack()
        }
    }

    fun selectSectionTab(tab: DhikrSectionTab) {
        _local.update { it.copy(sectionTab = tab) }
    }

    fun selectCategory(category: AdhkarCategory) {
        _local.update { it.copy(selectedCategory = category) }
    }

    fun selectDuaFilter(filter: QuranDuaFilter) {
        _local.update { it.copy(duaFilter = filter) }
    }

    fun stepFontSize(deltaSp: Float) {
        _local.update {
            it.copy(fontSizeSp = (it.fontSizeSp + deltaSp).coerceIn(16f, 30f))
        }
    }

    fun incrementAdhkarCount(item: AdhkarItem) {
        _local.update { st ->
            val current = st.adhkarProgress[item.id] ?: 0
            if (current >= item.repeatTarget) return@update st
            st.copy(adhkarProgress = st.adhkarProgress + (item.id to (current + 1)))
        }
    }

    fun resetActiveAdhkarCategory() {
        val activeIds = uiState.value.filteredAdhkar.map { it.id }.toSet()
        _local.update { st ->
            st.copy(adhkarProgress = st.adhkarProgress - activeIds)
        }
    }

    fun incrementDuaCount(dua: QuranDuaItem) {
        _local.update { st ->
            val current = st.duaCounts[dua.id] ?: 0
            st.copy(duaCounts = st.duaCounts + (dua.id to (current + 1)))
        }
    }

    fun resetDuasProgress() {
        _local.update { it.copy(duaCounts = emptyMap()) }
    }

    fun toggleFavoriteDua(duaId: String) {
        _local.update { st ->
            val next = if (duaId in st.favoriteDuaIds) st.favoriteDuaIds - duaId else st.favoriteDuaIds + duaId
            st.copy(favoriteDuaIds = next)
        }
    }

    fun selectSaudiReciter(reciter: SaudiAdhkarReciter) {
        audioController.setReciter(reciter)
    }

    fun toggleSessionAudio() {
        val state = uiState.value
        audioController.toggleSession(state.selectedCategory, state.filteredAdhkar)
    }

    fun toggleItemAudio(item: AdhkarItem) {
        audioController.toggleItem(item)
    }

    fun toggleQuranDuaAudio(dua: QuranDuaItem) {
        audioController.toggleQuranDua(dua)
    }

    fun seekAudioBySeconds(deltaSeconds: Int) {
        audioController.seekBySeconds(deltaSeconds)
    }

    fun selectPhrase(phraseId: String) {
        viewModelScope.launch {
            dhikrRepo.selectTasbihPhrase(phraseId, uiState.value.tasbih)
        }
    }

    fun incrementTasbih() {
        viewModelScope.launch {
            dhikrRepo.incrementTasbih(uiState.value.tasbih)
        }
    }

    fun resetTasbihCurrent() {
        viewModelScope.launch {
            dhikrRepo.resetTasbihCurrent(uiState.value.tasbih)
        }
    }

    fun setTasbihTarget(target: Int) {
        viewModelScope.launch {
            prefsRepo.setTasbihTarget(target)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioController.stop()
    }
}
