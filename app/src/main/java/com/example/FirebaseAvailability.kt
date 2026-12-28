package com.example

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

/**
 * Thrown when a live Firebase feature (Auth, AI Logic, Firestore) is invoked on a build
 * where `FirebaseApp` is not initialized (for example, a CI build produced without
 * `app/google-services.json`).
 */
class FirebaseNotConfiguredException(
    message: String = "Default FirebaseApp is not initialized."
) : IllegalStateException(message)

/**
 * Checks safely whether a default [FirebaseApp] is initialized for [context].
 * Never throws, even if `app/google-services.json` was omitted at build time.
 */
fun isFirebaseInitialized(context: Context): Boolean = runCatching {
    FirebaseApp.getApps(context).isNotEmpty()
}.getOrDefault(false)

/**
 * Fallback check for contexts where no [Context] reference is in scope.
 */
fun isAnyFirebaseAppInitialized(): Boolean = runCatching {
    FirebaseApp.getInstance()
}.isSuccess

/**
 * Returns [FirebaseAuth] only if Firebase is initialized, otherwise null.
 */
fun safeFirebaseAuth(context: Context? = null): FirebaseAuth? {
    val initialized = if (context != null) {
        isFirebaseInitialized(context)
    } else {
        isAnyFirebaseAppInitialized()
    }
    if (!initialized) return null
    return runCatching { FirebaseAuth.getInstance() }.getOrNull()
}

/**
 * Throws [FirebaseNotConfiguredException] if Firebase is not initialized.
 */
fun ensureFirebaseInitialized(context: Context? = null) {
    val initialized = if (context != null) {
        isFirebaseInitialized(context)
    } else {
        isAnyFirebaseAppInitialized()
    }
    if (!initialized) {
        throw FirebaseNotConfiguredException()
    }
}
