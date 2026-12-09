package com.example.ui.dhikr

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.AmiriArabicFamily
import com.example.core.designsystem.IslamCard
import com.example.data.dhikr.AdhkarCategory
import com.example.data.dhikr.SaudiAdhkarReciter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DhikrScreen(
    viewModel: DhikrViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Sleek 3-segment mode switcher: Adhkar | Quranic Duas | Tasbih
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SectionPillButton(
                        label = stringResource(R.string.dhikr_tab_adhkar),
                        selected = state.sectionTab == DhikrSectionTab.ADHKAR,
                        onClick = { viewModel.selectSectionTab(DhikrSectionTab.ADHKAR) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dhikr_tab_adhkar")
                    )
                    SectionPillButton(
                        label = stringResource(R.string.dhikr_tab_duas),
                        selected = state.sectionTab == DhikrSectionTab.QURAN_DUAS,
                        onClick = { viewModel.selectSectionTab(DhikrSectionTab.QURAN_DUAS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dhikr_tab_duas")
                    )
                    SectionPillButton(
                        label = stringResource(R.string.dhikr_tab_tasbih),
                        selected = state.sectionTab == DhikrSectionTab.TASBIH,
                        onClick = { viewModel.selectSectionTab(DhikrSectionTab.TASBIH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dhikr_tab_tasbih")
                    )
                }
            }

            when (state.sectionTab) {
                DhikrSectionTab.ADHKAR -> {
                    val morningCount = state.allAdhkar.count { it.category == AdhkarCategory.MORNING }
                    val eveningCount = state.allAdhkar.count { it.category == AdhkarCategory.EVENING }
                    val list = state.filteredAdhkar

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 18.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        item(key = "adhkar_header") {
                            DhikrTopControlsBar(
                                title = stringResource(R.string.dhikr_tab_adhkar),
                                subtitle = stringResource(R.string.dhikr_header_subtitle),
                                onDecreaseFont = { viewModel.stepFontSize(-1.5f) },
                                onIncreaseFont = { viewModel.stepFontSize(1.5f) },
                                onReset = viewModel::resetActiveAdhkarCategory
                            )
                        }

                        item(key = "morning_evening_cards") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MorningEveningSelectorCards(
                                    selectedCategory = state.selectedCategory,
                                    morningCount = morningCount,
                                    eveningCount = eveningCount,
                                    onSelect = viewModel::selectCategory
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = state.selectedCategory == AdhkarCategory.AFTER_PRAYER,
                                        onClick = { viewModel.selectCategory(AdhkarCategory.AFTER_PRAYER) },
                                        label = { Text(stringResource(R.string.dhikr_cat_after_prayer)) },
                                        modifier = Modifier.testTag("dhikr_cat_after_prayer")
                                    )
                                    FilterChip(
                                        selected = state.selectedCategory == AdhkarCategory.SLEEP,
                                        onClick = { viewModel.selectCategory(AdhkarCategory.SLEEP) },
                                        label = { Text(stringResource(R.string.dhikr_cat_sleep)) },
                                        modifier = Modifier.testTag("dhikr_cat_sleep")
                                    )
                                }
                            }
                        }

                        item(key = "audio_player") {
                            SaudiAudioPlayerCard(
                                category = state.selectedCategory,
                                audioState = state.audio,
                                onToggleSession = viewModel::toggleSessionAudio,
                                onSeek = viewModel::seekAudioBySeconds,
                                onSelectReciter = viewModel::selectSaudiReciter
                            )
                        }

                        item(key = "adhkar_progress") {
                            DhikrProgressSummaryCard(
                                completed = state.completedAdhkarCount,
                                total = list.size,
                                title = stringResource(R.string.dhikr_progress_title),
                                subtitle = stringResource(R.string.dhikr_progress_subtitle)
                            )
                        }

                        if (list.isEmpty()) {
                            item(key = "adhkar_empty") {
                                IslamCard(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ms_spa),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.dhikr_missing_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = stringResource(R.string.dhikr_missing_desc),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(list, key = { _, it -> it.id }) { idx, item ->
                                val isThisItem = state.audio.activeItemId == item.id
                                AdhkarEntryCard(
                                    index = idx + 1,
                                    item = item,
                                    currentCount = state.adhkarProgress[item.id] ?: 0,
                                    languageTag = state.languageTag,
                                    fontSizeSp = state.fontSizeSp,
                                    isPlayingItem = isThisItem && state.audio.isPlaying,
                                    isLoadingItem = isThisItem && state.audio.isLoading,
                                    onTapCount = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.incrementAdhkarCount(item)
                                    },
                                    onToggleAudio = { viewModel.toggleItemAudio(item) },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(item.arabicText))
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                )
                            }
                        }
                    }
                }

                DhikrSectionTab.QURAN_DUAS -> {
                    val filteredDuas = state.filteredDuas
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 18.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        item(key = "duas_header") {
                            DhikrTopControlsBar(
                                title = stringResource(R.string.dhikr_tab_duas),
                                subtitle = stringResource(R.string.dua_header_subtitle, state.quranDuas.size),
                                onDecreaseFont = { viewModel.stepFontSize(-1.5f) },
                                onIncreaseFont = { viewModel.stepFontSize(1.5f) },
                                onReset = viewModel::resetDuasProgress
                            )
                        }

                        item(key = "duas_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = state.duaFilter == QuranDuaFilter.ALL,
                                            onClick = { viewModel.selectDuaFilter(QuranDuaFilter.ALL) },
                                            label = { Text(stringResource(R.string.dua_filter_all)) },
                                            modifier = Modifier.testTag("dua_filter_all")
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = state.duaFilter == QuranDuaFilter.RABBANA,
                                            onClick = { viewModel.selectDuaFilter(QuranDuaFilter.RABBANA) },
                                            label = { Text(stringResource(R.string.dua_filter_rabbana)) },
                                            modifier = Modifier.testTag("dua_filter_rabbana")
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = state.duaFilter == QuranDuaFilter.FAVORITES,
                                            onClick = { viewModel.selectDuaFilter(QuranDuaFilter.FAVORITES) },
                                            label = { Text(stringResource(R.string.dua_filter_favorites)) },
                                            modifier = Modifier.testTag("dua_filter_favs")
                                        )
                                    }
                                }

                                // Saudi Reciter bar for Quranic Duas audio
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SaudiAdhkarReciter.entries.forEach { sheikh ->
                                        val chosen = state.audio.reciter == sheikh
                                        Surface(
                                            onClick = { viewModel.selectSaudiReciter(sheikh) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (chosen) {
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(
                                                0.7.dp,
                                                if (chosen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = sheikh.arabicName,
                                                fontFamily = AmiriArabicFamily,
                                                fontSize = 12.sp,
                                                color = if (chosen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "duas_progress") {
                            DhikrProgressSummaryCard(
                                completed = state.completedDuasCount,
                                total = filteredDuas.size,
                                title = stringResource(R.string.dhikr_tab_duas),
                                subtitle = stringResource(R.string.dua_header_subtitle, filteredDuas.size)
                            )
                        }

                        if (state.audio.errorOccurred) {
                            item(key = "duas_audio_error") {
                                IslamCard(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.dhikr_audio_offline_note),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }

                        if (filteredDuas.isEmpty()) {
                            item(key = "duas_empty") {
                                IslamCard {
                                    Text(
                                        text = stringResource(R.string.dua_empty_filter),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(filteredDuas, key = { _, it -> it.id }) { idx, dua ->
                                val isThisDua = state.audio.activeItemId == dua.id
                                QuranDuaEntryCard(
                                    index = idx + 1,
                                    dua = dua,
                                    currentCount = state.duaCounts[dua.id] ?: 0,
                                    isFavorite = dua.id in state.favoriteDuaIds,
                                    languageTag = state.languageTag,
                                    fontSizeSp = state.fontSizeSp,
                                    isPlaying = isThisDua && state.audio.isPlaying,
                                    isLoading = isThisDua && state.audio.isLoading,
                                    onTapCount = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.incrementDuaCount(dua)
                                    },
                                    onToggleFavorite = { viewModel.toggleFavoriteDua(dua.id) },
                                    onToggleAudio = { viewModel.toggleQuranDuaAudio(dua) },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(dua.arabicText))
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                )
                            }
                        }
                    }
                }

                DhikrSectionTab.TASBIH -> {
                    val activePhrase = viewModel.phrases.firstOrNull { it.id == state.tasbih.phraseId }
                        ?: viewModel.phrases.first()

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(viewModel.phrases, key = { it.id }) { phrase ->
                            FilterChip(
                                selected = phrase.id == activePhrase.id,
                                onClick = { viewModel.selectPhrase(phrase.id) },
                                label = { Text(phrase.transliteration) },
                                modifier = Modifier.testTag("tasbih_phrase_${phrase.id}")
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(33, 99, 100, 0).forEach { target ->
                            FilterChip(
                                selected = state.tasbihTarget == target,
                                onClick = { viewModel.setTasbihTarget(target) },
                                label = {
                                    Text(
                                        if (target == 0) stringResource(R.string.tasbih_free)
                                        else stringResource(R.string.tasbih_target, target)
                                    )
                                },
                                modifier = Modifier.testTag("tasbih_target_$target")
                            )
                        }
                    }

                    val progress = if (state.tasbihTarget > 0) {
                        (state.tasbih.currentCount % state.tasbihTarget).let { mod ->
                            if (state.tasbih.currentCount > 0 && mod == 0) 1f
                            else mod.toFloat() / state.tasbihTarget.toFloat()
                        }
                    } else {
                        0f
                    }
                    val animatedProgress by animateFloatAsState(targetValue = progress, label = "tasbih_ring")
                    val ringTrack = MaterialTheme.colorScheme.surfaceVariant
                    val ringFill = MaterialTheme.colorScheme.secondary

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            onClick = {
                                if (state.tasbihHapticEnabled) {
                                    val nextVal = state.tasbih.currentCount + 1
                                    val hitTarget = state.tasbihTarget > 0 && nextVal % state.tasbihTarget == 0
                                    haptics.performHapticFeedback(
                                        if (hitTarget) HapticFeedbackType.LongPress
                                        else HapticFeedbackType.TextHandleMove
                                    )
                                }
                                viewModel.incrementTasbih()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(230.dp)
                                .testTag("tasbih_tap_circle")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                    drawArc(
                                        color = ringTrack,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    if (state.tasbihTarget > 0) {
                                        drawArc(
                                            color = ringFill,
                                            startAngle = -90f,
                                            sweepAngle = 360f * animatedProgress,
                                            useCenter = false,
                                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = activePhrase.arabic,
                                        fontFamily = AmiriArabicFamily,
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Text(
                                        text = "${state.tasbih.currentCount}",
                                        style = MaterialTheme.typography.displayMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = stringResource(R.string.tasbih_tap_hint),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    IslamCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.tasbih_today, state.tasbih.todayCount),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = stringResource(R.string.tasbih_total, state.tasbih.totalCount.toInt()),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = viewModel::resetTasbihCurrent,
                                modifier = Modifier.testTag("tasbih_reset_button")
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ms_refresh),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.tasbih_reset))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionPillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
        modifier = modifier.height(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}
