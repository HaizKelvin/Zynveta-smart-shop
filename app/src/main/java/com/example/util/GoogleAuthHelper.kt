package com.example.util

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
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

data class GoogleUserProfile(
    val uid: String,
    val displayName: String,
    val email: String
)

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Silent startup Google Sign-In attempt using GetGoogleIdOption (one option per request).
 */
fun attemptAutoGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSuccess: (GoogleUserProfile) -> Unit,
    onNoSession: () -> Unit
) {
    val existing = Firebase.auth.currentUser
    if (existing != null && !existing.email.isNullOrBlank()) {
        onSuccess(
            GoogleUserProfile(
                uid = existing.uid,
                displayName = existing.displayName?.takeIf { it.isNotBlank() } ?: existing.email!!.substringBefore("@"),
                email = existing.email!!
            )
        )
        return
    }
    val activity = context.findActivity() ?: run {
        onNoSession()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onNoSession()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .await()
                val user = authResult.user
                if (user != null && !user.email.isNullOrBlank()) {
                    onSuccess(
                        GoogleUserProfile(
                            uid = user.uid,
                            displayName = user.displayName?.takeIf { it.isNotBlank() } ?: user.email!!.substringBefore("@"),
                            email = user.email!!
                        )
                    )
                } else {
                    onNoSession()
                }
            } else {
                onNoSession()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onNoSession()
        }
    }
}

/**
 * Interactive Google Sign-In / Sign-Up using GetSignInWithGoogleOption (one option per request).
 */
fun launchGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSuccess: (GoogleUserProfile) -> Unit,
    onError: (String) -> Unit,
    onCancelled: () -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onError("Google Sign-In configuration missing (default_web_client_id).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val tokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(tokenCredential.idToken, null))
                    .await()
                val user = authResult.user
                val email = user?.email?.takeIf { it.isNotBlank() } ?: tokenCredential.id
                val displayName = user?.displayName?.takeIf { it.isNotBlank() }
                    ?: tokenCredential.displayName?.takeIf { it.isNotBlank() }
                    ?: email.substringBefore("@")
                if (user != null) {
                    onSuccess(
                        GoogleUserProfile(
                            uid = user.uid,
                            displayName = displayName,
                            email = email
                        )
                    )
                } else {
                    onError("Google Sign-In returned an empty user profile.")
                }
            } else {
                onError("Unexpected credential type received from Google.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            onError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        }
    }
}

/**
 * Clears Credential Manager state and signs out from Firebase Auth inside NonCancellable.
 */
fun signOutFromGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}
