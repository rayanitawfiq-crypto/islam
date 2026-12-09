package com.example.ui.prayer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.IslamCard
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyTimetableScreen(
    viewModel: PrayerViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val month by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val rows by viewModel.monthlyRows.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = Locale.forLanguageTag(state.preferences.languageTag)
    val monthTitle = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.monthly_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("timetable_back_button")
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
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { viewModel.shiftMonth(-1) },
                        modifier = Modifier.testTag("prev_month_button")
                    ) {
                        Text(stringResource(R.string.prev_month))
                    }
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(
                        onClick = { viewModel.shiftMonth(1) },
                        modifier = Modifier.testTag("next_month_button")
                    ) {
                        Text(stringResource(R.string.next_month))
                    }
                }

                IslamCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        HeaderCell(stringResource(R.string.col_day), Modifier.weight(1.1f))
                        HeaderCell(stringResource(R.string.prayer_fajr), Modifier.weight(1f))
                        HeaderCell(stringResource(R.string.prayer_sunrise), Modifier.weight(1f))
                        HeaderCell(stringResource(R.string.prayer_dhuhr), Modifier.weight(1f))
                        HeaderCell(stringResource(R.string.prayer_asr), Modifier.weight(1f))
                        HeaderCell(stringResource(R.string.prayer_maghrib), Modifier.weight(1f))
                        HeaderCell(stringResource(R.string.prayer_isha), Modifier.weight(1f))
                    }

                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(rows, key = { it.dayOfMonth }) { row ->
                            val rowBg = if (row.isToday) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(rowBg)
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${row.dayOfMonth}\n${row.hijriDayLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (row.isToday) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1.1f)
                                )
                                TimeCell(row.fajr, row.isToday, Modifier.weight(1f))
                                TimeCell(row.sunrise, row.isToday, Modifier.weight(1f))
                                TimeCell(row.dhuhr, row.isToday, Modifier.weight(1f))
                                TimeCell(row.asr, row.isToday, Modifier.weight(1f))
                                TimeCell(row.maghrib, row.isToday, Modifier.weight(1f))
                                TimeCell(row.isha, row.isToday, Modifier.weight(1f))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun TimeCell(text: String, bold: Boolean, modifier: Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}
