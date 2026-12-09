package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.IslamCard
import com.example.core.localization.AppLanguage
import com.example.data.preferences.ThemeMode
import com.example.domain.prayer.PrayerId
import com.example.domain.quran.QuranMetadata
import com.example.ui.prayer.PrayerViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: PrayerViewModel,
    tasbihCount: Int,
    nearestMosqueHint: String?,
    onOpenCitySearch: () -> Unit,
    onOpenNearbyMosques: () -> Unit,
    onOpenCalculationSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenZakat: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cachedPages by viewModel.cachedQuranPagesCount.collectAsStateWithLifecycle()
    val audioStats by viewModel.audioCacheStats.collectAsStateWithLifecycle()
    val prefs = state.preferences

    var showLanguageSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshCacheStats()
    }

    val currentLang = AppLanguage.fromTag(prefs.languageTag)
    val dhuhrConfig = prefs.notifications.configFor(PrayerId.DHUHR)
    val soundBadge = if (prefs.notifications.masterMute) {
        stringResource(R.string.alert_mode_silent)
    } else {
        stringResource(dhuhrConfig.soundId.titleRes)
    }
    val mapBadge = nearestMosqueHint ?: prefs.selectedLocation.cityName

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar with Back and Gold Settings Headline matching IMG_0069
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.secondary
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_arrow_back),
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Section 1: Main Essentials (پێدڤیێن سەرەکی)
            Text(
                text = stringResource(R.string.settings_main_essentials),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            IslamCard {
                SettingsReferenceRow(
                    title = stringResource(R.string.settings_change_city),
                    badgeText = prefs.selectedLocation.cityName,
                    iconRes = R.drawable.ms_near_me,
                    testTag = "settings_city_row",
                    onClick = onOpenCitySearch
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.mosques_tab_map),
                    badgeText = mapBadge,
                    iconRes = R.drawable.ms_map,
                    testTag = "settings_map_row",
                    onClick = onOpenNearbyMosques
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.settings_sound_alerts),
                    badgeText = soundBadge,
                    iconRes = R.drawable.ms_volume_up,
                    testTag = "settings_notif_row",
                    onClick = onOpenNotificationSettings
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.settings_change_language),
                    badgeText = currentLang.nativeName,
                    imageVector = Icons.Rounded.Language,
                    testTag = "settings_language_row",
                    onClick = { showLanguageSheet = true }
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.dhikr_tab_tasbih),
                    badgeText = tasbihCount.toString(),
                    iconRes = R.drawable.ms_dhikr_hands,
                    testTag = "settings_tasbih_row",
                    onClick = onOpenTasbih
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.zakat_title),
                    badgeText = stringResource(R.string.prayer_zakat_card_badge),
                    iconRes = R.drawable.ms_donate,
                    testTag = "settings_zakat_row",
                    onClick = onOpenZakat
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.settings_support_app),
                    badgeText = "FIB",
                    iconRes = R.drawable.ms_donate,
                    testTag = "settings_donate_row",
                    onClick = onOpenDonate
                )
            }

            // Section 2: About & More Settings (دەربارە و پەیوەندی)
            Text(
                text = stringResource(R.string.settings_about_section),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            IslamCard {
                SettingsReferenceRow(
                    title = stringResource(R.string.settings_prayer_calc),
                    badgeText = stringResource(prefs.calculationMethod.titleRes),
                    iconRes = R.drawable.ms_tune,
                    testTag = "settings_calc_row",
                    onClick = onOpenCalculationSettings
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.settings_appearance_media),
                    badgeText = stringResource(
                        when (prefs.themeMode) {
                            ThemeMode.SYSTEM -> R.string.theme_system
                            ThemeMode.LIGHT -> R.string.theme_light
                            ThemeMode.DARK -> R.string.theme_dark
                        }
                    ),
                    imageVector = Icons.Rounded.Palette,
                    testTag = "settings_appearance_row",
                    onClick = { showAppearanceSheet = true }
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.settings_contact_us),
                    badgeText = null,
                    imageVector = Icons.Rounded.MailOutline,
                    testTag = "settings_contact_row",
                    onClick = { showContactDialog = true }
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.settings_licenses),
                    badgeText = null,
                    imageVector = Icons.Rounded.Verified,
                    testTag = "settings_licenses_row",
                    onClick = { showLicensesDialog = true }
                )
                RowDivider()
                SettingsReferenceRow(
                    title = stringResource(R.string.settings_privacy),
                    badgeText = null,
                    imageVector = Icons.Rounded.Lock,
                    testTag = "settings_privacy_row",
                    onClick = { showPrivacyDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showLanguageSheet) {
        ModalBottomSheet(onDismissRequest = { showLanguageSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_change_language),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = currentLang == lang,
                            onClick = {
                                viewModel.setLanguage(lang.tag)
                                showLanguageSheet = false
                            },
                            label = { Text(lang.nativeName) },
                            modifier = Modifier.testTag("lang_chip_${lang.tag}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showAppearanceSheet) {
        ModalBottomSheet(onDismissRequest = { showAppearanceSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val labelRes = when (mode) {
                            ThemeMode.SYSTEM -> R.string.theme_system
                            ThemeMode.LIGHT -> R.string.theme_light
                            ThemeMode.DARK -> R.string.theme_dark
                        }
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Text(
                    text = stringResource(R.string.settings_quran_reciter),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuranMetadata.reciters.forEach { reciter ->
                        FilterChip(
                            selected = prefs.quranReciterId == reciter.id,
                            onClick = { viewModel.setDefaultReciter(reciter.id) },
                            label = { Text(reciter.name) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_reciter_${reciter.id}")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Text(
                    text = stringResource(R.string.settings_downloads),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = stringResource(R.string.downloads_pages_cached, cachedPages),
                    style = MaterialTheme.typography.bodyLarge
                )
                val mbText = String.format("%.1f MB", audioStats.audioBytes / (1024f * 1024f))
                Text(
                    text = stringResource(R.string.downloads_audio_cached, audioStats.audioFileCount, mbText),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = viewModel::clearAudioCache,
                        modifier = Modifier.testTag("clear_audio_cache_button")
                    ) {
                        Text(stringResource(R.string.downloads_clear_audio))
                    }
                    OutlinedButton(
                        onClick = viewModel::clearQuranPagesCache,
                        modifier = Modifier.testTag("clear_quran_cache_button")
                    ) {
                        Text(stringResource(R.string.downloads_clear_quran))
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showContactDialog) {
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            title = { Text(stringResource(R.string.settings_contact_us)) },
            text = { Text(stringResource(R.string.settings_contact_body)) },
            confirmButton = {
                TextButton(onClick = { showContactDialog = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text(stringResource(R.string.settings_licenses)) },
            text = { Text(stringResource(R.string.settings_licenses_body)) },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.settings_privacy)) },
            text = { Text(stringResource(R.string.settings_privacy_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        )
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsReferenceRow(
    title: String,
    badgeText: String?,
    testTag: String,
    onClick: () -> Unit,
    iconRes: Int? = null,
    imageVector: ImageVector? = null
) {
    Surface(
        onClick = onClick,
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    iconRes != null -> Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    imageVector != null -> Icon(
                        imageVector = imageVector,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 135.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Icon(
                painter = painterResource(R.drawable.ms_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
