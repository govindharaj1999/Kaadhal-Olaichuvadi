package com.example

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeGenerator
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeRepository
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeScreen
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeShareManager
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeUiState
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeViewModel
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrErrorType
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrUrlValidationResult
import com.example.analytics.AdminAccessState
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import androidx.core.content.FileProvider
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QrCodeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeQrCodeRepository(
        context: Context,
        initialUrl: String = ""
    ) : QrCodeRepository(context) {
        private val flow = MutableStateFlow(initialUrl)
        var lastSaved: String? = null

        override val savedUrlFlow: Flow<String> = flow

        override suspend fun saveOfficialUrl(normalizedHttpsUrl: String) {
            lastSaved = normalizedHttpsUrl
            flow.value = normalizedHttpsUrl
        }

        override suspend fun clearOfficialUrl() {
            flow.value = ""
        }
    }

    private fun decodeQrFromBitmap(bitmap: Bitmap): String {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        return MultiFormatReader().decode(binaryBitmap, hints).text
    }

    @Test
    fun validateHttpsUrl_enforcesPublicHttpsOnly() {
        assertEquals(QrUrlValidationResult.Empty, QrCodeGenerator.validateHttpsUrl(""))
        assertEquals(QrUrlValidationResult.Empty, QrCodeGenerator.validateHttpsUrl("   "))
        assertEquals(
            QrUrlValidationResult.InvalidScheme,
            QrCodeGenerator.validateHttpsUrl("http://example.com")
        )
        assertEquals(
            QrUrlValidationResult.InvalidScheme,
            QrCodeGenerator.validateHttpsUrl("upi://pay?pa=test@upi")
        )
        assertEquals(
            QrUrlValidationResult.InvalidUrl,
            QrCodeGenerator.validateHttpsUrl("https://localhost")
        )
        assertEquals(
            QrUrlValidationResult.InvalidUrl,
            QrCodeGenerator.validateHttpsUrl("https://example.com/with space")
        )
        assertEquals(
            QrUrlValidationResult.InvalidUrl,
            QrCodeGenerator.validateHttpsUrl("https://user:pass@example.com")
        )
        assertEquals(
            QrUrlValidationResult.Valid("https://example.org/kaadhal-thirukkural/"),
            QrCodeGenerator.validateHttpsUrl("  https://example.org/kaadhal-thirukkural/  ")
        )
    }

    @Test
    fun generateQrBitmap_decodesExactUrlAndHasWhiteQuietZone() {
        val url = "https://example.org/kaadhal-thirukkural/"
        val result = QrCodeGenerator.generateQrBitmap(url, sizePx = 1024)
        assertTrue("QR bitmap generation should succeed", result.isSuccess)
        val bitmap = result.getOrThrow()

        assertEquals(1024, bitmap.width)
        assertEquals(1024, bitmap.height)
        // Outer corners must remain pure white for reliable quiet zone scanning
        assertEquals(Color.WHITE, bitmap.getPixel(0, 0))
        assertEquals(Color.WHITE, bitmap.getPixel(1023, 0))
        assertEquals(Color.WHITE, bitmap.getPixel(0, 1023))
        assertEquals(Color.WHITE, bitmap.getPixel(1023, 1023))

        val decoded = decodeQrFromBitmap(bitmap)
        assertEquals(url, decoded)
    }

    @Test
    fun renderBrandedQrCard_remainsScannableAndDecodesExactUrl() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val url = "https://example.org/kaadhal-thirukkural/"
        val qrBitmap = QrCodeGenerator.generateQrBitmap(url).getOrThrow()
        val cardBitmap = QrCodeGenerator.renderBrandedQrCard(context, url, qrBitmap)

        assertEquals(1080, cardBitmap.width)
        assertEquals(1350, cardBitmap.height)
        assertEquals(url, decodeQrFromBitmap(cardBitmap))
    }

    @Test
    fun copyUrlToClipboard_copiesExactHttpsLink() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val url = "https://example.org/kaadhal-thirukkural/"
        val result = QrCodeShareManager.copyUrlToClipboard(context, url)
        assertTrue(result.isSuccess)

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
        assertEquals(url, copied)
    }

    @Test
    fun fileProvider_exposesSharedQrCacheDirectory() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val outDir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
        val file = File(outDir, "kaadhal_thirukkural_qr.png")
        file.writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        assertEquals("content", uri.scheme)
        assertTrue(uri.toString().contains("shared_qr"))
        file.delete()
    }

    @Test
    fun settingsScreen_displaysQrCodeOptionAndTriggersNavigation() {
        var openedQr = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                SettingsScreen(
                    adminAccessState = AdminAccessState.SignedOut,
                    onBack = {},
                    onOpenAbout = {},
                    onOpenAdminDashboard = {},
                    onOpenQrCode = { openedQr = true }
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_about_item"))
        composeRule.onNodeWithTag("settings_about_item").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_admin_item"))
        composeRule.onNodeWithTag("settings_admin_item").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_qr_code_item"))
        composeRule.onNodeWithTag("settings_qr_code_item").assertIsDisplayed()
        composeRule.onNodeWithText("QR Code").assertIsDisplayed()
        composeRule.onNodeWithText("காதல் திருக்குறளை மற்றவர்களுடன் பகிருங்கள்.").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_qr_code_item").performClick()
        assertTrue(openedQr)
    }

    @Test
    fun qrCodeScreen_emptyStateDoesNotRenderFakeQr() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                QrCodeScreen(
                    uiState = QrCodeUiState(),
                    onBack = {},
                    onUrlInputChange = {},
                    onSaveAndGenerate = {},
                    onRegenerate = { false }
                )
            }
        }

        composeRule.onNodeWithText("காதல் திருக்குறள்", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("கோவிந்தராஜ் – தர்மபுரி, தமிழ்நாடு", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("qr_screen_list").performScrollToNode(hasTestTag("qr_empty_state_card"))
        composeRule.onNodeWithTag("qr_empty_state_card").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("example.org", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
    fun qrCodeScreen_generatedStateShowsActionsAndCompatibilityNote() {
        val url = "https://example.org/kaadhal-thirukkural/"
        val bitmap = QrCodeGenerator.generateQrBitmap(url, sizePx = 512).getOrThrow()

        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                QrCodeScreen(
                    uiState = QrCodeUiState(
                        urlInput = url,
                        savedUrl = url,
                        qrBitmap = bitmap,
                        generationCount = 1
                    ),
                    onBack = {},
                    onUrlInputChange = {},
                    onSaveAndGenerate = {},
                    onRegenerate = { true }
                )
            }
        }

        val listNode = composeRule.onNodeWithTag("qr_screen_list")
        listNode.performScrollToNode(hasTestTag("qr_preview_card"))
        composeRule.onNodeWithTag("qr_code_image").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_active_url_text").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_share_image_button").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_copy_link_button").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_share_text_button").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_save_image_button").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_regenerate_button").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("qr_compatibility_note"))
        composeRule.onNodeWithTag("qr_compatibility_note").assertIsDisplayed()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun qrCodeViewModel_blocksInvalidAndPersistsValidUrls() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = FakeQrCodeRepository(context)
        val viewModel = QrCodeViewModel(repo)
        shadowOf(Looper.getMainLooper()).idle()

        // Blank input blocked
        viewModel.saveAndGenerateQr()
        assertEquals(QrErrorType.EMPTY_URL, viewModel.uiState.value.errorType)
        assertNull(viewModel.uiState.value.qrBitmap)

        // Non-HTTPS blocked
        viewModel.onUrlInputChange("http://example.org")
        viewModel.saveAndGenerateQr()
        assertEquals(QrErrorType.INVALID_SCHEME, viewModel.uiState.value.errorType)
        assertNull(viewModel.uiState.value.qrBitmap)

        // Valid HTTPS succeeds (pump main looper while Dispatchers.Default finishes encoding)
        val validUrl = "https://example.org/kaadhal-thirukkural/"
        viewModel.onUrlInputChange(validUrl)
        viewModel.saveAndGenerateQr()
        advanceUntilIdle()

        val deadline = System.currentTimeMillis() + 5000L
        while (viewModel.uiState.value.qrBitmap == null && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        assertNull(viewModel.uiState.value.errorType)
        assertEquals(validUrl, repo.lastSaved)
        assertNotNull(viewModel.uiState.value.qrBitmap)
    }
}
