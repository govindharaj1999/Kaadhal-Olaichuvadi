package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

@Volatile
private var debugProbeScheduled: Boolean = false

internal var enableDebugTokenProbe: Boolean = true

internal fun resetAppCheckStateForTesting() {
    synchronized(appCheckInstallLock) {
        installedAppCheckProviderKind = null
        debugProbeScheduled = false
        enableDebugTokenProbe = true
    }
}

internal fun persistDebugTokenSynchronously(
    context: Context,
    persistenceKey: String,
    rawToken: String?
): Boolean {
    val normalized = AppCheckPolicy.normalizeDebugToken(rawToken) ?: return false
    val prefs = context.getSharedPreferences(
        "$APP_CHECK_DEBUG_STORE_PREFIX$persistenceKey",
        Context.MODE_PRIVATE
    )
    // CRITICAL: MUST use commit() instead of apply() so the secret is written
    // synchronously before DebugAppCheckProviderFactory reads it.
    return prefs.edit()
        .putString(APP_CHECK_DEBUG_SECRET_KEY, normalized)
        .commit()
}

internal fun hasStoredDebugSecret(context: Context, persistenceKey: String): Boolean {
    val prefs = context.getSharedPreferences(
        "$APP_CHECK_DEBUG_STORE_PREFIX$persistenceKey",
        Context.MODE_PRIVATE
    )
    return !prefs.getString(APP_CHECK_DEBUG_SECRET_KEY, null).isNullOrBlank()
}

internal fun installVariantAppCheckProvider(
    context: Context,
    intent: Intent?,
    app: FirebaseApp,
    appCheck: FirebaseAppCheck
) {
    val rawDebugToken = intent?.getStringExtra(APP_CHECK_DEBUG_TOKEN_EXTRA)
    val hasIntentExtra = AppCheckPolicy.normalizeDebugToken(rawDebugToken) != null
    val persistenceKey = app.persistenceKey

    val persisted = if (hasIntentExtra) {
        persistDebugTokenSynchronously(context, persistenceKey, rawDebugToken)
    } else {
        false
    }
    val storedSecretPresent = hasStoredDebugSecret(context, persistenceKey)

    if (hasIntentExtra) {
        Log.d(
            APP_CHECK_TAG,
            "App Check debug secret updated from launch intent (committed=$persisted)."
        )
    } else if (!storedSecretPresent) {
        Log.w(
            APP_CHECK_TAG,
            "No debug token in launch intent or local store. Firebase SDK will generate a device token; register it in Firebase Console -> App Check -> Apps before testing AI Reflection on a physical device."
        )
    } else {
        Log.d(APP_CHECK_TAG, "Using existing local App Check debug secret (value redacted).")
    }

    synchronized(appCheckInstallLock) {
        if (installedAppCheckProviderKind != AppCheckProviderKind.DEBUG) {
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            installedAppCheckProviderKind = AppCheckProviderKind.DEBUG
            Log.d(
                APP_CHECK_TAG,
                AppCheckPolicy.safeInitDiagnostic(
                    providerKind = AppCheckProviderKind.DEBUG,
                    hasIntentExtra = hasIntentExtra,
                    hasStoredSecret = storedSecretPresent
                )
            )
        }
    }

    scheduleSafeDebugTokenProbe(appCheck)
}

private fun scheduleSafeDebugTokenProbe(appCheck: FirebaseAppCheck) {
    if (!enableDebugTokenProbe) return
    synchronized(appCheckInstallLock) {
        if (debugProbeScheduled) return
        debugProbeScheduled = true
    }
    runCatching {
        appCheck.getAppCheckToken(false)
            .addOnSuccessListener {
                // Never log the token string itself.
                Log.d(APP_CHECK_TAG, "tokenExchange=SUCCESS provider=DEBUG")
            }
            .addOnFailureListener { error ->
                val diag = AppCheckPolicy.safeTokenFailureDiagnostic(error)
                val hint = if (AppCheckPolicy.extractHttpStatus(error) == "403") {
                    " Register this device's Firebase Debug App Check token in Firebase Console -> App Check -> Apps."
                } else {
                    ""
                }
                Log.e(APP_CHECK_TAG, "$diag.$hint")
            }
    }.onFailure { error ->
        Log.w(APP_CHECK_TAG, "Debug App Check token probe unavailable (type=${error::class.java.simpleName}).")
    }
}
