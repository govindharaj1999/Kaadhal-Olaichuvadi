package com.example.analytics

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import com.example.BuildConfig
import com.example.data.PreferencesRepository
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics

private const val ANALYTICS_TAG = "AnalyticsManager"

class AnalyticsManager(
    context: Context,
    private val preferencesRepository: PreferencesRepository
) {
    private val appContext = context.applicationContext

    private val firebaseAnalytics: FirebaseAnalytics? by lazy {
        if (!com.example.isFirebaseInitialized(appContext)) return@lazy null
        runCatching { Firebase.analytics }
            .onFailure { Log.w(ANALYTICS_TAG, "Firebase Analytics unavailable: ${it.message}") }
            .getOrNull()
    }

    fun detectInstallChannel(): InstallChannel {
        return try {
            val pm = appContext.packageManager
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(appContext.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(appContext.packageName)
            }
            when {
                installer == "com.android.vending" -> InstallChannel.GOOGLE_PLAY
                installer.isNullOrBlank() ||
                    installer == "com.google.android.packageinstaller" ||
                    installer == "com.android.packageinstaller" ||
                    installer == "com.android.shell" -> InstallChannel.DIRECT_SHARED_APK
                else -> InstallChannel.OTHER_STORE
            }
        } catch (_: Exception) {
            InstallChannel.UNKNOWN
        }
    }

    /**
     * Records a privacy-minimal install / first_open event (including directly shared APK installs
     * without requiring Google Play) and an app_open event for every session.
     * Collects no personal data or hardware identifiers.
     */
    suspend fun recordAppLaunch(): InstallChannel {
        val channel = detectInstallChannel()
        val todayUtc = UtcDateHelper.todayUtcDate()
        val localMeta = preferencesRepository.getOrCreateLocalInstallMetadata(todayUtc)
        val analytics = firebaseAnalytics ?: return channel

        try {
            if (!localMeta.isFirstOpenLogged) {
                val firstOpenBundle = Bundle().apply {
                    putString("install_channel", channel.wireValue)
                    putString("app_version", BuildConfig.VERSION_NAME)
                }
                analytics.logEvent("app_install_recorded", firstOpenBundle)
                preferencesRepository.markFirstOpenLogged()
            }

            val openBundle = Bundle().apply {
                putString("install_channel", channel.wireValue)
                putString("app_version", BuildConfig.VERSION_NAME)
            }
            analytics.logEvent("app_open_recorded", openBundle)
        } catch (e: Exception) {
            Log.w(ANALYTICS_TAG, "Failed to log launch event: ${e.message}")
        }
        return channel
    }

    fun logScreenView(screenName: String) {
        val safeName = screenName.take(40)
        val analytics = firebaseAnalytics ?: return
        try {
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, safeName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, safeName)
            }
            analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        } catch (e: Exception) {
            Log.w(ANALYTICS_TAG, "Failed to log screen view ($safeName): ${e.message}")
        }
    }
}
