package com.example.ui.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.AmiriArabicFamily
import com.example.core.designsystem.IslamCard
import com.example.domain.learn.LearnCatalog

@Composable
fun LearnScreen(
    viewModel: LearnViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IslamCard {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.learn_progress_summary,
                                state.completedCount,
                                LearnCatalog.totalLessonsCount
                            ),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.learn_quiz_best, state.bestQuizPercent),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = {
                            (state.completedCount.toFloat() / LearnCatalog.totalLessonsCount.toFloat())
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(stringResource(R.string.learn_letters)) },
                    modifier = Modifier.testTag("learn_tab_letters")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(stringResource(R.string.learn_harakat)) },
                    modifier = Modifier.testTag("learn_tab_harakat")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text(stringResource(R.string.learn_tajweed)) },
                    modifier = Modifier.testTag("learn_tab_tajweed")
                )
                Tab(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    text = { Text(stringResource(R.string.learn_quiz)) },
                    modifier = Modifier.testTag("learn_tab_quiz")
                )
            }

            when (activeTab) {
                0 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(LearnCatalog.letters, key = { it.id }) { letter ->
                            val completed = letter.id in state.completedIds
                            IslamCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = letter.isolated,
                                            fontFamily = AmiriArabicFamily,
                                            style = MaterialTheme.typography.displayMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${letter.number}. ${letter.name}",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = letter.makhrajNote,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                viewModel.playSound(letter.rawAudioName, letter.isolated)
                                            },
                                            modifier = Modifier.testTag("listen_${letter.id}")
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ms_volume_up),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.learn_listen))
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        FormCell(stringResource(R.string.learn_isolated), letter.isolated, Modifier.weight(1f))
                                        FormCell(stringResource(R.string.learn_initial), letter.initial, Modifier.weight(1f))
                                        FormCell(stringResource(R.string.learn_medial), letter.medial, Modifier.weight(1f))
                                        FormCell(stringResource(R.string.learn_final), letter.finalForm, Modifier.weight(1f))
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.toggleLessonCompleted(letter.id, completed) },
                                            modifier = Modifier.testTag("complete_${letter.id}")
                                        ) {
                                            if (completed) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ms_check),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            Text(
                                                stringResource(
                                                    if (completed) R.string.learn_completed else R.string.learn_mark_complete
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(LearnCatalog.harakatMadd, key = { it.id }) { item ->
                            val completed = item.id in state.completedIds
                            IslamCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.exampleArabic,
                                        fontFamily = AmiriArabicFamily,
                                        style = MaterialTheme.typography.displayMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(72.dp),
                                        textAlign = TextAlign.Center
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.title} (${item.symbol})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = item.soundDescription,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                onClick = { viewModel.playSound(item.id, item.exampleArabic) }
                                            ) {
                                                Text(stringResource(R.string.learn_listen))
                                            }
                                            TextButton(
                                                onClick = { viewModel.toggleLessonCompleted(item.id, completed) }
                                            ) {
                                                Text(
                                                    stringResource(
                                                        if (completed) R.string.learn_completed else R.string.learn_mark_complete
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(LearnCatalog.tajweedRules, key = { it.id }) { rule ->
                            val completed = rule.id in state.completedIds
                            IslamCard {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rule.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = rule.arabicTitle,
                                            fontFamily = AmiriArabicFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = rule.lettersSummary,
                                        fontFamily = AmiriArabicFamily,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = rule.ruleSummary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.toggleLessonCompleted(rule.id, completed) }
                                        ) {
                                            Text(
                                                stringResource(
                                                    if (completed) R.string.learn_completed else R.string.learn_mark_complete
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    val quiz = state.quiz
                    if (quiz.isFinished) {
                        IslamCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.learn_quiz_score,
                                        quiz.correctCount,
                                        quiz.questions.size
                                    ),
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = stringResource(R.string.learn_quiz_best, state.bestQuizPercent),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Button(
                                    onClick = viewModel::restartQuiz,
                                    modifier = Modifier.testTag("quiz_restart_button")
                                ) {
                                    Text(stringResource(R.string.learn_quiz_restart))
                                }
                            }
                        }
                    } else {
                        val currentQ = quiz.questions[quiz.currentIndex]
                        IslamCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "${quiz.currentIndex + 1} / ${quiz.questions.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = currentQ.prompt,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = currentQ.displayArabic,
                                    fontFamily = AmiriArabicFamily,
                                    style = MaterialTheme.typography.displayMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                currentQ.options.forEachIndexed { idx, opt ->
                                    val chosen = quiz.selectedOptionIndex
                                    val border = when {
                                        chosen == null -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                        idx == currentQ.correctIndex -> MaterialTheme.colorScheme.primary
                                        idx == chosen -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    }
                                    Surface(
                                        onClick = { viewModel.selectQuizOption(idx) },
                                        shape = MaterialTheme.shapes.small,
                                        border = BorderStroke(1.5.dp, border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quiz_option_$idx")
                                    ) {
                                        Text(
                                            text = opt,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (chosen == idx) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }

                                if (quiz.selectedOptionIndex != null) {
                                    Button(
                                        onClick = viewModel::nextQuizQuestion,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quiz_next_button")
                                    ) {
                                        Text(stringResource(R.string.learn_quiz_next))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormCell(label: String, glyph: String, modifier: Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = glyph,
            fontFamily = AmiriArabicFamily,
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
