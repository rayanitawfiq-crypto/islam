package com.example.data.zakat

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val ZAKAT_ADMIN_EMAIL = "malik.iismat87@gmail.com"
val ZAKAT_ADMIN_EMAILS: Set<String> = setOf(
    "malik.iismat87@gmail.com",
    "rayanitawfiq@gmail.com"
)

fun FirebaseUser?.isZakatAdmin(): Boolean {
    val userEmail = this?.email ?: return false
    return isEmailVerified && ZAKAT_ADMIN_EMAILS.any { it.equals(userEmail, ignoreCase = true) }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

object ZakatFirebaseRuntime {
    private const val TAG = "ZakatFirebaseRuntime"

    fun ensureFirebaseApp(context: Context): FirebaseApp? {
        val appContext = context.applicationContext ?: context
        val existing = runCatching { FirebaseApp.getApps(appContext).firstOrNull() }.getOrNull()
        if (existing != null) return existing
        return runCatching { FirebaseApp.initializeApp(appContext) }
            .onFailure { Log.w(TAG, "FirebaseApp unavailable: ${it.message}") }
            .getOrNull()
    }

    fun authOrNull(context: Context): FirebaseAuth? {
        ensureFirebaseApp(context) ?: return null
        return runCatching { Firebase.auth }
            .onFailure { Log.w(TAG, "FirebaseAuth unavailable: ${it.message}") }
            .getOrNull()
    }

    fun firestoreOrNull(context: Context): FirebaseFirestore? {
        ensureFirebaseApp(context) ?: return null
        val appContext = context.applicationContext ?: context
        return runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.onFailure {
            Log.w(TAG, "FirebaseFirestore unavailable: ${it.message}")
        }.getOrNull()
    }

    fun credentialManagerOrNull(context: Context): CredentialManager? {
        return runCatching { CredentialManager.create(context) }
            .onFailure { Log.w(TAG, "CredentialManager unavailable: ${it.message}") }
            .getOrNull()
    }
}

sealed interface GoogleSignInOutcome {
    data object Success : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

object ZakatAuthHelper {
    private const val TAG = "ZakatAuth"

    suspend fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager?
    ): Boolean {
        val cm = credentialManager ?: return false
        val auth = ZakatFirebaseRuntime.authOrNull(context) ?: return false
        if (auth.currentUser != null) return true
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return false
        }
        if (clientId.isBlank() || clientId == "placeholder_web_client_id") return false
        val activity = context.findActivity() ?: return false
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        return try {
            val cred = cm.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun signInWithGoogleInteractive(
        context: Context,
        credentialManager: CredentialManager?
    ): GoogleSignInOutcome {
        val auth = ZakatFirebaseRuntime.authOrNull(context)
            ?: return GoogleSignInOutcome.Error(context.getString(R.string.zakat_firebase_unavailable))
        val cm = credentialManager
            ?: return GoogleSignInOutcome.Error(context.getString(R.string.zakat_firebase_unavailable))
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return GoogleSignInOutcome.Error(context.getString(R.string.zakat_firebase_unavailable))
        }
        if (clientId.isBlank() || clientId == "placeholder_web_client_id") {
            return GoogleSignInOutcome.Error(context.getString(R.string.zakat_firebase_unavailable))
        }
        val activity = context.findActivity()
            ?: return GoogleSignInOutcome.Error("Activity context unavailable for Google Sign-In.")

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val cred = cm.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                GoogleSignInOutcome.Success
            } else {
                GoogleSignInOutcome.Error("Unexpected credential type.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            GoogleSignInOutcome.Cancelled
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            GoogleSignInOutcome.Error(e.localizedMessage ?: "Google Sign-In failed")
        }
    }

    suspend fun signOutWithCleanup(
        credentialManager: CredentialManager?,
        auth: FirebaseAuth? = null
    ) {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { (auth ?: Firebase.auth).signOut() }
            }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
