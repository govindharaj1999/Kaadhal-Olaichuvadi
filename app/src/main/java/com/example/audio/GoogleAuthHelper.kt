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
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.isFirebaseInitialized
import com.example.safeFirebaseAuth
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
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
internal fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        DEFAULT_WEB_CLIENT_ID_RES,
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return runCatching { context.getString(resId) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() && it != "null" }
}

/**
 * Maps Credential Manager, Google ID, and Firebase Auth failures into clear
 * Tamil/English messages so sign-in issues never fail silently on screen.
 */
internal fun mapGoogleSignInError(throwable: Throwable): String {
    val rawMessage = throwable.localizedMessage?.trim().orEmpty()
    val lower = rawMessage.lowercase()
    return when {
        throwable is NoCredentialException ->
            "Google கணக்கு கிடைக்கவில்லை (No Google account found). சாதனத்தில் Gmail கணக்கைச் சேர்த்து, Google Play சேவைகள் புதுப்பிக்கப்பட்டுள்ளதா எனச் சரிபார்க்கவும். APK-இன் SHA-1 Firebase-இல் இணைக்கப்படவில்லை என்றாலும் இது ஏற்படலாம்."

        throwable is GetCredentialProviderConfigurationException ->
            "Google உள்நுழைவுச் சேவை இந்தச் சாதனத்தில் தயாராக இல்லை (Provider not configured). Google Play சேவைகளைப் புதுப்பித்து மீண்டும் முயற்சிக்கவும்."

        throwable is GetCredentialUnsupportedException ->
            "இந்தச் சாதனத்தில் Credential Manager ஆதரிக்கப்படவில்லை (Unsupported on this device)."

        throwable is GoogleIdTokenParsingException ->
            "Google சான்று டோக்கனைச் சரிபார்க்க முடியவில்லை (Invalid Google ID token). Web Client ID / google-services.json சரியாக உள்ளதா எனச் சரிபார்க்கவும்."

        throwable is FirebaseNetworkException || lower.contains("network") ->
            "இணைய இணைப்பைச் சரிபார்த்து மீண்டும் முயற்சிக்கவும் (Network error during Google Sign-In)."

        throwable is FirebaseAuthException -> when (throwable.errorCode) {
            "ERROR_INVALID_CREDENTIAL" ->
                "Google உள்நுழைவுச் சான்று செல்லுபடியாகவில்லை (Invalid credential). மீண்டும் முயற்சிக்கவும்."
            "ERROR_USER_DISABLED" ->
                "இந்தக் கணக்கு முடக்கப்பட்டுள்ளது (Account disabled)."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Firebase Console-இல் Google Sign-In இயக்கப்படவில்லை (Provider disabled)."
            "ERROR_NETWORK_REQUEST_FAILED" ->
                "இணைய இணைப்பு தோல்வியடைந்தது (Network error). மீண்டும் முயற்சிக்கவும்."
            else ->
                "Firebase உள்நுழைவு தோல்வி (${throwable.errorCode}): ${rawMessage.ifBlank { "Please try again." }}"
        }

        lower.contains("developer error") || lower.contains("10:") || lower.contains("reauth") ->
            "Google Sign-In அமைப்புப் பிழை (SHA-1 / Web Client ID mismatch). இந்த APK கையொப்பத்தின் SHA-1 Firebase Console-இல் உள்ளதா எனச் சரிபார்க்கவும்."

        throwable is GetCredentialException ->
            if (rawMessage.isNotBlank()) {
                "கூகுள் உள்நுழைவு தோல்வியடைந்தது (Sign-In failed): $rawMessage"
            } else {
                "கூகுள் உள்நுழைவு தோல்வியடைந்தது (Sign-In failed). மீண்டும் முயற்சிக்கவும்."
            }

        rawMessage.isNotBlank() ->
            "கூகுள் உள்நுழைவு தோல்வி: $rawMessage"

        else ->
            "கூகுள் உள்நுழைவு தோல்வியடைந்தது (Google Sign-In failed). மீண்டும் முயற்சிக்கவும்."
    }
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
        Log.w(AUTH_TAG, "Skipping auto sign-in: default_web_client_id is missing.")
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
        } catch (e: Exception) {
            Log.d(AUTH_TAG, "Silent auto sign-in unavailable: ${e.message}")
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
        onAuthError("கூகுள் உள்நுழைவைத் தொடங்க இயலவில்லை (Activity unavailable). மீண்டும் முயற்சிக்கவும்.")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        Log.e(AUTH_TAG, "Google Sign-In aborted: default_web_client_id string resource is missing or blank.")
        onAuthError(context.getString(R.string.auth_missing_web_client_id))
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
                onAuthError("எதிர்பாராத உள்நுழைவு சான்று வகை (Unexpected credential type).")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(mapGoogleSignInError(e))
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
