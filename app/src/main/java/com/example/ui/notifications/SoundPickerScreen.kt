package com.example.ui.notifications

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.notifications.AdhanSoundId
import com.example.domain.notifications.PrayerAlertMode
import com.example.domain.notifications.SoundCategory
import com.example.domain.prayer.PrayerId
import com.example.ui.prayer.PrayerViewModel

private enum class SoundFilter(val labelRes: Int) {
    ALL(R.string.sound_filter_all),
    ADHAN(R.string.sound_filter_adhan),
    TONES(R.string.sound_filter_tones),
    SPECIAL(R.string.sound_filter_special),
    SILENT(R.string.sound_filter_silent)
}

@Composable
fun SoundPickerScreen(
    viewModel: PrayerViewModel,
    initialPrayerName: String?,
    onOpenAdvancedSettings: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        viewModel.stopAdhanPlayback()
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopAdhanPlayback()
        }
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playbackStatus.collectAsStateWithLifecycle()
    val notifPrefs = state.preferences.notifications

    var selectedPrayer by rememberSaveable(initialPrayerName) {
        mutableStateOf(
            initialPrayerName?.let { name ->
                runCatching { PrayerId.valueOf(name) }.getOrNull()
            }
        )
    }
    var selectedFilter by rememberSaveable { mutableStateOf(SoundFilter.ALL) }

    val representativePrayer = selectedPrayer ?: PrayerId.DHUHR
    val activeConfig = notifPrefs.configFor(representativePrayer)
    val isCurrentlySilent = if (selectedPrayer == null) {
        notifPrefs.masterMute
    } else {
        notifPrefs.masterMute ||
            activeConfig.mode == PrayerAlertMode.SILENT ||
            activeConfig.mode == PrayerAlertMode.OFF
    }

    val showSilentTile = selectedFilter == SoundFilter.ALL || selectedFilter == SoundFilter.SILENT
    val filteredSounds = remember(selectedFilter) {
        when (selectedFilter) {
            SoundFilter.ALL -> AdhanSoundId.entries
            SoundFilter.ADHAN -> AdhanSoundId.entries.filter { it.category == SoundCategory.ADHAN }
            SoundFilter.TONES -> AdhanSoundId.entries.filter { it.category == SoundCategory.TONE }
            SoundFilter.SPECIAL -> AdhanSoundId.entries.filter { it.isSpecial }
            SoundFilter.SILENT -> emptyList()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                viewModel.stopAdhanPlayback()
                                onBack()
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .heightIn(min = 44.dp)
                                .testTag("sound_picker_back")
                        ) {
                            Text(
                                text = stringResource(R.string.cd_back),
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = stringResource(R.string.settings_sound_alerts),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.Center)
                        )

                        IconButton(
                            onClick = onOpenAdvancedSettings,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(48.dp)
                                .testTag("sound_picker_advanced")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.notif_settings_title),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Target prayer selector: All Prayers or single prayer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TargetPrayerChip(
                            label = stringResource(R.string.sound_apply_all_prayers),
                            selected = selectedPrayer == null,
                            testTag = "target_prayer_all",
                            onClick = { selectedPrayer = null }
                        )
                        PrayerId.entries.forEach { prayer ->
                            TargetPrayerChip(
                                label = stringResource(prayer.labelRes),
                                selected = selectedPrayer == prayer,
                                testTag = "target_prayer_${prayer.name.lowercase()}",
                                onClick = { selectedPrayer = prayer }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(
                        visible = playback.isPlaying,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val playingSound = playback.soundId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = playingSound?.let {
                                    "${stringResource(it.titleRes)} · ${stringResource(it.subtitleRes)}"
                                } ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = viewModel::stopAdhanPlayback,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .testTag("sound_picker_stop_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.btn_stop_adhan))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::triggerTestNow,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .testTag("sound_picker_test_now")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_test_now),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenAdvancedSettings,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .testTag("sound_picker_notif_settings")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.sound_advanced_notif_btn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                // Horizontal filter pills matching IMG_0111
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoundFilter.entries.forEach { filter ->
                        val isSelected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("sound_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(filter.labelRes),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSecondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 3-Column sound card grid matching IMG_0111
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 20.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (showSilentTile) {
                        item(key = "silent_tile") {
                            SoundGridCard(
                                title = stringResource(R.string.sound_silent_item),
                                subtitle = stringResource(R.string.sound_filter_silent),
                                isSelected = isCurrentlySilent,
                                isPlaying = false,
                                isSilent = true,
                                testTag = "sound_tile_silent",
                                onClick = {
                                    val target = selectedPrayer
                                    if (target == null) {
                                        viewModel.setAllPrayersSilent()
                                    } else {
                                        viewModel.setSinglePrayerSilent(target)
                                    }
                                }
                            )
                        }
                    }

                    items(
                        items = filteredSounds,
                        key = { it.name }
                    ) { sound ->
                        val isCardSelected = !isCurrentlySilent && activeConfig.soundId == sound
                        val isCardPlaying = playback.isPlaying && playback.soundId == sound

                        SoundGridCard(
                            title = stringResource(sound.titleRes),
                            subtitle = stringResource(sound.subtitleRes),
                            isSelected = isCardSelected,
                            isPlaying = isCardPlaying,
                            isSilent = false,
                            testTag = "sound_tile_${sound.name.lowercase()}",
                            onClick = {
                                val target = selectedPrayer
                                if (target == null) {
                                    viewModel.applySoundToAllPrayers(sound)
                                } else {
                                    viewModel.setPrayerSound(target, sound)
                                }
                                viewModel.previewSound(representativePrayer, sound)
                            }
                        )
                    }

                    item(span = { GridItemSpan(3) }) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetPrayerChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            }
        ),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SoundGridCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    isPlaying: Boolean,
    isSilent: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val activeHighlight = isSelected || isPlaying
    val borderColor = if (activeHighlight) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }
    val containerColor = if (activeHighlight) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
    }
    val badgeColor = if (activeHighlight) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (activeHighlight) 1.6.dp else 0.9.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 124.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isSilent -> Icons.AutoMirrored.Rounded.VolumeOff
                        activeHighlight -> Icons.Rounded.GraphicEq
                        else -> Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = title,
                    tint = when {
                        activeHighlight && !isSilent -> MaterialTheme.colorScheme.primary
                        activeHighlight && isSilent -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (activeHighlight) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.sp
                ),
                color = if (activeHighlight) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
