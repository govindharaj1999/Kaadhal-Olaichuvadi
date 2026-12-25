package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

/**
 * Release-only App Check provider installer.
 *
 * Strictly installs the official Android Production provider (reCAPTCHA Enterprise)
 * provisioned for this project. DebugAppCheckProviderFactory is NOT linked into Release builds.
 */
internal fun installVariantAppCheckProvider(
    context: Context,
    intent: Intent?,
    app: FirebaseApp,
    appCheck: FirebaseAppCheck
) {
    val resId = context.resources.getIdentifier(
        APP_CHECK_RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    val siteKey = if (resId != 0) context.getString(resId) else null
    val providerKind = AppCheckPolicy.resolveProviderKind(
        isDebug = false,
        recaptchaSiteKey = siteKey
    )

    synchronized(appCheckInstallLock) {
        if (providerKind == AppCheckProviderKind.RECAPTCHA_ENTERPRISE && !siteKey.isNullOrBlank()) {
            if (installedAppCheckProviderKind != AppCheckProviderKind.RECAPTCHA_ENTERPRISE) {
                appCheck.installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey.trim())
                )
                installedAppCheckProviderKind = AppCheckProviderKind.RECAPTCHA_ENTERPRISE
                Log.d(APP_CHECK_TAG, "RecaptchaAppCheckProviderFactory installed.")
            }
        } else {
            Log.e(
                APP_CHECK_TAG,
                "Release App Check key missing or still set to placeholder (resFound=${resId != 0})."
            )
        }
    }
}
