package com.example.audio

import android.annotation.SuppressLint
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
import com.example.isFirebaseInitialized
import com.example.safeFirebaseAuth
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"
private const val DEFAULT_WEB_CLIENT_ID_RES = "default_web_client_id"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Resolves `default_web_client_id` dynamically so compilation still succeeds when
 * `app/google-services.json` is omitted in CI (`MissingGoogleServicesStrategy.WARN`),
 * while returning the exact generated OAuth web client ID whenever it is present.
 */
@SuppressLint("DiscouragedApi")
private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        DEFAULT_WEB_CLIENT_ID_RES,
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return runCatching { context.getString(resId) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (!isFirebaseInitialized(context)) {
        Log.w(AUTH_TAG, "Skipping auto sign-in: FirebaseApp is not initialized.")
        onUnauthenticated()
        return
    }
    val auth = safeFirebaseAuth(context) ?: run {
        onUnauthenticated()
        return
    }
    if (runCatching { auth.currentUser != null }.getOrDefault(false)) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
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
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val activeAuth = safeFirebaseAuth(context) ?: run {
                    onUnauthenticated()
                    return@launch
                }
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                activeAuth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    if (!isFirebaseInitialized(context) || safeFirebaseAuth(context) == null) {
        onAuthError(context.getString(R.string.firebase_not_configured_signin))
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("கூகுள் உள்நுழைவைத் தொடங்க இயலவில்லை.")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError(context.getString(R.string.firebase_not_configured_signin))
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val activeAuth = safeFirebaseAuth(context) ?: run {
                    onAuthError(context.getString(R.string.firebase_not_configured_signin))
                    return@launch
                }
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                activeAuth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                onAuthSuccess()
            } else {
                onAuthError("எதிர்பாராத உள்நுழைவு சான்று வகை.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "கூகுள் உள்நுழைவு தோல்வியடைந்தது.")
        }
    }
}

fun signOutGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
    context: Context? = null
) {
    // Drop Firebase Auth session immediately so UI and protected routes lock down without delay
    runCatching { safeFirebaseAuth(context)?.signOut() }
    scope.launch {
        withContext(NonCancellable) {
            try {
                // Clear cached Credential Manager selection so next login lets user pick/switch accounts cleanly
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { safeFirebaseAuth(context)?.signOut() }
                onSignOutComplete()
            }
        }
    }
}
