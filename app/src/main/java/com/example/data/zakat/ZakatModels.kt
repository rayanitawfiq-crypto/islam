package com.example.data.zakat

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ZakatSubmissionStatus {
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun fromRaw(raw: String?): ZakatSubmissionStatus {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ZakatFundSummary(
    val totalAmountIqd: Long = 0L,
    val approvedCount: Long = 0L,
    val ramadanNote: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val updatedByUid: String = ""
)

@Keep
@IgnoreExtraProperties
data class ZakatSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val donorName: String = "",
    val amountIqd: Long = 0L,
    val note: String = "",
    val screenshotBase64: String = "",
    val status: String = ZakatSubmissionStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val reviewedByUid: String = ""
) {
    val parsedStatus: ZakatSubmissionStatus
        get() = ZakatSubmissionStatus.fromRaw(status)
}
