package com.example.ui.quran

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.designsystem.AmiriArabicFamily
import com.example.core.designsystem.NotoNaskhArabicFamily
import com.example.core.designsystem.QuranFontProvider
import com.example.core.designsystem.ScheherazadeNewFamily
import com.example.data.local.db.QuranAyahEntity
import com.example.data.local.db.QuranBookmarkEntity
import com.example.data.preferences.QuranReaderTheme
import com.example.domain.quran.QuranMetadata
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranIndexSheet(
    bookmarks: List<QuranBookmarkEntity>,
    savedAyahKey: String,
    savedPage: Int,
    searchQuery: String,
    searchResults: List<QuranAyahEntity>,
    onSearchQueryChange: (String) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val filteredSurahs = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            QuranMetadata.surahs
        } else {
            QuranMetadata.surahs.filter {
                it.englishName.contains(searchQuery, ignoreCase = true) ||
                    it.arabicName.contains(searchQuery) ||
                    it.number.toString() == searchQuery.trim()
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(500.dp)
        ) {
            // Quick Continue from Saved Position Card
            Surface(
                onClick = {
                    onJumpToPage(savedPage)
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ms_bookmark),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.quran_saved_at_label, "$savedAyahKey · ${stringResource(R.string.quran_page_label, savedPage)}"),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.quran_surahs)) },
                    modifier = Modifier.testTag("quran_index_tab_surahs")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.quran_juz)) },
                    modifier = Modifier.testTag("quran_index_tab_juz")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(stringResource(R.string.quran_bookmarks)) },
                    modifier = Modifier.testTag("quran_index_tab_bookmarks")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(stringResource(R.string.quran_search)) },
                    modifier = Modifier.testTag("quran_index_tab_search")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedTab) {
                0 -> {
                    LazyColumn {
                        items(filteredSurahs, key = { it.number }) { s ->
                            Surface(
                                onClick = {
                                    onJumpToPage(s.startPage)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${s.number}.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(34.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.englishName,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${stringResource(R.string.quran_ayah_count, s.ayahCount)} · ${
                                                stringResource(R.string.quran_page_label, s.startPage)
                                            }",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = s.arabicName,
                                        fontFamily = ScheherazadeNewFamily,
                                        fontSize = 20.sp
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }

                1 -> {
                    LazyColumn {
                        items(QuranMetadata.juzList, key = { it.number }) { j ->
                            Surface(
                                onClick = {
                                    onJumpToPage(j.startPage)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.quran_juz_label, j.number),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = stringResource(R.string.quran_page_label, j.startPage),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }

                2 -> {
                    if (bookmarks.isEmpty()) {
                        Text(
                            text = stringResource(R.string.quran_bookmarks),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        LazyColumn {
                            items(bookmarks, key = { it.pageNumber }) { bm ->
                                Surface(
                                    onClick = {
                                        onJumpToPage(bm.pageNumber)
                                        onDismiss()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ms_bookmark),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = bm.label,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                        }
                    }
                }

                3 -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        label = { Text(stringResource(R.string.quran_search_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quran_search_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn {
                        items(filteredSurahs.take(10), key = { "s_${it.number}" }) { s ->
                            Surface(
                                onClick = {
                                    onJumpToPage(s.startPage)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${s.number}. ${s.englishName}", style = MaterialTheme.typography.bodyLarge)
                                    Text(s.arabicName, fontFamily = ScheherazadeNewFamily, fontSize = 18.sp)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }
                        items(searchResults, key = { it.ayahKey }) { ayah ->
                            Surface(
                                onClick = {
                                    onJumpToPage(ayah.pageNumber)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)) {
                                    Text(
                                        text = "${ayah.ayahKey} · ${stringResource(R.string.quran_page_label, ayah.pageNumber)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = ayah.arabicUthmani,
                                        fontFamily = ScheherazadeNewFamily,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    if (ayah.translationText.isNotBlank()) {
                                        Text(
                                            text = ayah.translationText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahDetailSheet(
    ayah: QuranAyahEntity,
    onPlayFromAyah: () -> Unit,
    onSaveStopPoint: () -> Unit,
    onDismiss: () -> Unit
) {
    val surah = QuranMetadata.surahByNumber(ayah.surahNumber)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${surah?.arabicName ?: ""} · ${surah?.englishName ?: ayah.surahNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${ayah.ayahKey} · ${stringResource(R.string.quran_page_label, ayah.pageNumber)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Button(
                    onClick = {
                        onPlayFromAyah()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("play_from_ayah_button")
                ) {
                    Icon(painter = painterResource(R.drawable.ms_play_arrow), contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.quran_play_from_ayah))
                }
            }

            OutlinedButton(
                onClick = {
                    onSaveStopPoint()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_stop_point_ayah_button")
            ) {
                Icon(painter = painterResource(R.drawable.ms_bookmark), contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.quran_bookmark_here))
            }

            Text(
                text = ayah.arabicUthmani,
                fontFamily = ScheherazadeNewFamily,
                fontSize = 24.sp,
                lineHeight = 42.sp
            )

            Text(
                text = stringResource(R.string.quran_translation_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = ayah.translationText.ifBlank { stringResource(R.string.quran_tafsir_missing) },
                style = MaterialTheme.typography.bodyLarge
            )

            Text(
                text = stringResource(R.string.quran_tafsir_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = ayah.tafsirText.ifBlank { stringResource(R.string.quran_tafsir_missing) },
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = stringResource(R.string.quran_integrity_verified),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranAppearanceSheet(
    fontSizeSp: Float,
    fontId: String,
    readerTheme: QuranReaderTheme,
    reciterId: String,
    showTranslation: Boolean,
    cachedPageCount: Int,
    onFontSizeChange: (Float) -> Unit,
    onFontIdChange: (String) -> Unit,
    onThemeChange: (QuranReaderTheme) -> Unit,
    onReciterChange: (String) -> Unit,
    onShowTranslationChange: (Boolean) -> Unit,
    onDownloadFullQuran: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
                fontFamily = QuranFontProvider.getQuranFontById(fontId),
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.6f).sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Text(
                text = "${fontSizeSp.roundToInt()} sp",
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = fontSizeSp,
                onValueChange = onFontSizeChange,
                valueRange = 18f..36f,
                modifier = Modifier.testTag("quran_font_slider")
            )

            Text(
                text = stringResource(R.string.quran_font_style),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val fonts = listOf(
                    Triple("scheherazade", R.string.quran_font_scheherazade, ScheherazadeNewFamily),
                    Triple("amiri", R.string.quran_font_amiri, AmiriArabicFamily),
                    Triple("noto_naskh", R.string.quran_font_noto, NotoNaskhArabicFamily)
                )
                fonts.forEach { (id, labelRes, family) ->
                    FilterChip(
                        selected = fontId == id,
                        onClick = { onFontIdChange(id) },
                        label = { Text(stringResource(labelRes), fontFamily = family) },
                        modifier = Modifier.testTag("quran_font_chip_$id")
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = readerTheme == QuranReaderTheme.EMERALD,
                    onClick = { onThemeChange(QuranReaderTheme.EMERALD) },
                    label = { Text(stringResource(R.string.quran_theme_emerald)) },
                    modifier = Modifier.testTag("quran_theme_emerald_chip")
                )
                FilterChip(
                    selected = readerTheme == QuranReaderTheme.LIGHT,
                    onClick = { onThemeChange(QuranReaderTheme.LIGHT) },
                    label = { Text(stringResource(R.string.quran_theme_light)) },
                    modifier = Modifier.testTag("quran_theme_light_chip")
                )
                FilterChip(
                    selected = readerTheme == QuranReaderTheme.SEPIA,
                    onClick = { onThemeChange(QuranReaderTheme.SEPIA) },
                    label = { Text(stringResource(R.string.quran_theme_sepia)) },
                    modifier = Modifier.testTag("quran_theme_sepia_chip")
                )
                FilterChip(
                    selected = readerTheme == QuranReaderTheme.NIGHT,
                    onClick = { onThemeChange(QuranReaderTheme.NIGHT) },
                    label = { Text(stringResource(R.string.quran_theme_night)) },
                    modifier = Modifier.testTag("quran_theme_night_chip")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.quran_show_translation),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = showTranslation,
                    onCheckedChange = onShowTranslationChange,
                    modifier = Modifier.testTag("quran_translation_toggle")
                )
            }

            Text(
                text = stringResource(R.string.quran_reciter),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            QuranMetadata.reciters.forEach { reciter ->
                FilterChip(
                    selected = reciter.id == reciterId,
                    onClick = { onReciterChange(reciter.id) },
                    label = { Text("${reciter.arabicName} · ${reciter.name}") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reciter_chip_${reciter.id}")
                )
            }

            OutlinedButton(
                onClick = {
                    onDownloadFullQuran()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("appearance_download_full_quran_button")
            ) {
                Icon(painter = painterResource(R.drawable.ms_download), contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("${stringResource(R.string.quran_download_full)} ($cachedPageCount/604)")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
