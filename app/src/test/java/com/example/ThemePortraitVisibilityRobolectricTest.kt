package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppThemeMode
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.ui.components.PORTRAIT_BACKDROP_ALPHA
import com.example.ui.components.portraitBackdropBlendMode
import com.example.ui.screens.KuralReaderScreen
import com.example.ui.theme.DarkPalmBg
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import com.example.ui.theme.ModernParchmentBg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemePortraitVisibilityRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleKaadhal = KuralEntity(
        uid = "original_kaadhal_1",
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        kuralNumber = 1,
        sectionId = KuralSection.ORIG_KAADHAL.id,
        paalName = "காதல்",
        chapterNumber = 1,
        chapterName = "முதல் சந்திப்பு",
        line1 = "அன்பின் ஒளியால் அகமது மலரும்",
        line2 = "இன்பக் கனவாய் இணைந்திடும் உயிரே",
        meaning = "அன்பு மனதை மலரச் செய்கிறது.",
        explanation = "உண்மையான அன்பு வாழ்க்கைக்கு ஒளியூட்டுகிறது.",
        realLifeExample = "நம்பிக்கையோடு வாழும் உறவு.",
        lifeLesson = "அன்பைப் போற்றுங்கள்."
    )

    private val sampleThiruvalluvar = KuralEntity(
        uid = "thiruvalluvar_1",
        collectionId = KuralCollection.THIRUVALLUVAR.id,
        kuralNumber = 1,
        sectionId = KuralSection.TV_ARATHUPPAL.id,
        paalName = "அறத்துப்பால்",
        chapterNumber = 1,
        chapterName = "கடவுள் வாழ்த்து",
        line1 = "அகர முதல எழுத்தெல்லாம் ஆதி",
        line2 = "பகவன் முதற்றே உலகு.",
        meaning = "எழுத்துக்கள் எல்லாம் அகரத்தை அடிப்படையாகக் கொண்டவை.",
        explanation = "அகரத்தை முதலாகக் கொண்ட எழுத்துக்கள் போல் உலகம் இறைவனை முதலாகக் கொண்டது.",
        realLifeExample = "",
        lifeLesson = ""
    )

    @Test
    fun `portraitBackdropBlendMode preserves Multiply on light and uses SrcOver on dark themes`() {
        assertEquals(BlendMode.Multiply, portraitBackdropBlendMode(ModernParchmentBg))
        assertEquals(BlendMode.Multiply, portraitBackdropBlendMode(Color.White))
        assertEquals(BlendMode.SrcOver, portraitBackdropBlendMode(Color(0xFF242424))) // Medium Black
        assertEquals(BlendMode.SrcOver, portraitBackdropBlendMode(DarkPalmBg))        // Dark Theme
        assertEquals(BlendMode.SrcOver, portraitBackdropBlendMode(Color.Black))       // Pure Black
    }

    @Test
    fun `exact portrait preserves brightness contrast and warm color across light medium-black and dark backgrounds`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val portrait = BitmapFactory.decodeResource(context.resources, R.drawable.permanent_love_portrait)
        assertNotNull("Expected permanent_love_portrait drawable to decode", portrait)
        portrait!!

        val alphaByte = (PORTRAIT_BACKDROP_ALPHA * 255f).roundToInt()
        val tilakX = (portrait.width * 560f / 1200f).roundToInt()
        val tilakY = (portrait.height * 340f / 1131f).roundToInt()
        val bgCornerX = 10
        val bgCornerY = 10

        val backgrounds = listOf(
            "white_theme" to ModernParchmentBg,
            "medium_black" to Color(0xFF242424),
            "dark_theme" to DarkPalmBg,
            "pure_black" to Color.Black
        )

        val tilakSample = android.graphics.Color.valueOf(portrait.getPixel(tilakX, tilakY))
        assertTrue(
            "Original portrait tilak sample should be warm crimson (R>G && R>B)",
            tilakSample.red() > tilakSample.green() && tilakSample.red() > tilakSample.blue()
        )

        for ((label, composeBg) in backgrounds) {
            val mode = portraitBackdropBlendMode(composeBg)
            val target = Bitmap.createBitmap(portrait.width, portrait.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(target)
            val bgArgb = android.graphics.Color.argb(
                255,
                (composeBg.red * 255f).roundToInt(),
                (composeBg.green * 255f).roundToInt(),
                (composeBg.blue * 255f).roundToInt()
            )
            canvas.drawColor(bgArgb)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = alphaByte
                if (mode == BlendMode.Multiply) {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                }
            }
            canvas.drawBitmap(portrait, 0f, 0f, paint)

            // Verify contrast between light corner and darkest sketch pixel remains strong
            val cornerPx = target.getPixel(bgCornerX, bgCornerY)
            val cornerLum = luminance255(cornerPx)
            var minLum = 255.0
            for (y in 0 until target.height step 16) {
                for (x in 0 until target.width step 16) {
                    val l = luminance255(target.getPixel(x, y))
                    if (l < minLum) minLum = l
                }
            }
            val dynamicRange = cornerLum - minLum
            assertTrue(
                "Expected visible portrait dynamic range >= 85 in $label, got $dynamicRange",
                dynamicRange >= 85.0
            )

            // Verify crimson tilak stays colorful (not black, not grayscale)
            val tilakOut = target.getPixel(tilakX, tilakY)
            val r = android.graphics.Color.red(tilakOut)
            val g = android.graphics.Color.green(tilakOut)
            val b = android.graphics.Color.blue(tilakOut)
            assertTrue(
                "Expected warm color preserved on tilak in $label, got rgb=($r,$g,$b)",
                r > g && r > b && (r - g) >= 15
            )
            target.recycle()
        }
        portrait.recycle()
    }

    @Test
    fun `thiruvalluvar portrait preserves contrast across light medium-black and dark backgrounds`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val portrait = BitmapFactory.decodeResource(context.resources, R.drawable.img_thiruvalluvar_portrait)
        assertNotNull("Expected img_thiruvalluvar_portrait drawable to decode", portrait)
        portrait!!

        val alphaByte = (PORTRAIT_BACKDROP_ALPHA * 255f).roundToInt()
        val backgrounds = listOf(
            "white_theme" to ModernParchmentBg,
            "medium_black" to Color(0xFF242424),
            "dark_theme" to DarkPalmBg,
            "pure_black" to Color.Black
        )

        for ((label, composeBg) in backgrounds) {
            val mode = portraitBackdropBlendMode(composeBg)
            val target = Bitmap.createBitmap(portrait.width, portrait.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(target)
            canvas.drawColor(
                android.graphics.Color.argb(
                    255,
                    (composeBg.red * 255f).roundToInt(),
                    (composeBg.green * 255f).roundToInt(),
                    (composeBg.blue * 255f).roundToInt()
                )
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = alphaByte
                if (mode == BlendMode.Multiply) {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                }
            }
            canvas.drawBitmap(portrait, 0f, 0f, paint)

            var maxLum = 0.0
            var minLum = 255.0
            for (y in 0 until target.height step 16) {
                for (x in 0 until target.width step 16) {
                    val l = luminance255(target.getPixel(x, y))
                    if (l > maxLum) maxLum = l
                    if (l < minLum) minLum = l
                }
            }
            val dynamicRange = maxLum - minLum
            assertTrue(
                "Expected visible Thiruvalluvar portrait dynamic range >= 85 in $label, got $dynamicRange",
                dynamicRange >= 85.0
            )
            target.recycle()
        }
        portrait.recycle()
    }

    @Test
    fun `reader keeps portrait backdrop and text displayed across theme switching`() {
        val themeState = mutableStateOf(AppThemeMode.LIGHT)
        val collectionState = mutableStateOf(KuralCollection.ORIGINAL_KAADHAL)

        composeTestRule.setContent {
            val collection = collectionState.value
            val kural = if (collection == KuralCollection.ORIGINAL_KAADHAL) {
                sampleKaadhal
            } else {
                sampleThiruvalluvar
            }
            KaadhalOlaichuvadiTheme(themeMode = themeState.value) {
                KuralReaderScreen(
                    collection = collection,
                    kural = kural,
                    previousKuralNumber = null,
                    nextKuralNumber = 2,
                    onBack = {},
                    onNavigateToKural = {},
                    onToggleFavourite = {},
                    onShareImage = {},
                    onCopyKural = {},
                    onDeepReflection = {}
                )
            }
        }

        val sequence = listOf(
            AppThemeMode.LIGHT to KuralCollection.ORIGINAL_KAADHAL,
            AppThemeMode.DARK to KuralCollection.ORIGINAL_KAADHAL,
            AppThemeMode.LIGHT to KuralCollection.THIRUVALLUVAR,
            AppThemeMode.DARK to KuralCollection.THIRUVALLUVAR
        )
        for ((mode, collection) in sequence) {
            composeTestRule.runOnIdle {
                themeState.value = mode
                collectionState.value = collection
            }
            composeTestRule.waitForIdle()
            composeTestRule
                .onNodeWithTag("collection_portrait_background_${collection.id}")
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("kural_line_1").assertIsDisplayed()
        }
    }

    private fun luminance255(pixel: Int): Double {
        val r = android.graphics.Color.red(pixel)
        val g = android.graphics.Color.green(pixel)
        val b = android.graphics.Color.blue(pixel)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
}
