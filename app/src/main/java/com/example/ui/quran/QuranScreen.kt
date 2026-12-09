package com.example.ui.quran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.MushafBookPalette
import com.example.core.designsystem.MushafEmeraldPalette
import com.example.core.designsystem.MushafNightPalette
import com.example.core.designsystem.MushafPageFrame
import com.example.core.designsystem.MushafParchmentPalette
import com.example.core.designsystem.MushafSepiaPalette
import com.example.core.designsystem.QuranFontProvider
import com.example.core.designsystem.QuranSmartBookBackdrop
import com.example.core.designsystem.ScheherazadeNewFamily
import com.example.core.designsystem.SurahHeaderOrnament
import com.example.data.local.db.QuranAyahEntity
import com.example.data.preferences.QuranReaderTheme
import com.example.domain.quran.QuranMetadata
import com.example.domain.quran.QuranRepeatMode
import kotlinx.coroutines.launch

@Composable
fun QuranScreen(
    viewModel: QuranViewModel,
    modifier: Modifier = Modifier
) {
    val initialSavedPage by viewModel.initialSavedPage.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val palette = remember(prefs.quranTheme) {
        when (prefs.quranTheme) {
            QuranReaderTheme.EMERALD -> MushafEmeraldPalette
            QuranReaderTheme.LIGHT -> MushafParchmentPalette
            QuranReaderTheme.SEPIA -> MushafSepiaPalette
            QuranReaderTheme.NIGHT -> MushafNightPalette
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.saveOnLifecycleStop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    QuranSmartBookBackdrop(palette = palette, modifier = modifier.fillMaxSize()) {
        val readyPage = initialSavedPage
        if (readyPage == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.goldAccent)
            }
        } else {
            QuranSmartBookContent(
                viewModel = viewModel,
                initialPage = readyPage,
                palette = palette
            )
        }
    }
}

