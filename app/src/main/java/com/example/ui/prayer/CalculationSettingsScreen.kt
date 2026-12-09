package com.example.ui.prayer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.IslamCard
import com.example.core.designsystem.IslamSectionHeader
import com.example.domain.prayer.AsrMadhabOption
import com.example.domain.prayer.CalculationMethodOption
import com.example.domain.prayer.HighLatitudeOption
import com.example.domain.prayer.PrayerId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculationSettingsScreen(
    viewModel: PrayerViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.calc_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calc_settings_back_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_arrow_back),
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IslamSectionHeader(stringResource(R.string.calc_method_section))
                IslamCard {
                    CalculationMethodOption.entries.forEachIndexed { idx, method ->
                        Surface(
                            onClick = { viewModel.setCalculationMethod(method) },
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calc_method_${method.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = prefs.calculationMethod == method,
                                    onClick = { viewModel.setCalculationMethod(method) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(method.titleRes),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = method.detailAngles,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (idx < CalculationMethodOption.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        }
                    }
                }

                IslamSectionHeader(stringResource(R.string.calc_asr_section))
                IslamCard {
                    AsrMadhabOption.entries.forEachIndexed { idx, madhab ->
                        Surface(
                            onClick = { viewModel.setAsrMadhab(madhab) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("madhab_${madhab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = prefs.asrMadhab == madhab,
                                    onClick = { viewModel.setAsrMadhab(madhab) }
                                )
                                Text(
                                    text = stringResource(madhab.titleRes),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                        if (idx == 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    }
                }

                IslamSectionHeader(stringResource(R.string.calc_high_lat_section))
                IslamCard {
                    HighLatitudeOption.entries.forEachIndexed { idx, rule ->
                        Surface(
                            onClick = { viewModel.setHighLatitudeRule(rule) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("high_lat_${rule.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = prefs.highLatitudeRule == rule,
                                    onClick = { viewModel.setHighLatitudeRule(rule) }
                                )
                                Text(
                                    text = stringResource(rule.titleRes),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                        if (idx < HighLatitudeOption.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        }
                    }
                }

                IslamSectionHeader(stringResource(R.string.calc_adjustments_section))
                IslamCard {
                    PrayerId.entries.forEachIndexed { idx, id ->
                        val offset = prefs.adjustments.valueFor(id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(id.labelRes),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { viewModel.adjustPrayerMinutes(id, -1) },
                                modifier = Modifier.testTag("adj_minus_${id.name.lowercase()}")
                            ) {
                                Text("−")
                            }
                            Text(
                                text = stringResource(R.string.minutes_unit, offset),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            OutlinedButton(
                                onClick = { viewModel.adjustPrayerMinutes(id, 1) },
                                modifier = Modifier.testTag("adj_plus_${id.name.lowercase()}")
                            ) {
                                Text("+")
                            }
                        }
                        if (idx < PrayerId.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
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
                            text = stringResource(R.string.calc_hijri_offset),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { viewModel.setHijriOffsetDays(prefs.hijriOffsetDays - 1) },
                            modifier = Modifier.testTag("hijri_minus_button")
                        ) {
                            Text("−")
                        }
                        Text(
                            text = "${prefs.hijriOffsetDays}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        OutlinedButton(
                            onClick = { viewModel.setHijriOffsetDays(prefs.hijriOffsetDays + 1) },
                            modifier = Modifier.testTag("hijri_plus_button")
                        ) {
                            Text("+")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.calc_time_format),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = prefs.use24HourClock,
                            onCheckedChange = viewModel::setUse24HourClock,
                            modifier = Modifier.testTag("clock_24h_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
