package com.example.ui.dhikr

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.designsystem.AmiriArabicFamily
import com.example.core.designsystem.IslamCard
import com.example.data.dhikr.AdhkarCategory
import com.example.data.dhikr.AdhkarItem
import com.example.data.dhikr.DhikrAudioUiState
import com.example.data.dhikr.QuranDuaItem
import com.example.data.dhikr.SaudiAdhkarReciter

@Composable
internal fun DhikrTopControlsBar(
    title: String,
    subtitle: String,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onReset: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clickable(onClick = onDecreaseFont)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("dhikr_font_dec")
                    ) {
                        Text(
                            text = "A-",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(14.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    Box(
                        modifier = Modifier
                            .clickable(onClick = onIncreaseFont)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("dhikr_font_inc")
                    ) {
                        Text(
                            text = "A+",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Surface(
                onClick = onReset,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.testTag("dhikr_reset_all")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_refresh),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.tasbih_reset),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
internal fun MorningEveningSelectorCards(
    selectedCategory: AdhkarCategory,
    morningCount: Int,
    eveningCount: Int,
    onSelect: (AdhkarCategory) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TimePeriodCard(
            title = stringResource(R.string.dhikr_cat_morning),
            subtitle = stringResource(R.string.dhikr_selected_count, morningCount),
            selected = selectedCategory == AdhkarCategory.MORNING,
            isMorning = true,
            onClick = { onSelect(AdhkarCategory.MORNING) },
            modifier = Modifier
                .weight(1f)
                .testTag("dhikr_cat_morning")
        )
        TimePeriodCard(
            title = stringResource(R.string.dhikr_cat_evening),
            subtitle = stringResource(R.string.dhikr_selected_count, eveningCount),
            selected = selectedCategory == AdhkarCategory.EVENING,
            isMorning = false,
            onClick = { onSelect(AdhkarCategory.EVENING) },
            modifier = Modifier
                .weight(1f)
                .testTag("dhikr_cat_evening")
        )
    }
}

@Composable
private fun TimePeriodCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    isMorning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isMorning) Icons.Rounded.WbSunny else Icons.Rounded.NightlightRound,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun SaudiAudioPlayerCard(
    category: AdhkarCategory,
    audioState: DhikrAudioUiState,
    onToggleSession: () -> Unit,
    onSeek: (Int) -> Unit,
    onSelectReciter: (SaudiAdhkarReciter) -> Unit
) {
    val activeSessionKey = "session_${category.jsonKey}"
    val isThisSession = audioState.sessionKey == activeSessionKey
    val isActivePlaying = isThisSession && audioState.isPlaying
    val isActiveLoading = isThisSession && audioState.isLoading

    val titleRes = when (category) {
        AdhkarCategory.MORNING -> R.string.dhikr_audio_morning_title
        AdhkarCategory.EVENING -> R.string.dhikr_audio_evening_title
        AdhkarCategory.AFTER_PRAYER -> R.string.dhikr_audio_after_prayer_title
        AdhkarCategory.SLEEP -> R.string.dhikr_audio_sleep_title
    }

    val durMs = if (isThisSession) audioState.durationMs.coerceAtLeast(0L) else 0L
    val posMs = if (isThisSession) audioState.positionMs.coerceIn(0L, durMs.coerceAtLeast(1L)) else 0L
    val fraction = if (durMs > 0L) (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f) else 0f

    IslamCard(
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.50f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActivePlaying) Icons.Rounded.GraphicEq else Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActivePlaying) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.dhikr_audio_playing_badge),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.dhikr_audio_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = onToggleSession,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dhikr_session_play_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isActiveLoading -> CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                            isActivePlaying -> Icon(
                                painter = painterResource(R.drawable.ms_pause),
                                contentDescription = stringResource(R.string.btn_stop_adhan),
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                            else -> Icon(
                                painter = painterResource(R.drawable.ms_play_arrow),
                                contentDescription = stringResource(R.string.learn_listen),
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Saudi Sheikh selector pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SaudiAdhkarReciter.entries.forEach { sheikh ->
                    val chosen = audioState.reciter == sheikh
                    Surface(
                        onClick = { onSelectReciter(sheikh) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            0.7.dp,
                            if (chosen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("saudi_sheikh_${sheikh.id}")
                    ) {
                        Text(
                            text = sheikh.arabicName,
                            fontFamily = AmiriArabicFamily,
                            fontSize = 12.sp,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                            color = if (chosen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatAudioTime(posMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Surface(
                        onClick = { onSeek(-15) },
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier.testTag("dhikr_seek_back_15")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = "-15s",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(22.dp)
                        )
                    }
                    Surface(
                        onClick = { onSeek(15) },
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier.testTag("dhikr_seek_fwd_15")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "+15s",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(22.dp)
                        )
                    }
                }
                Text(
                    text = if (durMs > 0L) formatAudioTime(durMs) else if (isThisSession && audioState.totalTracks > 0) "${audioState.trackIndex + 1}/${audioState.totalTracks}" else "--:--",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (audioState.errorOccurred) {
                Text(
                    text = stringResource(R.string.dhikr_audio_offline_note),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
internal fun DhikrProgressSummaryCard(
    completed: Int,
    total: Int,
    title: String,
    subtitle: String
) {
    val ratio = if (total > 0) (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val animRatio by animateFloatAsState(targetValue = ratio, label = "dhikr_progress_ring")
    val pct = (ratio * 100f).toInt()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val fillColor = MaterialTheme.colorScheme.secondary

    IslamCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = fillColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animRatio,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = stringResource(R.string.dhikr_progress_fraction, completed, total),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
internal fun AdhkarEntryCard(
    index: Int,
    item: AdhkarItem,
    currentCount: Int,
    languageTag: String,
    fontSizeSp: Float,
    isPlayingItem: Boolean,
    isLoadingItem: Boolean,
    onTapCount: () -> Unit,
    onToggleAudio: () -> Unit,
    onCopy: () -> Unit
) {
    val completed = currentCount >= item.repeatTarget
    val goldColor = MaterialTheme.colorScheme.secondary

    IslamCard(
        borderColor = if (completed) goldColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card top row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(if (item.isQuranic) RoundedCornerShape(8.dp) else CircleShape)
                        .background(goldColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.isQuranic) {
                        Icon(
                            painter = painterResource(R.drawable.ms_menu_book),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = index.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }

                Text(
                    text = item.displayTitle(languageTag).ifBlank { item.authenticSource },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = goldColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (item.ayahTag.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = item.ayahTag,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = stringResource(R.string.dhikr_repeat_badge, item.repeatTarget),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = goldColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    onClick = onToggleAudio,
                    shape = CircleShape,
                    color = if (isPlayingItem) goldColor else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("dhikr_play_${item.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isLoadingItem -> CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 1.8.dp,
                                color = goldColor
                            )
                            isPlayingItem -> Icon(
                                painter = painterResource(R.drawable.ms_pause),
                                contentDescription = stringResource(R.string.btn_stop_adhan),
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            else -> Icon(
                                painter = painterResource(R.drawable.ms_play_arrow),
                                contentDescription = stringResource(R.string.learn_listen),
                                tint = goldColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onCopy,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("dhikr_copy_${item.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.dhikr_copy),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (item.isQuranic) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(0.75.dp, goldColor.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (item.preface.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                border = BorderStroke(0.6.dp, goldColor.copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✦  ${item.preface}  ✦",
                                    fontFamily = AmiriArabicFamily,
                                    fontSize = (fontSizeSp - 1f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = goldColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                                )
                            }
                        }

                        HighlightedQuranText(
                            arabic = item.arabicText,
                            fontSizeSp = fontSizeSp,
                            goldColor = goldColor,
                            textColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                HighlightedQuranText(
                    arabic = item.arabicText,
                    fontSizeSp = fontSizeSp,
                    goldColor = goldColor,
                    textColor = MaterialTheme.colorScheme.onSurface
                )
            }

            val meaning = item.displayMeaning(languageTag)
            if (meaning.isNotBlank()) {
                Text(
                    text = meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = item.authenticSource,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            // Bottom tap counter bar matching IMG_0061 / IMG_0062
            CounterActionStrip(
                label = stringResource(R.string.dhikr_tap_to_count_fmt, currentCount, item.repeatTarget),
                completed = completed,
                onClick = onTapCount,
                testTag = "dhikr_count_${item.id}"
            )
        }
    }
}

@Composable
internal fun QuranDuaEntryCard(
    index: Int,
    dua: QuranDuaItem,
    currentCount: Int,
    isFavorite: Boolean,
    languageTag: String,
    fontSizeSp: Float,
    isPlaying: Boolean,
    isLoading: Boolean,
    onTapCount: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleAudio: () -> Unit,
    onCopy: () -> Unit
) {
    val goldColor = MaterialTheme.colorScheme.secondary

    IslamCard(
        borderColor = if (currentCount > 0) goldColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(goldColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = index.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = dua.surahArabic,
                        fontFamily = AmiriArabicFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = goldColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    onClick = onToggleAudio,
                    shape = CircleShape,
                    color = if (isPlaying) goldColor else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("dua_play_${dua.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isLoading -> CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 1.8.dp,
                                color = goldColor
                            )
                            isPlaying -> Icon(
                                painter = painterResource(R.drawable.ms_pause),
                                contentDescription = stringResource(R.string.btn_stop_adhan),
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            else -> Icon(
                                painter = painterResource(R.drawable.ms_play_arrow),
                                contentDescription = stringResource(R.string.learn_listen),
                                tint = goldColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("dua_fav_${dua.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.dua_filter_favorites),
                            tint = if (isFavorite) goldColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Surface(
                    onClick = onCopy,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("dua_copy_${dua.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.dhikr_copy),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            HighlightedQuranText(
                arabic = dua.arabicText,
                fontSizeSp = fontSizeSp,
                goldColor = goldColor,
                textColor = MaterialTheme.colorScheme.onSurface
            )

            val meaning = dua.displayMeaning(languageTag)
            if (meaning.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.dua_meaning_label),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = goldColor
                    )
                    Text(
                        text = meaning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val label = if (currentCount > 0) {
                stringResource(R.string.dhikr_tap_to_count_fmt, currentCount, currentCount)
            } else {
                stringResource(R.string.dua_tap_to_count)
            }
            CounterActionStrip(
                label = label,
                completed = currentCount > 0,
                onClick = onTapCount,
                testTag = "dua_count_${dua.id}"
            )
        }
    }
}

@Composable
private fun CounterActionStrip(
    label: String,
    completed: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val gold = MaterialTheme.colorScheme.secondary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (completed) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = BorderStroke(
            0.75.dp,
            if (completed) gold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (completed) MaterialTheme.colorScheme.primary else gold),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (completed) gold else MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (completed) {
                    Icon(
                        painter = painterResource(R.drawable.ms_check),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightedQuranText(
    arabic: String,
    fontSizeSp: Float,
    goldColor: Color,
    textColor: Color
) {
    val styled = buildAnnotatedString {
        var i = 0
        while (i < arabic.length) {
            val start = arabic.indexOf('﴿', i)
            if (start == -1) {
                append(arabic.substring(i))
                break
            }
            if (start > i) append(arabic.substring(i, start))
            val end = arabic.indexOf('﴾', start)
            if (end == -1) {
                append(arabic.substring(start))
                break
            }
            withStyle(SpanStyle(color = goldColor, fontWeight = FontWeight.Bold)) {
                append(arabic.substring(start, end + 1))
            }
            i = end + 1
        }
    }
    Text(
        text = styled,
        fontFamily = AmiriArabicFamily,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.65f).sp,
        color = textColor,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth()
    )
}

private fun formatAudioTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