@Composable
private fun QuranSmartBookContent(
    viewModel: QuranViewModel,
    initialPage: Int,
    palette: MushafBookPalette
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val currentPage by viewModel.currentPage.collectAsStateWithLifecycle()
    val pageAyahs by viewModel.pageAyahs.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val cachedCount by viewModel.cachedPageCount.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val isAudioMode by viewModel.isAudioMode.collectAsStateWithLifecycle()
    val isPageLoading by viewModel.isPageLoading.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgressText.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val savedConfirmationVisible by viewModel.savedConfirmationVisible.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(initialPage = (initialPage - 1).coerceIn(0, 603)) { 604 }
    val scope = rememberCoroutineScope()

    var showIndexSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var selectedAyahForDetail by remember { mutableStateOf<QuranAyahEntity?>(null) }

    val quranFontFamily = remember(prefs.quranFontId) {
        QuranFontProvider.getQuranFontById(prefs.quranFontId)
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage + 1 }.collect { page ->
            viewModel.onPageSelected(page)
        }
    }

    // Auto-flip book pages during continuous Quran playback
    LaunchedEffect(audioState.pageNumber, audioState.isPlaying) {
        if (audioState.isPlaying && audioState.pageNumber in 1..604) {
            val targetIdx = audioState.pageNumber - 1
            if (pagerState.currentPage != targetIdx && !pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(targetIdx)
            }
        }
    }

    val isBookmarked = bookmarks.any { it.pageNumber == currentPage }
    val primarySurah = QuranMetadata.primarySurahForPage(currentPage)
    val juzNumber = QuranMetadata.juzForPage(currentPage)
    val appLayoutDirection = LocalLayoutDirection.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Smart Reader Top Navigation & Save Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { showIndexSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.dockSurface,
                    border = BorderStroke(0.9.dp, palette.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quran_index_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سورة ${primarySurah.arabicName} · ${primarySurah.englishName}",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = palette.dockOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${stringResource(R.string.quran_juz_label, juzNumber)} · ${stringResource(R.string.quran_page_label, currentPage)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.goldAccent,
                                maxLines = 1
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.ms_list),
                            contentDescription = stringResource(R.string.quran_surahs),
                            tint = palette.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Explicit Save Position Button (in addition to Auto-Save)
                Surface(
                    onClick = { viewModel.saveReadingPosition() },
                    shape = RoundedCornerShape(16.dp),
                    color = if (savedConfirmationVisible) palette.goldAccent else palette.dockSurface,
                    border = BorderStroke(0.9.dp, palette.goldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("quran_save_position_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                if (savedConfirmationVisible) R.drawable.ms_check else R.drawable.ms_bookmark
                            ),
                            contentDescription = stringResource(R.string.quran_save_position),
                            tint = if (savedConfirmationVisible) palette.backdropTop else palette.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.quran_save_position),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (savedConfirmationVisible) palette.backdropTop else palette.dockOnSurface,
                            maxLines = 1
                        )
                    }
                }

                // Bookmark Page Button
                Surface(
                    onClick = { viewModel.toggleBookmark(currentPage, isBookmarked) },
                    shape = CircleShape,
                    color = palette.dockSurface,
                    border = BorderStroke(0.9.dp, palette.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("quran_bookmark_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(
                                if (isBookmarked) R.drawable.ms_bookmark else R.drawable.ms_bookmark_border
                            ),
                            contentDescription = stringResource(R.string.quran_bookmarks),
                            tint = if (isBookmarked) palette.goldAccent else palette.dockOnSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Fonts, Themes & Appearance Button (clearly visible gold icon)
                Surface(
                    onClick = { showAppearanceSheet = true },
                    shape = CircleShape,
                    color = palette.dockSurface,
                    border = BorderStroke(0.9.dp, palette.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("quran_appearance_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ms_tune),
                            contentDescription = stringResource(R.string.settings_theme),
                            tint = palette.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Saved position confirmation or status banner
            AnimatedVisibility(
                visible = savedConfirmationVisible,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.goldAccent.copy(alpha = 0.18f),
                    border = BorderStroke(0.8.dp, palette.goldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_check),
                            contentDescription = null,
                            tint = palette.goldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${stringResource(R.string.quran_saved_confirmation)} · ${prefs.quranSavedAyahKey}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.dockOnSurface
                        )
                    }
                }
            }

            if (statusBanner != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusBanner ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::clearBanner) {
                            Text(stringResource(R.string.action_ok))
                        }
                    }
                }
            }

            if (downloadProgress != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.dockSurface,
                    border = BorderStroke(0.8.dp, palette.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${stringResource(R.string.quran_downloading)} ($downloadProgress)",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.goldAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Madani Smart Mushaf Book Pager (RTL right-to-left page turns)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("quran_mushaf_pager")
                ) { pageIndex ->
                    val pageNum = pageIndex + 1
                    CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                        if (pageNum == currentPage) {
                            MushafPageContent(
                                pageNumber = pageNum,
                                ayahs = pageAyahs,
                                isLoadingPage = isPageLoading,
                                activeAyahKey = audioState.activeAyahKey,
                                savedAyahKey = prefs.quranSavedAyahKey,
                                showTranslation = prefs.quranShowTranslation,
                                fontSizeSp = prefs.quranFontSizeSp,
                                fontFamily = quranFontFamily,
                                cachedPageCount = cachedCount,
                                palette = palette,
                                onAyahClick = { selectedAyahForDetail = it },
                                onDownloadPage = viewModel::downloadCurrentPage,
                                onDownloadFull = viewModel::downloadFullQuran
                            )
                        } else {
                            MushafPageFrame(
                                borderColor = palette.ornamentBorder,
                                goldColor = palette.goldAccent,
                                backgroundColor = palette.pageSurface,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.quran_page_label, pageNum),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.secondaryInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Modern Smart Audio & 3-Sheikh Reciter Dock
            if (isAudioMode || audioState.isPlaying || audioState.isPaused) {
                QuranSmartAudioDock(
                    palette = palette,
                    reciterId = prefs.quranReciterId,
                    audioIsPlaying = audioState.isPlaying,
                    audioIsPaused = audioState.isPaused,
                    audioIsLoading = audioState.isLoading,
                    activeAyahKey = audioState.activeAyahKey,
                    savedAyahKey = prefs.quranSavedAyahKey,
                    currentPage = currentPage,
                    repeatMode = audioState.repeatMode,
                    stopAtAyahEnd = audioState.stopAtAyahEnd,
                    onSelectReciter = viewModel::setReciter,
                    onPlayOrResume = viewModel::playOrResumeCurrentPage,
                    onPause = viewModel::pauseAudio,
                    onPrevAyah = viewModel::prevAyah,
                    onNextAyah = viewModel::nextAyah,
                    onStop = viewModel::stopAudio,
                    onToggleStopAtAyahEnd = viewModel::toggleStopAtAyahEnd,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onDownloadPageAudio = viewModel::downloadCurrentPageAudio
                )
            } else {
                Surface(
                    onClick = { viewModel.setAudioMode(true) },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.dockSurface,
                    border = BorderStroke(0.85.dp, palette.goldAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .testTag("quran_open_audio_dock_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ms_volume_up),
                                contentDescription = null,
                                tint = palette.goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.quran_mode_audio)} · ${QuranMetadata.reciterById(prefs.quranReciterId).shortName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.dockOnSurface
                            )
                        }
                        Text(
                            text = stringResource(R.string.quran_saved_at_label, prefs.quranSavedAyahKey),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.goldAccent
                        )
                    }
                }
            }
        }
    }

    if (showIndexSheet) {
        QuranIndexSheet(
            bookmarks = bookmarks,
            savedAyahKey = prefs.quranSavedAyahKey,
            savedPage = prefs.quranPage,
            searchQuery = searchQuery,
            searchResults = searchResults,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onJumpToPage = { page ->
                scope.launch { pagerState.scrollToPage((page - 1).coerceIn(0, 603)) }
            },
            onDismiss = { showIndexSheet = false }
        )
    }

    selectedAyahForDetail?.let { ayah ->
        AyahDetailSheet(
            ayah = ayah,
            onPlayFromAyah = { viewModel.playFromAyah(ayah) },
            onSaveStopPoint = { viewModel.saveReadingPosition(ayah.ayahKey, ayah.pageNumber) },
            onDismiss = { selectedAyahForDetail = null }
        )
    }

    if (showAppearanceSheet) {
        QuranAppearanceSheet(
            fontSizeSp = prefs.quranFontSizeSp,
            fontId = prefs.quranFontId,
            readerTheme = prefs.quranTheme,
            reciterId = prefs.quranReciterId,
            showTranslation = prefs.quranShowTranslation,
            cachedPageCount = cachedCount,
            onFontSizeChange = viewModel::setFontSize,
            onFontIdChange = viewModel::setFontId,
            onThemeChange = viewModel::setReaderTheme,
            onReciterChange = viewModel::setReciter,
            onShowTranslationChange = viewModel::setShowTranslation,
            onDownloadFullQuran = viewModel::downloadFullQuran,
            onDismiss = { showAppearanceSheet = false }
        )
    }
}

