package com.example.ui.qibla

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.IslamCard
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    viewModel: QiblaViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var showCalibrationDialog by remember { mutableStateOf(false) }
    var wasAligned by remember { mutableStateOf(false) }

    DisposableEffect(viewModel) {
        viewModel.startListening()
        onDispose { viewModel.stopListening() }
    }

    LaunchedEffect(state.isAligned, state.hapticEnabled) {
        if (state.isAligned && !wasAligned && state.hapticEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = state.isAligned
    }

    val dialAccent by animateColorAsState(
        targetValue = if (state.isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
        label = "qibla_dial_accent"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IslamCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.qibla_bearing_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${state.bearingDegrees.roundToInt()}° · ${state.cityName}",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.qibla_distance_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.qibla_distance_km, state.distanceKm),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            if (!state.hasMagnetometer) {
                IslamCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_explore),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = stringResource(R.string.qibla_no_sensor_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = stringResource(R.string.qibla_no_sensor_desc, state.bearingDegrees.roundToInt()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val directionHint = when {
                    state.isAligned -> stringResource(R.string.qibla_aligned)
                    state.deltaDegrees > 0 -> stringResource(R.string.qibla_turn_right, abs(state.deltaDegrees).roundToInt())
                    else -> stringResource(R.string.qibla_turn_left, abs(state.deltaDegrees).roundToInt())
                }
                Text(
                    text = directionHint,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (state.isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("qibla_direction_status")
                )
            }

            // Compass dial Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                val ringColor = MaterialTheme.colorScheme.outline
                val surfaceColor = MaterialTheme.colorScheme.surface
                val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                val kaabaMarkerAngle = if (state.hasMagnetometer) {
                    (state.bearingDegrees - state.headingDegrees).toFloat()
                } else {
                    state.bearingDegrees.toFloat()
                }
                val northRotation = if (state.hasMagnetometer) (-state.headingDegrees).toFloat() else 0f

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f - 12.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)

                    drawCircle(
                        color = surfaceColor,
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = if (state.isAligned) dialAccent else ringColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (state.isAligned) 4.dp.toPx() else 2.dp.toPx())
                    )

                    // Degree ticks rotated with North
                    rotate(degrees = northRotation, pivot = center) {
                        for (deg in 0 until 360 step 15) {
                            val rad = Math.toRadians(deg.toDouble())
                            val innerR = if (deg % 90 == 0) radius - 18.dp.toPx() else radius - 10.dp.toPx()
                            val outerR = radius - 2.dp.toPx()
                            drawLine(
                                color = if (deg == 0) Color(0xFFC62828) else onSurfaceColor.copy(alpha = 0.45f),
                                start = Offset(
                                    center.x + (innerR * sin(rad)).toFloat(),
                                    center.y - (innerR * cos(rad)).toFloat()
                                ),
                                end = Offset(
                                    center.x + (outerR * sin(rad)).toFloat(),
                                    center.y - (outerR * cos(rad)).toFloat()
                                ),
                                strokeWidth = if (deg % 90 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Qibla pointer needle
                    rotate(degrees = kaabaMarkerAngle, pivot = center) {
                        val tip = Offset(center.x, center.y - radius + 24.dp.toPx())
                        val needle = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(center.x - 14.dp.toPx(), center.y)
                            lineTo(center.x + 14.dp.toPx(), center.y)
                            close()
                        }
                        drawPath(path = needle, color = dialAccent)
                        drawCircle(color = dialAccent, radius = 10.dp.toPx(), center = center)
                    }
                }
            }

            if (state.hasMagnetometer) {
                IslamCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                if (state.accuracy == CompassAccuracy.LOW) R.string.qibla_accuracy_low
                                else R.string.qibla_accuracy_good
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.accuracy == CompassAccuracy.LOW) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showCalibrationDialog = true },
                            modifier = Modifier.testTag("qibla_calibrate_button")
                        ) {
                            Text(stringResource(R.string.qibla_calibration_title))
                        }
                    }
                }
            }

            IslamCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.qibla_haptic_toggle),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.hapticEnabled,
                        onCheckedChange = viewModel::setHapticEnabled,
                        modifier = Modifier.testTag("qibla_haptic_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showCalibrationDialog) {
        AlertDialog(
            onDismissRequest = { showCalibrationDialog = false },
            title = { Text(stringResource(R.string.qibla_calibration_title)) },
            text = { Text(stringResource(R.string.qibla_calibration_desc)) },
            confirmButton = {
                TextButton(onClick = { showCalibrationDialog = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        )
    }
}
