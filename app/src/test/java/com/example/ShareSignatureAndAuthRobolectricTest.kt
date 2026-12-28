package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.test.core.app.ApplicationProvider
import com.example.analytics.ADMIN_EMAIL
import com.example.analytics.AdminAccessState
import com.example.ui.AdminDashboardDataState
import com.example.ui.AdminDashboardUiState
import com.example.audio.mapGoogleSignInError
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.share.KuralImageSharer
import com.example.share.KuralShareTemplate
import com.example.share.ShareSignatureStore
import com.example.share.SocialShareEngine
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuthException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-port-xxhdpi")
class ShareSignatureAndAuthRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private val sampleKural = KuralEntity(
        uid = KuralEntity.makeUid(KuralCollection.ORIGINAL_KAADHAL.id, 1),
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        kuralNumber = 1,
        sectionId = "first_love",
        chapterName = "காதல் தொடக்கம்",
        line1 = "கண்ணோடு கண்இணை நோக்கொக்கின் வாய்ச்சொற்கள்",
        line2 = "என்ன பயனும் இல.",
        meaning = "இருவரது கண்களும் காதலால் ஒன்றையொன்று சந்தித்தால் வார்த்தைகளுக்குத் தேவையில்லை.",
        explanation = "விளக்கம்",
        realLifeExample = "எடுத்துக்காட்டு",
        lifeLesson = "நெறி"
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ShareSignatureStore.clearAll(context)
    }

    @After
    fun tearDown() {
        ShareSignatureStore.clearAll(context)
    }

    @Test
    fun shareSignatureStore_savesLoadsAndClearsTextAndBitmap() {
        assertEquals("", ShareSignatureStore.getSignatureText(context))
        assertFalse(ShareSignatureStore.hasSignatureImage(context))
        assertNull(ShareSignatureStore.getSignatureBitmap(context))

        ShareSignatureStore.saveSignatureText(context, "  அன்புடன், கோவிந்தராஜன்  ")
        assertEquals("அன்புடன், கோவிந்தராஜன்", ShareSignatureStore.getSignatureText(context))

        val bmp = Bitmap.createBitmap(120, 48, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.RED)
        val saveRes = ShareSignatureStore.saveSignatureBitmap(context, bmp)
        bmp.recycle()
        assertTrue(saveRes.isSuccess)
        assertTrue(ShareSignatureStore.hasSignatureImage(context))

        val loaded = ShareSignatureStore.getSignatureBitmap(context)
        assertNotNull(loaded)
        loaded?.recycle()

        ShareSignatureStore.clearSignatureImage(context)
        assertFalse(ShareSignatureStore.hasSignatureImage(context))
        assertEquals("அன்புடன், கோவிந்தராஜன்", ShareSignatureStore.getSignatureText(context))

        ShareSignatureStore.clearAll(context)
        assertEquals("", ShareSignatureStore.getSignatureText(context))
    }

    @Test
    fun buildShareText_andMeaningOnly_appendSignatureOnlyWhenConfigured() {
        val baseShare = KuralShareTemplate.buildShareText(context, sampleKural, AppLanguage.TAMIL, null)
        assertTrue(baseShare.endsWith(KuralShareTemplate.OFFICIAL_WEBSITE_URL))

        val customSig = "— சு. கோவிந்தராஜன் (Official)"
        ShareSignatureStore.saveSignatureText(context, customSig)

        val signedShare = KuralShareTemplate.buildShareText(context, sampleKural, AppLanguage.TAMIL, null)
        assertTrue(signedShare.endsWith(customSig))
        assertTrue(signedShare.contains(KuralShareTemplate.OFFICIAL_WEBSITE_URL))

        val signedMeaning = SocialShareEngine.buildMeaningOnlyText(context, sampleKural, AppLanguage.TAMIL, null)
        assertTrue(signedMeaning.endsWith(customSig))
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun renderKuralScrollBitmap_stampsOwnerSignatureImageAboveFooter() {
        val plainBitmap = KuralImageSharer.renderKuralScrollBitmap(context, sampleKural)

        val sigBitmap = Bitmap.createBitmap(200, 60, Bitmap.Config.ARGB_8888)
        sigBitmap.eraseColor(Color.rgb(120, 10, 20))
        val saved = ShareSignatureStore.saveSignatureBitmap(context, sigBitmap)
        sigBitmap.recycle()
        assertTrue(saved.isSuccess)
        assertNotNull(ShareSignatureStore.getSignatureBitmap(context))
        ShareSignatureStore.saveSignatureText(context, "Official Sign")

        val signedBitmap = KuralImageSharer.renderKuralScrollBitmap(context, sampleKural)
        assertEquals(1080, signedBitmap.width)
        assertEquals(1350, signedBitmap.height)

        var diffCount = 0
        for (y in 1075..1185 step 5) {
            for (x in 420..660 step 10) {
                if (plainBitmap.getPixel(x, y) != signedBitmap.getPixel(x, y)) {
                    diffCount++
                }
            }
        }
        plainBitmap.recycle()
        signedBitmap.recycle()

        assertTrue(
            "Expected signature bitmap/text to visibly change pixels above footer line (diffCount=$diffCount)",
            diffCount > 0
        )
    }

    @Test
    fun mapGoogleSignInError_returnsClearBilingualMessages() {
        val noCred = mapGoogleSignInError(NoCredentialException("No credential"))
        assertTrue(noCred.contains("SHA-1"))
        assertTrue(noCred.contains("Gmail"))

        val providerMissing = mapGoogleSignInError(
            GetCredentialProviderConfigurationException("Provider missing")
        )
        assertTrue(providerMissing.contains("Google Play"))

        val tokenError = mapGoogleSignInError(
            GoogleIdTokenParsingException(RuntimeException("Invalid token"))
        )
        assertTrue(tokenError.contains("Web Client ID"))

        val authError = mapGoogleSignInError(
            FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED", "Disabled")
        )
        assertTrue(authError.contains("Google Sign-In"))

        val devError = mapGoogleSignInError(IllegalStateException("10: Developer error"))
        assertTrue(devError.contains("SHA-1"))
    }

    @Test
    fun adminSignatureSettingsCard_hiddenWhenSignedOutOrUnauthorized() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(accessState = AdminAccessState.SignedOut),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(
            0,
            composeRule.onAllNodes(hasTestTag("admin_signature_settings_card"))
                .fetchSemanticsNodes().size
        )
    }

    @Test
    fun adminSignatureSettingsCard_hiddenForUnauthorizedEmail() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.Unauthorized(
                            email = "otheruser@gmail.com",
                            emailVerified = true
                        )
                    ),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(
            0,
            composeRule.onAllNodes(hasTestTag("admin_signature_settings_card"))
                .fetchSemanticsNodes().size
        )
    }

    @Test
    fun adminSignatureSettingsCard_visibleOnlyForAuthorizedOwner() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.Authorized(ADMIN_EMAIL),
                        dataState = AdminDashboardDataState.Idle
                    ),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("admin_signature_settings_card"))
        composeRule.onNodeWithTag("admin_signature_settings_card").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_signature_save_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_signature_upload_button").assertIsDisplayed()
    }
}