@Composable
private fun MushafPageContent(
    pageNumber: Int,
    ayahs: List<QuranAyahEntity>,
    isLoadingPage: Boolean,
    activeAyahKey: String?,
    savedAyahKey: String,
    showTranslation: Boolean,
    fontSizeSp: Float,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    cachedPageCount: Int,
    palette: MushafBookPalette,
    onAyahClick: (QuranAyahEntity) -> Unit,
    onDownloadPage: () -> Unit,
    onDownloadFull: () -> Unit
) {
    val listState = rememberLazyListState()

    // Smooth auto-scroll when playing ayah advances or when opening saved page
    LaunchedEffect(activeAyahKey, savedAyahKey, ayahs) {
        val targetKey = activeAyahKey ?: savedAyahKey
        val idx = ayahs.indexOfFirst { it.ayahKey == targetKey }
        if (idx > 0) {
            listState.animateScrollToItem(idx)
        }
    }

    MushafPageFrame(
        borderColor = palette.ornamentBorder,
        goldColor = palette.goldAccent,
        backgroundColor = palette.pageSurface,
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 2.dp)
    ) {
        when {
            ayahs.isEmpty() && isLoadingPage -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = palette.goldAccent)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.quran_loading_page),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.pageInk,
                        textAlign = TextAlign.Center
                    )
                }
            }
            ayahs.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_menu_book),
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.quran_missing_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.pageInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.quran_missing_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onDownloadPage,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.goldAccent,
                            contentColor = palette.backdropTop
                        ),
                        modifier = Modifier.testTag("download_quran_page_button")
                    ) {
                        Icon(painter = painterResource(R.drawable.ms_download), contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.quran_download_page))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onDownloadFull,
                        border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.goldAccent),
                        modifier = Modifier.testTag("download_full_quran_button")
                    ) {
                        Text("${stringResource(R.string.quran_download_full)} ($cachedPageCount/604)")
                    }
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ayahs, key = { it.ayahKey }) { ayah ->
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (ayah.ayahNumber == 1) {
                                    val surah = QuranMetadata.surahByNumber(ayah.surahNumber)
                                    if (surah != null) {
                                        SurahHeaderOrnament(
                                            surahNameArabic = "سُورَةُ ${surah.arabicName}",
                                            surahSubtitle = "${surah.englishName} · ${
                                                stringResource(R.string.quran_ayah_count, surah.ayahCount)
                                            }",
                                            accentColor = palette.goldAccent,
                                            textColor = palette.pageInk
                                        )
                                        if (ayah.surahNumber != 1 && ayah.surahNumber != 9) {
                                            Text(
                                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
                                                fontFamily = ScheherazadeNewFamily,
                                                fontSize = (fontSizeSp + 2f).sp,
                                                color = palette.goldAccent,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                val isActive = ayah.ayahKey == activeAyahKey
                                val isSavedStop = ayah.ayahKey == savedAyahKey
                                val itemContainer = when {
                                    isActive -> palette.activeHighlight
                                    isSavedStop -> palette.savedHighlight
                                    else -> Color.Transparent
                                }
                                val itemBorder = when {
                                    isActive -> BorderStroke(1.1.dp, palette.goldAccent)
                                    isSavedStop -> BorderStroke(0.9.dp, palette.goldAccent.copy(alpha = 0.55f))
                                    else -> null
                                }

                                Surface(
                                    onClick = { onAyahClick(ayah) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = itemContainer,
                                    border = itemBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ayah_item_${ayah.ayahKey.replace(":", "_")}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val arabicNum = toArabicIndicDigits(ayah.ayahNumber)
                                        val decoratedVerse = buildAnnotatedString {
                                            append(ayah.arabicUthmani)
                                            append(" ")
                                            withStyle(
                                                SpanStyle(
                                                    color = palette.goldAccent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            ) {
                                                append("﴿$arabicNum﴾")
                                            }
                                        }
                                        Text(
                                            text = decoratedVerse,
                                            fontFamily = fontFamily,
                                            fontSize = fontSizeSp.sp,
                                            lineHeight = (fontSizeSp * 1.85f).sp,
                                            color = palette.pageInk,
                                            textAlign = TextAlign.Start,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (showTranslation && ayah.translationText.isNotBlank()) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = ayah.translationText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.secondaryInk,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${stringResource(R.string.quran_page_label, pageNumber)} · ${
                                stringResource(R.string.quran_integrity_verified)
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranSmartAudioDock(
    palette: MushafBookPalette,
    reciterId: String,
    audioIsPlaying: Boolean,
    audioIsPaused: Boolean,
    audioIsLoading: Boolean,
    activeAyahKey: String?,
    savedAyahKey: String,
    currentPage: Int,
    repeatMode: QuranRepeatMode,
    stopAtAyahEnd: Boolean,
    onSelectReciter: (String) -> Unit,
    onPlayOrResume: () -> Unit,
    onPause: () -> Unit,
    onPrevAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onStop: () -> Unit,
    onToggleStopAtAyahEnd: () -> Unit,
    onCycleRepeat: () -> Unit,
    onDownloadPageAudio: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.dockSurface,
        border = BorderStroke(0.95.dp, palette.goldAccent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: 3 Famous Sheikh Quick-Switch Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuranMetadata.reciters.forEach { reciter ->
                    val selected = reciter.id == reciterId
                    Surface(
                        onClick = { onSelectReciter(reciter.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.goldAccent else palette.pageSurface.copy(alpha = 0.65f),
                        border = BorderStroke(
                            0.8.dp,
                            if (selected) palette.goldAccent else palette.goldAccent.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.testTag("reciter_quick_chip_${reciter.id}")
                    ) {
                        Text(
                            text = reciter.arabicName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) palette.backdropTop else palette.dockOnSurface,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Row 2: Main Smart Playback & Ayah-End Stop Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPrevAyah,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("quran_prev_ayah_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_skip_previous),
                            contentDescription = stringResource(R.string.quran_prev_ayah),
                            tint = palette.dockOnSurface
                        )
                    }

                    Surface(
                        onClick = {
                            if (audioIsPlaying) onPause() else onPlayOrResume()
                        },
                        shape = CircleShape,
                        color = palette.goldAccent,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("quran_audio_play_stop_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (audioIsLoading && !audioIsPlaying) {
                                CircularProgressIndicator(
                                    color = palette.backdropTop,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(
                                        if (audioIsPlaying) R.drawable.ms_pause else R.drawable.ms_play_arrow
                                    ),
                                    contentDescription = stringResource(
                                        if (audioIsPlaying) R.string.quran_pause_audio else R.string.quran_play_from_ayah
                                    ),
                                    tint = palette.backdropTop,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onNextAyah,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("quran_next_ayah_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_skip_next),
                            contentDescription = stringResource(R.string.quran_next_ayah),
                            tint = palette.dockOnSurface
                        )
                    }

                    if (audioIsPlaying || audioIsPaused) {
                        IconButton(
                            onClick = onStop,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("quran_stop_audio_button")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ms_stop),
                                contentDescription = stringResource(R.string.btn_stop_adhan),
                                tint = palette.goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Active Ayah + Stop-at-Ayah-End Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onToggleStopAtAyahEnd,
                        shape = RoundedCornerShape(12.dp),
                        color = if (stopAtAyahEnd) palette.goldAccent else Color.Transparent,
                        border = BorderStroke(0.9.dp, palette.goldAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("quran_stop_ayah_end_button")
                    ) {
                        Text(
                            text = stringResource(R.string.quran_stop_ayah_end),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (stopAtAyahEnd) palette.backdropTop else palette.dockOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        onClick = onCycleRepeat,
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        border = BorderStroke(0.8.dp, palette.goldAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("quran_repeat_button")
                    ) {
                        val labelRes = when (repeatMode) {
                            QuranRepeatMode.OFF -> R.string.quran_repeat_off
                            QuranRepeatMode.AYAH -> R.string.quran_repeat_ayah
                            QuranRepeatMode.PAGE -> R.string.quran_repeat_page
                        }
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.goldAccent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    IconButton(
                        onClick = onDownloadPageAudio,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("quran_download_audio_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_download),
                            contentDescription = stringResource(R.string.quran_offline_audio),
                            tint = palette.goldAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Subtle Ayah indicator footer inside dock
            val displayKey = activeAyahKey ?: savedAyahKey
            Text(
                text = "${stringResource(R.string.quran_page_label, currentPage)} · ${stringResource(R.string.quran_saved_at_label, displayKey)}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.secondaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun toArabicIndicDigits(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}
