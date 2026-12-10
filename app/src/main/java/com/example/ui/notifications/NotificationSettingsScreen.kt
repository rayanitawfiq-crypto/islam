package com.example.ui.notifications

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.IslamCard
import com.example.core.designsystem.IslamSectionHeader
import com.example.domain.notifications.AdhanSoundId
import com.example.domain.notifications.PrayerAlertMode
import com.example.domain.prayer.PrayerId
import com.example.notifications.AdhanAudioResolver
import com.example.ui.prayer.PrayerViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsScreen(
    viewModel: PrayerViewModel,
    onOpenSoundPicker: (PrayerId?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playbackStatus.collectAsStateWithLifecycle()
    val notifPrefs = state.preferences.notifications

    var hasNotifPerm by remember { mutableStateOf(viewModel.hasNotificationPermission()) }
    var exactAlarmsOk by remember { mutableStateOf(viewModel.canScheduleExactAlarms()) }
    var batteryOk by remember { mutableStateOf(viewModel.isIgnoringBatteryOptimizations()) }
    val missingSounds = remember { AdhanAudioResolver.missingSoundIds(context) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPerm = viewModel.hasNotificationPermission()
                exactAlarmsOk = viewModel.canScheduleExactAlarms()
                batteryOk = viewModel.isIgnoringBatteryOptimizations()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted || viewModel.hasNotificationPermission()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.notif_settings_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("notif_back_button")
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
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (missingSounds.isNotEmpty()) {
                    IslamCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.missing_adhan_files_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = stringResource(
                                    R.string.missing_adhan_files_desc,
                                    missingSounds.joinToString(", ") { "${it.rawResName}.mp3" }
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                IslamSectionHeader(stringResource(R.string.notif_permissions_section))
                IslamCard {
                    PermissionRow(
                        title = stringResource(R.string.perm_notifications_title),
                        granted = hasNotifPerm,
                        actionLabel = stringResource(R.string.btn_allow),
                        testTag = "perm_notif_button",
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    PermissionRow(
                        title = stringResource(R.string.perm_exact_alarms_title),
                        granted = exactAlarmsOk,
                        actionLabel = stringResource(R.string.btn_open_settings),
                        testTag = "perm_exact_alarm_button",
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    PermissionRow(
                        title = stringResource(R.string.perm_battery_title),
                        granted = batteryOk,
                        actionLabel = stringResource(R.string.btn_open_settings),
                        testTag = "perm_battery_button",
                        onAction = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                )
                            }
                        }
                    )
                    Text(
                        text = stringResource(R.string.doze_oem_note),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                IslamSectionHeader(stringResource(R.string.notif_general_section))
                IslamCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.master_mute_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.master_mute_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = notifPrefs.masterMute,
                            onCheckedChange = viewModel::setMasterMute,
                            modifier = Modifier.testTag("master_mute_switch")
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pre_reminder_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0, 5, 10, 15, 20, 30).forEach { mins ->
                                FilterChip(
                                    selected = notifPrefs.prePrayerReminderMinutes == mins,
                                    onClick = { viewModel.setPrePrayerReminderMinutes(mins) },
                                    label = {
                                        Text(
                                            if (mins == 0) stringResource(R.string.alert_mode_off)
                                            else stringResource(R.string.minutes_unit, mins)
                                        )
                                    },
                                    modifier = Modifier.testTag("pre_reminder_$mins")
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::triggerTestNow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notif_now_button")
                        ) {
                            Text(stringResource(R.string.btn_test_now))
                        }
                        OutlinedButton(
                            onClick = viewModel::triggerTestIn5Seconds,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_notif_5s_button")
                        ) {
                            Text(stringResource(R.string.btn_test_5s))
                        }
                        if (playback.isPlaying) {
                            Button(
                                onClick = viewModel::stopAdhanPlayback,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.testTag("notif_stop_adhan_button")
                            ) {
                                Text(stringResource(R.string.btn_stop_adhan))
                            }
                        }
                    }
                }

                IslamSectionHeader(stringResource(R.string.notif_per_prayer_section))
                PrayerId.entries.forEach { id ->
                    val config = notifPrefs.configFor(id)
                    IslamCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(id.labelRes),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                val isThisPlaying = playback.isPlaying &&
                                    playback.prayerId == id &&
                                    playback.soundId == config.soundId
                                TextButton(
                                    onClick = { viewModel.previewSound(id, config.soundId) },
                                    modifier = Modifier.testTag("preview_adhan_${id.name.lowercase()}")
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (isThisPlaying) R.drawable.ms_stop else R.drawable.ms_play_arrow
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        stringResource(
                                            if (isThisPlaying) R.string.btn_stop_adhan else R.string.btn_preview_sound
                                        )
                                    )
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PrayerAlertMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = config.mode == mode,
                                        onClick = { viewModel.setPrayerAlertMode(id, mode) },
                                        label = { Text(stringResource(mode.labelRes)) },
                                        modifier = Modifier.testTag("mode_${id.name.lowercase()}_${mode.name.lowercase()}")
                                    )
                                }
                            }

                            if (config.mode == PrayerAlertMode.ADHAN || config.mode == PrayerAlertMode.DEFAULT) {
                                OutlinedButton(
                                    onClick = { onOpenSoundPicker(id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pick_sound_${id.name.lowercase()}")
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ms_volume_up),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${stringResource(config.soundId.titleRes)} · ${stringResource(config.soundId.subtitleRes)}"
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(if (granted) R.string.perm_status_ok else R.string.perm_status_needed),
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
        if (!granted) {
            OutlinedButton(
                onClick = onAction,
                modifier = Modifier.testTag(testTag)
            ) {
                Text(actionLabel)
            }
        } else {
            Icon(
                painter = painterResource(R.drawable.ms_check),
                contentDescription = stringResource(R.string.perm_status_ok),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
