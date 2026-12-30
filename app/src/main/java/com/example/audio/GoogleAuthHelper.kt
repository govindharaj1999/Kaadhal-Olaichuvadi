package com.example.audio

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.safeFirebaseAuth
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"
internal const val GOOGLE_WEB_CLIENT_ID =
    "38765132148-gml6m14m65vluk33frs5fea3tr6vdk11.apps.googleusercontent.com"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun findApiException(throwable: Throwable?): ApiException? {
    var current = throwable
    var depth = 0
    while (current != null && depth < 6) {
        if (current is ApiException) return current
        current = current.cause
        depth++
    }
    return null
}

/**
 * Distinguishes a real user dismiss from Google Play Services returning a
 * cancellation exception that actually carries a configuration, SHA-1, reauth,
 * or network failure message.
 */
internal fun isLikelyUserCancellation(exception: GetCredentialCancellationException): Boolean {
    val msg = listOfNotNull(exception.message, exception.cause?.message)
        .joinToString(" ")
        .trim()
        .lowercase()
    if (msg.isBlank()) return true
    val errorKeywords = listOf(
        "developer",
        "sha",
        "mismatch",
        "284",
        "reauth",
        "network",
        "disabled",
        "config",
        "play services",
        "not found",
        "invalid",
        "error",
        "failed",
        "10:",
        "12500",
        "[10]",
        "[16]",
        "[7]"
    )
    if (errorKeywords.any { msg.contains(it) }) return false
    return msg.contains("cancel") || msg.contains("dismiss") || msg.contains("back")
}

/**
 * Maps Credential Manager, Google ID, Play Services ApiException, and Firebase Auth
 * failures into a clear Tamil/English diagnostic message containing the root-cause
 * category (SHA-1 mismatch, disabled provider, network error, etc.) plus the exact
 * failing stage, exception class, error code, and message.
 */
