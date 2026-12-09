package com.example.ui.zakat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.designsystem.IslamCard
import com.example.data.zakat.ZakatFundSummary
import com.example.data.zakat.ZakatRepository
import com.example.data.zakat.ZakatSubmission
import com.example.data.zakat.ZakatSubmissionStatus
import com.example.data.zakat.isZakatAdmin
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun ZakatAdminRoute(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        val user = currentUser
        if (user == null) {
            ZakatSignInGateScreen(
                onSignedIn = { currentUser = Firebase.auth.currentUser },
                onBack = onBack
            )
        } else if (!user.isZakatAdmin()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.zakat_admin_restricted),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(onClick = onBack) {
                    Text(stringResource(R.string.cd_back))
                }
            }
        } else {
            key(user.uid) {
                val vm: ZakatViewModel = viewModel(
                    key = "${user.uid}_true",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            ZakatViewModel(
                                repository = ZakatRepository(db),
                                currentUserId = user.uid,
                                isAdmin = true
                            )
                        }
                    }
                )
                ZakatAdminScreen(
                    viewModel = vm,
                    onBack = onBack
                )
            }
        }
    }
}

private enum class AdminAdjustMode { ADD_DELTA, SET_EXACT }
private enum class AdminQueueFilter { PENDING, ALL }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZakatAdminScreen(
    viewModel: ZakatViewModel,
    onBack: () -> Unit
) {
    val summaryState by viewModel.fundSummaryState.collectAsStateWithLifecycle()
    val queueState by viewModel.adminSubmissionsState.collectAsStateWithLifecycle()
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    var adjustMode by remember { mutableStateOf(AdminAdjustMode.ADD_DELTA) }
    var amountField by remember { mutableStateOf("") }
    var ramadanNoteField by remember { mutableStateOf("") }
    var noteInitialized by remember { mutableStateOf(false) }
    var queueFilter by remember { mutableStateOf(AdminQueueFilter.PENDING) }
    var zoomedSubmission by remember { mutableStateOf<ZakatSubmission?>(null) }

    val summary = (summaryState as? ZakatUiState.Success<ZakatFundSummary>)?.data ?: ZakatFundSummary()
    LaunchedEffect(summary.ramadanNote) {
        if (!noteInitialized && summary.ramadanNote.isNotBlank()) {
            ramadanNoteField = summary.ramadanNote
            noteInitialized = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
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
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.zakat_admin_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("zakat_admin_back_button")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_arrow_back),
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Live Total + Manual Adjust / Add Card
            IslamCard(borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.zakat_admin_adjust_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.zakat_total_collected_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(
                                    R.string.zakat_iqd_format,
                                    formatIqdNumber(summary.totalAmountIqd)
                                ),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = adjustMode == AdminAdjustMode.ADD_DELTA,
                            onClick = { adjustMode = AdminAdjustMode.ADD_DELTA },
                            label = { Text(stringResource(R.string.zakat_admin_add_amount)) },
                            modifier = Modifier.testTag("admin_mode_add")
                        )
                        FilterChip(
                            selected = adjustMode == AdminAdjustMode.SET_EXACT,
                            onClick = { adjustMode = AdminAdjustMode.SET_EXACT },
                            label = { Text(stringResource(R.string.zakat_admin_set_exact)) },
                            modifier = Modifier.testTag("admin_mode_exact")
                        )
                    }

                    OutlinedTextField(
                        value = amountField,
                        onValueChange = { raw -> amountField = raw.filter { it.isDigit() }.take(11) },
                        label = {
                            Text(
                                if (adjustMode == AdminAdjustMode.ADD_DELTA) {
                                    stringResource(R.string.zakat_admin_add_amount)
                                } else {
                                    stringResource(R.string.zakat_admin_set_exact)
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_amount_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(25_000L, 50_000L, 100_000L, 120_000L).forEach { preset ->
                            FilterChip(
                                selected = amountField == preset.toString(),
                                onClick = { amountField = preset.toString() },
                                label = {
                                    val prefix = if (adjustMode == AdminAdjustMode.ADD_DELTA) "+" else ""
                                    Text("$prefix${formatIqdNumber(preset)}")
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = ramadanNoteField,
                        onValueChange = { if (it.length <= 500) ramadanNoteField = it },
                        label = { Text(stringResource(R.string.zakat_admin_ramadan_note_label)) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!actionState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = actionState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            val parsed = amountField.toLongOrNull()
                            viewModel.adjustFundTotal(
                                addAmountIqd = if (adjustMode == AdminAdjustMode.ADD_DELTA) parsed else null,
                                exactTotalIqd = if (adjustMode == AdminAdjustMode.SET_EXACT) parsed else null,
                                ramadanNote = ramadanNoteField.trim().takeIf { it.isNotEmpty() }
                            )
                            amountField = ""
                        },
                        enabled = !actionState.isBusy &&
                            (amountField.isNotBlank() || ramadanNoteField.trim() != summary.ramadanNote),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_total_button")
                    ) {
                        if (actionState.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.Black
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.zakat_admin_save_changes),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Receipt Review Filter Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = queueFilter == AdminQueueFilter.PENDING,
                    onClick = { queueFilter = AdminQueueFilter.PENDING },
                    label = { Text(stringResource(R.string.zakat_admin_filter_pending)) }
                )
                FilterChip(
                    selected = queueFilter == AdminQueueFilter.ALL,
                    onClick = { queueFilter = AdminQueueFilter.ALL },
                    label = { Text(stringResource(R.string.zakat_admin_filter_all)) }
                )
            }

            // Receipt Moderation Queue
            when (val state = queueState) {
                ZakatUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    }
                }
                is ZakatUiState.Error -> {
                    IslamCard {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is ZakatUiState.Success -> {
                    val items = if (queueFilter == AdminQueueFilter.PENDING) {
                        state.data.filter { it.parsedStatus == ZakatSubmissionStatus.PENDING }
                    } else {
                        state.data
                    }
                    if (items.isEmpty()) {
                        IslamCard {
                            Text(
                                text = stringResource(R.string.zakat_admin_queue_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    } else {
                        items.forEach { submission ->
                            AdminSubmissionCard(
                                submission = submission,
                                isBusy = actionState.isBusy,
                                onZoom = { zoomedSubmission = submission },
                                onApprove = { viewModel.approveSubmission(submission) },
                                onReject = { viewModel.rejectSubmission(submission.id) },
                                onDelete = { viewModel.deleteAsAdmin(submission.id) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    zoomedSubmission?.let { item ->
        ReceiptZoomDialog(
            base64 = item.screenshotBase64,
            title = "${item.donorName} · ${stringResource(R.string.zakat_iqd_format, formatIqdNumber(item.amountIqd))}",
            onDismiss = { zoomedSubmission = null }
        )
    }
}

@Composable
private fun AdminSubmissionCard(
    submission: ZakatSubmission,
    isBusy: Boolean,
    onZoom: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit
) {
    IslamCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Base64ReceiptImage(
                    base64 = submission.screenshotBase64,
                    contentDescription = submission.donorName,
                    onClick = onZoom,
                    modifier = Modifier.size(78.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = submission.donorName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.zakat_iqd_format, formatIqdNumber(submission.amountIqd)),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (submission.note.isNotBlank()) {
                        Text(
                            text = submission.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = stringResource(R.string.zakat_tap_to_zoom),
                        style = MaterialTheme.typography.labelSmall,
                        color = FibTealColor
                    )
                }

                ZakatStatusPill(status = submission.parsedStatus)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (submission.parsedStatus == ZakatSubmissionStatus.PENDING) {
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF15803D),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("admin_approve_${submission.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.zakat_admin_approve_add),
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("admin_reject_${submission.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.zakat_admin_reject),
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                IconButton(
                    onClick = onDelete,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("admin_delete_${submission.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.zakat_admin_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
