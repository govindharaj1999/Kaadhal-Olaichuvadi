package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck

internal const val APP_CHECK_TAG = "AppCheckInit"

// App Check contract keys defined by the Firebase Android SDK and runtime harness.
internal const val APP_CHECK_DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
internal const val APP_CHECK_DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
internal const val APP_CHECK_DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
internal const val APP_CHECK_RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private val APP_CHECK_HTTP_STATUS_REGEX = Regex("\\b(400|401|403|404|429|500|502|503|504)\\b")
private val PLACEHOLDER_RECAPTCHA_KEYS = setOf(
    "recaptcha-site-key-pending-publish",
    "YOUR_RECAPTCHA_ENTERPRISE_SITE_KEY"
)

enum class AppCheckProviderKind {
    DEBUG,
    RECAPTCHA_ENTERPRISE,
    UNCONFIGURED
}

/**
 * Pure policy & redaction helpers for Firebase App Check initialization.
 *
 * Security invariants:
 * - Debug tokens and secrets are NEVER hardcoded or emitted to Logcat.
 * - Debug builds strictly install DebugAppCheckProviderFactory (from src/debug only).
 * - Release builds strictly install RecaptchaAppCheckProviderFactory (from src/release only)
 *   with a real non-placeholder site key; firebase-appcheck-debug is excluded via debugImplementation.
 * - App Check enforcement is never bypassed or disabled.
 */
internal object AppCheckPolicy {

    fun normalizeDebugToken(rawExtra: String?): String? {
        val trimmed = rawExtra?.trim().orEmpty()
        return trimmed.takeIf { it.isNotEmpty() }
    }

    fun isUsableRecaptchaSiteKey(siteKey: String?): Boolean {
        val trimmed = siteKey?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        return PLACEHOLDER_RECAPTCHA_KEYS.none { it.equals(trimmed, ignoreCase = true) }
    }

    fun resolveProviderKind(isDebug: Boolean, recaptchaSiteKey: String?): AppCheckProviderKind {
        return if (isDebug) {
            AppCheckProviderKind.DEBUG
        } else if (isUsableRecaptchaSiteKey(recaptchaSiteKey)) {
            AppCheckProviderKind.RECAPTCHA_ENTERPRISE
        } else {
            AppCheckProviderKind.UNCONFIGURED
        }
    }

    fun extractHttpStatus(error: Throwable?): String {
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 6) {
            val match = APP_CHECK_HTTP_STATUS_REGEX.find(current.message.orEmpty())
            if (match != null) return match.groupValues[1]
            current = current.cause
            depth++
        }
        return "none"
    }

    fun safeInitDiagnostic(
        providerKind: AppCheckProviderKind,
        hasIntentExtra: Boolean,
        hasStoredSecret: Boolean
    ): String {
        return "provider=${providerKind.name} hasIntentDebugExtra=$hasIntentExtra hasStoredDebugSecret=$hasStoredSecret"
    }

    fun safeTokenFailureDiagnostic(error: Throwable): String {
        val errorType = error::class.java.simpleName
        val httpStatus = extractHttpStatus(error)
        return "tokenExchange=FAILED provider=DEBUG errorType=$errorType http=$httpStatus"
    }
}

internal val appCheckInstallLock = Any()

@Volatile
internal var installedAppCheckProviderKind: AppCheckProviderKind? = null

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (!isFirebaseInitialized(context)) {
            FirebaseApp.initializeApp(context)
        }
        if (!isFirebaseInitialized(context)) {
            Log.w(APP_CHECK_TAG, "FirebaseApp is not configured in this build; skipping App Check setup.")
            return
        }

        val app = runCatching { FirebaseApp.getInstance() }.getOrNull()
        val appCheck = runCatching { FirebaseAppCheck.getInstance() }.getOrNull()
        if (app == null || appCheck == null) {
            Log.e(APP_CHECK_TAG, "FirebaseApp or FirebaseAppCheck unavailable; skipping provider install.")
            return
        }

        installVariantAppCheckProvider(
            context = context,
            intent = intent,
            app = app,
            appCheck = appCheck
        )
    } catch (e: Exception) {
        Log.e(APP_CHECK_TAG, "Failed to initialize Firebase App Check (type=${e::class.java.simpleName}).")
    }
}