internal fun mapGoogleSignInError(
    throwable: Throwable,
    stage: String = "GoogleSignIn"
): String {
    val apiEx = findApiException(throwable)
    val rawMessage = throwable.localizedMessage?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: throwable.cause?.localizedMessage?.trim().orEmpty()
    val lower = (rawMessage + " " + (throwable.cause?.message.orEmpty())).lowercase()
    val exceptionName = throwable::class.java.simpleName.ifBlank { "Exception" }
    val errorCode = when {
        throwable is FirebaseAuthException -> throwable.errorCode
        apiEx != null -> "${apiEx.statusCode} (${CommonStatusCodes.getStatusCodeString(apiEx.statusCode)})"
        throwable is GetCredentialException -> throwable.type
        else -> "N/A"
    }

    val isSha1Mismatch = apiEx?.statusCode == CommonStatusCodes.DEVELOPER_ERROR ||
        apiEx?.statusCode == 10 ||
        lower.contains("developer_error") ||
        lower.contains("developer error") ||
        lower.contains("developer console") ||
        lower.contains("28444") ||
        lower.contains("10:") ||
        lower.contains("[10]") ||
        lower.contains("reauth") ||
        lower.contains("[16]") ||
        lower.contains("sha-1") ||
        lower.contains("sha1")

    val isDisabledProvider = (throwable is FirebaseAuthException &&
        throwable.errorCode == "ERROR_OPERATION_NOT_ALLOWED") ||
        lower.contains("operation_not_allowed") ||
        lower.contains("provider is disabled")

    val isNetworkError = throwable is FirebaseNetworkException ||
        (throwable is FirebaseAuthException && throwable.errorCode == "ERROR_NETWORK_REQUEST_FAILED") ||
        apiEx?.statusCode == CommonStatusCodes.NETWORK_ERROR ||
        lower.contains("network")

    val summary = when {
        isSha1Mismatch ->
            "SHA-1 mismatch / DEVELOPER_ERROR (10): இந்த APK கையொப்பத்தின் SHA-1 / Web Client ID Firebase Console-இல் சரியாக இணைக்கப்பட்டுள்ளதா எனச் சரிபார்க்கவும்."

        isDisabledProvider ->
            "Google Sign-In Provider முடக்கப்பட்டுள்ளது (Disabled provider): Firebase Console → Authentication → Sign-in method → Google-ஐ இயக்கவும்."

        isNetworkError ->
            "இணைய இணைப்புப் பிழை (Network error): இணைய இணைப்பைச் சரிபார்த்து மீண்டும் முயற்சிக்கவும்."

        throwable is NoCredentialException ->
            "Google கணக்கு கிடைக்கவில்லை (No Google account / NoCredentialException). சாதனத்தில் Gmail கணக்கைச் சேர்த்து, Google Play சேவைகளைப் புதுப்பித்து, APK-இன் SHA-1 Firebase-இல் உள்ளதா எனச் சரிபார்க்கவும்."

        throwable is GetCredentialProviderConfigurationException ->
            "Google உள்நுழைவுச் சேவை இந்தச் சாதனத்தில் தயாராக இல்லை (Provider not configured). Google Play சேவைகளைப் புதுப்பித்து மீண்டும் முயற்சிக்கவும்."

        throwable is GetCredentialUnsupportedException ->
            "இந்தச் சாதனத்தில் Credential Manager ஆதரிக்கப்படவில்லை (Unsupported on this device)."

        throwable is GoogleIdTokenParsingException ->
            "Google சான்று டோக்கனைச் சரிபார்க்க முடியவில்லை (GoogleIdTokenCredential parsing failed). Web Client ID சரியாக உள்ளதா எனச் சரிபார்க்கவும்."

        throwable is FirebaseAuthException -> when (throwable.errorCode) {
            "ERROR_INVALID_CREDENTIAL" ->
                "Google உள்நுழைவுச் சான்று செல்லுபடியாகவில்லை (ERROR_INVALID_CREDENTIAL). மீண்டும் முயற்சிக்கவும்."
            "ERROR_USER_DISABLED" ->
                "இந்தக் கணக்கு முடக்கப்பட்டுள்ளது (ERROR_USER_DISABLED)."
            "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
                "இந்த மின்னஞ்சல் வேறொரு உள்நுழைவு முறையுடன் பதிவு செய்யப்பட்டுள்ளது."
            else ->
                "Firebase உள்நுழைவு தோல்வி (${throwable.errorCode})."
        }

        apiEx?.statusCode == 12500 || lower.contains("12500") || lower.contains("sign_in_failed") ->
            "Google Sign-In தோல்வி (SIGN_IN_FAILED / 12500): SHA-1, OAuth consent screen அல்லது Support email Firebase Console-இல் அமைக்கப்பட்டுள்ளதா எனச் சரிபார்க்கவும்."

        else ->
            "$exceptionName: ${rawMessage.ifBlank { "(empty)" }}"
    }

    val messageText = rawMessage.ifBlank { "(empty)" }
    val details = buildString {
        appendLine(summary)
        appendLine()
        appendLine("$exceptionName: $messageText")
        appendLine("Stage: $stage")
        appendLine("Exception: $exceptionName")
        appendLine("Code: $errorCode")
        append("Message: $messageText")
    }
    return details
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (runCatching { FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(GOOGLE_WEB_CLIENT_ID)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                FirebaseAuth.getInstance().signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(AUTH_TAG, "Silent auto sign-in unavailable: ${e.javaClass.simpleName}: ${e.message}")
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
    onAuthCancelled: () -> Unit = {},
    onAuthCancelledWithDetails: ((String) -> Unit)? = null
) {
    val activity = context.findActivity() ?: run {
        val msg = "IllegalStateException: Activity context not found.\n\nStage: ActivityLookup\nCode: NO_ACTIVITY"
        Log.e(AUTH_TAG, msg)
        onAuthError(msg)
        return
    }
    Log.i(AUTH_TAG, "Starting Google Sign-In directly with CredentialManager (package=${context.packageName}, clientIdSuffix=${GOOGLE_WEB_CLIENT_ID.takeLast(24)})")
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = GOOGLE_WEB_CLIENT_ID).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        var stage = "CredentialManager"
        try {
            val response = credentialManager.getCredential(activity, request)
            val cred = response.credential
            Log.i(AUTH_TAG, "CredentialManager returned credential class=${cred.javaClass.simpleName}, type=${cred.type}")

            if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val msg = "UnexpectedCredentialException: Received ${cred.javaClass.simpleName} (type=${cred.type})\n\nStage: CredentialValidation\nCode: ${cred.type}"
                Log.e(AUTH_TAG, msg)
                onAuthError(msg)
                return@launch
            }

            stage = "GoogleIdTokenCredential"
            val idTokenCredential = GoogleIdTokenCredential.createFrom(cred.data)
            val token = idTokenCredential.idToken
            if (token.isBlank()) {
                val msg = "IllegalStateException: Empty Google ID token.\n\nStage: GoogleIdTokenCredential\nCode: EMPTY_ID_TOKEN"
                Log.e(AUTH_TAG, msg)
                onAuthError(msg)
                return@launch
            }
            Log.i(AUTH_TAG, "Parsed GoogleIdTokenCredential for id=${idTokenCredential.id}")

            stage = "FirebaseAuth"
            val authResult = FirebaseAuth.getInstance().signInWithCredential(
                GoogleAuthProvider.getCredential(token, null)
            ).await()
            if (authResult.user == null) {
                val msg = "IllegalStateException: authResult.user is null.\n\nStage: FirebaseAuth\nCode: NULL_USER"
                Log.e(AUTH_TAG, msg)
                onAuthError(msg)
                return@launch
            }
            Log.i(AUTH_TAG, "FirebaseAuth sign-in succeeded for uid=${authResult.user?.uid}")
            onAuthSuccess()
        } catch (e: GetCredentialCancellationException) {
            if (isLikelyUserCancellation(e)) {
                val rawMsg = e.message?.trim().takeUnless { it.isNullOrBlank() } ?: "(empty message)"
                val cancelDetails = "${e.javaClass.simpleName}: $rawMsg (Stage: $stage, Code: ${e.type})"
                Log.w(AUTH_TAG, cancelDetails, e)
                onAuthCancelled()
                onAuthCancelledWithDetails?.invoke(cancelDetails)
            } else {
                val detailed = mapGoogleSignInError(e, stage = stage)
                Log.e(AUTH_TAG, "Google Sign-In failed with cancellation wrapper at $stage:\n$detailed", e)
                onAuthError(detailed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detailed = mapGoogleSignInError(e, stage = stage)
            Log.e(AUTH_TAG, "Google Sign-In failed at $stage:\n$detailed", e)
            onAuthError(detailed)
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
