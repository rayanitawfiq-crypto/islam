package com.example.ui.zakat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.zakat.ZakatFundSummary
import com.example.data.zakat.ZakatRepository
import com.example.data.zakat.ZakatSubmission
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ZakatUiState<out T> {
    data object Loading : ZakatUiState<Nothing>
    data class Success<T>(val data: T) : ZakatUiState<T>
    data class Error(val message: String) : ZakatUiState<Nothing>
}

data class ZakatActionState(
    val isBusy: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val uploadCompletedEvent: Boolean = false
)

class ZakatViewModel(
    private val repository: ZakatRepository,
    private val currentUserId: String?,
    val isAdmin: Boolean
) : ViewModel() {

    val fundSummaryState: StateFlow<ZakatUiState<ZakatFundSummary>> = repository.observeFundSummary()
        .map<ZakatFundSummary, ZakatUiState<ZakatFundSummary>> { ZakatUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(ZakatUiState.Error(rootError.localizedMessage ?: "Unable to load Zakat summary"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ZakatUiState.Loading
        )

    val mySubmissionsState: StateFlow<ZakatUiState<List<ZakatSubmission>>> =
        if (!currentUserId.isNullOrBlank()) {
            repository.observeUserSubmissions(currentUserId)
                .map<List<ZakatSubmission>, ZakatUiState<List<ZakatSubmission>>> { ZakatUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    emit(ZakatUiState.Error(rootError.localizedMessage ?: "Unable to load your submissions"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = ZakatUiState.Loading
                )
        } else {
            MutableStateFlow<ZakatUiState<List<ZakatSubmission>>>(
                ZakatUiState.Success(emptyList())
            ).asStateFlow()
        }

    val adminSubmissionsState: StateFlow<ZakatUiState<List<ZakatSubmission>>> =
        if (isAdmin && !currentUserId.isNullOrBlank()) {
            repository.observeAllSubmissionsForAdmin()
                .map<List<ZakatSubmission>, ZakatUiState<List<ZakatSubmission>>> { ZakatUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    emit(ZakatUiState.Error(rootError.localizedMessage ?: "Unable to load admin queue"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = ZakatUiState.Loading
                )
        } else {
            MutableStateFlow<ZakatUiState<List<ZakatSubmission>>>(
                ZakatUiState.Success(emptyList())
            ).asStateFlow()
        }

    private val _actionState = MutableStateFlow(ZakatActionState())
    val actionState: StateFlow<ZakatActionState> = _actionState.asStateFlow()

    fun clearFeedback() {
        _actionState.value = ZakatActionState()
    }

    fun submitReceipt(
        donorName: String,
        amountIqd: Long,
        note: String?,
        screenshotBase64: String
    ) {
        viewModelScope.launch {
            _actionState.value = ZakatActionState(isBusy = true)
            val res = repository.submitReceipt(
                donorName = donorName,
                amountIqd = amountIqd,
                note = note,
                screenshotBase64 = screenshotBase64
            )
            _actionState.value = if (res.isSuccess) {
                ZakatActionState(uploadCompletedEvent = true)
            } else {
                ZakatActionState(
                    errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Upload failed"
                )
            }
        }
    }

    fun deleteOwnPending(submissionId: String) {
        viewModelScope.launch {
            _actionState.value = ZakatActionState(isBusy = true)
            val res = repository.deletePendingSubmission(submissionId)
            _actionState.value = if (res.isSuccess) {
                ZakatActionState()
            } else {
                ZakatActionState(
                    errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
                )
            }
        }
    }

    fun approveSubmission(submission: ZakatSubmission) {
        viewModelScope.launch {
            _actionState.value = ZakatActionState(isBusy = true)
            val res = repository.approveSubmission(submission)
            _actionState.value = if (res.isSuccess) {
                ZakatActionState(successMessage = "Approved")
            } else {
                ZakatActionState(
                    errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Approval failed"
                )
            }
        }
    }

    fun rejectSubmission(submissionId: String) {
        viewModelScope.launch {
            _actionState.value = ZakatActionState(isBusy = true)
            val res = repository.rejectSubmission(submissionId)
            _actionState.value = if (res.isSuccess) {
                ZakatActionState(successMessage = "Rejected")
            } else {
                ZakatActionState(
                    errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Reject failed"
                )
            }
        }
    }

    fun deleteAsAdmin(submissionId: String) {
        viewModelScope.launch {
            _actionState.value = ZakatActionState(isBusy = true)
            val res = repository.deleteSubmissionAsAdmin(submissionId)
            _actionState.value = if (res.isSuccess) {
                ZakatActionState()
            } else {
                ZakatActionState(
                    errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
                )
            }
        }
    }

    fun adjustFundTotal(
        addAmountIqd: Long?,
        exactTotalIqd: Long?,
        ramadanNote: String?
    ) {
        viewModelScope.launch {
            _actionState.value = ZakatActionState(isBusy = true)
            val res = repository.adjustFundSummary(
                addAmountIqd = addAmountIqd,
                exactTotalIqd = exactTotalIqd,
                ramadanNote = ramadanNote
            )
            _actionState.value = if (res.isSuccess) {
                ZakatActionState(successMessage = "Updated")
            } else {
                ZakatActionState(
                    errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Update failed"
                )
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
