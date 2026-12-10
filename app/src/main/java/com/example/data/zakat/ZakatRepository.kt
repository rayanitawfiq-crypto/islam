package com.example.data.zakat

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ZakatRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    constructor(db: FirebaseFirestore) : this(db = db, auth = runCatching { Firebase.auth }.getOrNull())

    constructor(context: Context) : this(
        db = ZakatFirebaseRuntime.firestoreOrNull(context),
        auth = ZakatFirebaseRuntime.authOrNull(context)
    )

    private fun requireDb(): FirebaseFirestore {
        return db ?: throw IllegalStateException(
            "Firebase is not configured in this build. Please include app/google-services.json and rebuild."
        )
    }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Zakat data.")
    }

    private fun requireAdminUid(): String {
        val user = auth?.currentUser
            ?: throw IllegalStateException("Admin must be signed in with Google.")
        check(user.isZakatAdmin()) { "Only the verified admin account may perform this action." }
        return user.uid
    }

    fun observeFundSummary(): Flow<ZakatFundSummary> = flow {
        val database = requireDb()
        val docRef = database.collection(COLLECTION_ZAKAT_FUND).document(DOC_SUMMARY)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        ZakatFundSummary()
                    } else {
                        snapshot.toObject(
                            ZakatFundSummary::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: ZakatFundSummary()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeUserSubmissions(userId: String): Flow<List<ZakatSubmission>> = flow {
        val database = requireDb()
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = COLLECTION_ZAKAT_SUBMISSIONS
        emitAll(
            database.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ZakatSubmission::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllSubmissionsForAdmin(): Flow<List<ZakatSubmission>> = flow {
        val database = requireDb()
        val adminUid = requireAdminUid()
        val path = COLLECTION_ZAKAT_SUBMISSIONS
        emitAll(
            database.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ZakatSubmission::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<ZakatSubmission> {
                            when (it.parsedStatus) {
                                ZakatSubmissionStatus.PENDING -> 0
                                ZakatSubmissionStatus.APPROVED -> 1
                                ZakatSubmissionStatus.REJECTED -> 2
                            }
                        }.thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == adminUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitReceipt(
        donorName: String,
        amountIqd: Long,
        note: String?,
        screenshotBase64: String
    ): Result<Unit> {
        var docPath = COLLECTION_ZAKAT_SUBMISSIONS
        return try {
            val database = requireDb()
            val uid = requireUserId()
            val cleanName = donorName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Donor name is required" }
            require(amountIqd in 1L..1_000_000_000L) { "Amount must be positive" }
            require(screenshotBase64.length in 100..600_000) { "Invalid receipt screenshot" }
            val cleanNote = note?.trim()?.take(300)?.takeIf { it.isNotEmpty() }

            val docRef = database.collection(COLLECTION_ZAKAT_SUBMISSIONS).document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "donorName" to cleanName,
                "amountIqd" to amountIqd,
                "screenshotBase64" to screenshotBase64,
                "status" to ZakatSubmissionStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote != null) {
                payload["note"] = cleanNote
            }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePendingSubmission(submissionId: String): Result<Unit> {
        val docPath = "$COLLECTION_ZAKAT_SUBMISSIONS/$submissionId"
        return try {
            val database = requireDb()
            requireUserId()
            require(submissionId.isNotBlank()) { "Submission ID required" }
            database.collection(COLLECTION_ZAKAT_SUBMISSIONS).document(submissionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approveSubmission(submission: ZakatSubmission): Result<Unit> {
        val docPath = "$COLLECTION_ZAKAT_SUBMISSIONS/${submission.id}"
        return try {
            val database = requireDb()
            val adminUid = requireAdminUid()
            require(submission.id.isNotBlank()) { "Submission ID required" }
            val subRef = database.collection(COLLECTION_ZAKAT_SUBMISSIONS).document(submission.id)
            val summaryRef = database.collection(COLLECTION_ZAKAT_FUND).document(DOC_SUMMARY)

            database.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                val currentStatus = subSnap.getString("status") ?: ZakatSubmissionStatus.PENDING.name
                check(currentStatus == ZakatSubmissionStatus.PENDING.name) {
                    "Submission has already been reviewed."
                }
                val amountToAdd = (subSnap.getLong("amountIqd") ?: submission.amountIqd).coerceAtLeast(0L)
                val summarySnap = tx.get(summaryRef)

                if (!summarySnap.exists()) {
                    tx.set(
                        summaryRef,
                        mapOf(
                            "totalAmountIqd" to amountToAdd,
                            "approvedCount" to 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                            "updatedByUid" to adminUid
                        )
                    )
                } else {
                    val prevTotal = summarySnap.getLong("totalAmountIqd") ?: 0L
                    val prevCount = summarySnap.getLong("approvedCount") ?: 0L
                    tx.update(
                        summaryRef,
                        mapOf(
                            "totalAmountIqd" to (prevTotal + amountToAdd).coerceAtMost(100_000_000_000L),
                            "approvedCount" to (prevCount + 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                            "updatedByUid" to adminUid
                        )
                    )
                }

                tx.update(
                    subRef,
                    mapOf(
                        "status" to ZakatSubmissionStatus.APPROVED.name,
                        "reviewedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectSubmission(submissionId: String): Result<Unit> {
        val docPath = "$COLLECTION_ZAKAT_SUBMISSIONS/$submissionId"
        return try {
            val database = requireDb()
            val adminUid = requireAdminUid()
            require(submissionId.isNotBlank()) { "Submission ID required" }
            database.collection(COLLECTION_ZAKAT_SUBMISSIONS).document(submissionId)
                .update(
                    mapOf(
                        "status" to ZakatSubmissionStatus.REJECTED.name,
                        "reviewedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSubmissionAsAdmin(submissionId: String): Result<Unit> {
        val docPath = "$COLLECTION_ZAKAT_SUBMISSIONS/$submissionId"
        return try {
            val database = requireDb()
            requireAdminUid()
            require(submissionId.isNotBlank()) { "Submission ID required" }
            database.collection(COLLECTION_ZAKAT_SUBMISSIONS).document(submissionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adjustFundSummary(
        addAmountIqd: Long? = null,
        exactTotalIqd: Long? = null,
        ramadanNote: String? = null
    ): Result<Unit> {
        val docPath = "$COLLECTION_ZAKAT_FUND/$DOC_SUMMARY"
        return try {
            val database = requireDb()
            val adminUid = requireAdminUid()
            val summaryRef = database.collection(COLLECTION_ZAKAT_FUND).document(DOC_SUMMARY)
            val cleanNote = ramadanNote?.trim()?.take(500)

            database.runTransaction { tx ->
                val snap = tx.get(summaryRef)
                val oldTotal = snap.getLong("totalAmountIqd") ?: 0L
                val oldCount = snap.getLong("approvedCount") ?: 0L

                val nextTotal = when {
                    exactTotalIqd != null -> exactTotalIqd.coerceIn(0L, 100_000_000_000L)
                    addAmountIqd != null -> (oldTotal + addAmountIqd).coerceIn(0L, 100_000_000_000L)
                    else -> oldTotal
                }
                val nextCount = if (addAmountIqd != null && addAmountIqd > 0L) oldCount + 1L else oldCount

                if (!snap.exists()) {
                    val createPayload = mutableMapOf<String, Any>(
                        "totalAmountIqd" to nextTotal,
                        "approvedCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "updatedByUid" to adminUid
                    )
                    if (!cleanNote.isNullOrBlank()) {
                        createPayload["ramadanNote"] = cleanNote
                    }
                    tx.set(summaryRef, createPayload)
                } else {
                    val updatePayload = mutableMapOf<String, Any>(
                        "totalAmountIqd" to nextTotal,
                        "approvedCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "updatedByUid" to adminUid
                    )
                    if (cleanNote != null) {
                        updatePayload["ramadanNote"] = cleanNote
                    }
                    tx.update(summaryRef, updatePayload)
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_ZAKAT_FUND = "zakat_fund"
        const val DOC_SUMMARY = "summary"
        const val COLLECTION_ZAKAT_SUBMISSIONS = "zakat_submissions"
    }
}
