package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppCheckSecurityRobolectricTest {

    private val testPersistenceKey = "test-persistence-key"
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        resetAppCheckStateForTesting()
        context.getSharedPreferences(
            "$APP_CHECK_DEBUG_STORE_PREFIX$testPersistenceKey",
            Context.MODE_PRIVATE
        ).edit().clear().commit()
    }

    @After
    fun tearDown() {
        resetAppCheckStateForTesting()
    }

    @Test
    fun resolveProviderKind_strictlySeparatesDebugAndRelease() {
        assertEquals(
            AppCheckProviderKind.DEBUG,
            AppCheckPolicy.resolveProviderKind(isDebug = true, recaptchaSiteKey = null)
        )
        assertEquals(
            AppCheckProviderKind.DEBUG,
            AppCheckPolicy.resolveProviderKind(
                isDebug = true,
                recaptchaSiteKey = "6LcTestRealLookingKey123456"
            )
        )
        assertEquals(
            AppCheckProviderKind.RECAPTCHA_ENTERPRISE,
            AppCheckPolicy.resolveProviderKind(
                isDebug = false,
                recaptchaSiteKey = "6LcTestRealLookingKey123456"
            )
        )
        assertEquals(
            AppCheckProviderKind.UNCONFIGURED,
            AppCheckPolicy.resolveProviderKind(isDebug = false, recaptchaSiteKey = "")
        )
        assertEquals(
            AppCheckProviderKind.UNCONFIGURED,
            AppCheckPolicy.resolveProviderKind(
                isDebug = false,
                recaptchaSiteKey = "recaptcha-site-key-pending-publish"
            )
        )
        assertEquals(
            AppCheckProviderKind.UNCONFIGURED,
            AppCheckPolicy.resolveProviderKind(
                isDebug = false,
                recaptchaSiteKey = "YOUR_RECAPTCHA_ENTERPRISE_SITE_KEY"
            )
        )
    }

    @Test
    fun normalizeDebugToken_trimsWhitespaceAndRejectsBlank() {
        assertNull(AppCheckPolicy.normalizeDebugToken(null))
        assertNull(AppCheckPolicy.normalizeDebugToken(""))
        assertNull(AppCheckPolicy.normalizeDebugToken("   \n\t  "))
        assertEquals(
            "unit-test-debug-secret-value",
            AppCheckPolicy.normalizeDebugToken("  unit-test-debug-secret-value \n")
        )
    }

    @Test
    fun persistDebugTokenSynchronously_commitsImmediatelyAndRejectsBlank() {
        assertFalse(persistDebugTokenSynchronously(context, testPersistenceKey, "   "))
        assertFalse(hasStoredDebugSecret(context, testPersistenceKey))

        val saved = persistDebugTokenSynchronously(
            context,
            testPersistenceKey,
            "  synthetic-test-token-not-real  "
        )
        assertTrue(saved)
        assertTrue(hasStoredDebugSecret(context, testPersistenceKey))

        val prefs = context.getSharedPreferences(
            "$APP_CHECK_DEBUG_STORE_PREFIX$testPersistenceKey",
            Context.MODE_PRIVATE
        )
        assertEquals(
            "synthetic-test-token-not-real",
            prefs.getString(APP_CHECK_DEBUG_SECRET_KEY, null)
        )
    }

    @Test
    fun safeDiagnostics_neverLeakTokenOrRawServerPayload() {
        val secret = "SUPER-SECRET-DEBUG-UUID-1234"
        val err = RuntimeException("HTTP 403 Forbidden: invalid App Check token $secret")
        val initDiag = AppCheckPolicy.safeInitDiagnostic(
            providerKind = AppCheckProviderKind.DEBUG,
            hasIntentExtra = true,
            hasStoredSecret = true
        )
        val failDiag = AppCheckPolicy.safeTokenFailureDiagnostic(err)

        assertFalse(initDiag.contains(secret))
        assertFalse(failDiag.contains(secret))
        assertTrue(initDiag.contains("provider=DEBUG"))
        assertTrue(initDiag.contains("hasIntentDebugExtra=true"))
        assertTrue(initDiag.contains("hasStoredDebugSecret=true"))
        assertTrue(failDiag.contains("http=403"))
        assertTrue(failDiag.contains("tokenExchange=FAILED"))
    }

    @Test
    fun extractHttpStatus_handlesNestedCausesAndMissingStatus() {
        val nested = IllegalStateException(
            "outer wrapper",
            RuntimeException("Server responded with status 403 permission denied")
        )
        assertEquals("403", AppCheckPolicy.extractHttpStatus(nested))
        assertEquals("none", AppCheckPolicy.extractHttpStatus(RuntimeException("unknown error")))
    }

    @Test
    fun packagedRecaptchaSiteKey_isRealNonPlaceholderKey() {
        val resId = context.resources.getIdentifier("recaptcha_site_key", "string", context.packageName)
        assertTrue("recaptcha_site_key resource must exist", resId != 0)
        val siteKey = context.getString(resId)
        assertTrue(
            "recaptcha_site_key must be a real key and not a placeholder",
            AppCheckPolicy.isUsableRecaptchaSiteKey(siteKey)
        )
    }
}
