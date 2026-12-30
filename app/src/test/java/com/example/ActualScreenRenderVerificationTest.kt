package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.aistudio.kaadhalolai.tvmkqz.features.birthdays.BirthdayEntry
import com.aistudio.kaadhalolai.tvmkqz.features.calendar.TamilCalendarAndBirthdayScreen
import com.aistudio.kaadhalolai.tvmkqz.features.calendar.TamilCalendarRepository
import com.aistudio.kaadhalolai.tvmkqz.features.welcome.KaadhalAppWithStartGate
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.ui.i18n.ProvideAppLanguage
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-port-xxhdpi")
class ActualScreenRenderVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun outDir(): File {
        val candidates = listOf(File("../exports/screenshots"), File("exports/screenshots"))
        val dir = candidates.firstOrNull { it.parentFile?.exists() == true } ?: File("build/screenshots")
        dir.mkdirs()
        return dir
    }

    private fun saveViewScreenshot(view: View?, name: String): Bitmap {
        assertNotNull("Root View must not be null", view)
        val v = view!!
        val w = v.width.coerceAtLeast(1080)
        val h = v.height.coerceAtLeast(2400)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        v.draw(canvas)
        val outFile = File(outDir(), name)
        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        println("SAVED_SCREENSHOT: ${outFile.absolutePath} (${bmp.width}x${bmp.height})")
        return bmp
    }

    @Test
    fun renderAndVerifyWelcomeScreen_withRealFivePanelPortrait() {
        var homeClicks = 0
        var calendarClicks = 0
        var audioClicks = 0
        var rootView: View? = null

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            rootView = LocalView.current
            KaadhalOlaichuvadiTheme {
                KaadhalAppWithStartGate(
                    onStartClicked = { homeClicks++ },
                    onPlayWelcomeAudio = { audioClicks++ },
                    onOpenCalendar = { calendarClicks++ },
                    todayBirthdaysCount = 1
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(2_000L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("start_gate_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("start_gate_audio_card").assertIsDisplayed()
        composeRule.onNodeWithTag("start_gate_portrait_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("start_gate_quote_card").assertIsDisplayed()
        composeRule.onNodeWithTag("start_gate_button").assertIsDisplayed()
        composeRule.onNodeWithTag("start_gate_bottom_nav").assertIsDisplayed()
        composeRule.onNodeWithTag("start_gate_tab_home").assertIsDisplayed()
        composeRule.onNodeWithTag("start_gate_tab_couplets").assertIsDisplayed()
        composeRule.onNodeWithTag("start_gate_calendar_button").assertIsDisplayed()
        composeRule.onNodeWithTag("start_gate_tab_settings").assertIsDisplayed()

        // Capture real rendered Compose screenshot via Robolectric NATIVE Skia Canvas
        val bmp = saveViewScreenshot(rootView, "01_welcome_start_gate.png")
        assertTrue(bmp.width > 300 && bmp.height > 600)

        // Verify portrait band pixels across all 5 vertical panels (must NOT be flat solid boxes!)
        val frameNode = composeRule.onNodeWithTag("start_gate_portrait_frame").fetchSemanticsNode()
        val bounds = frameNode.boundsInRoot
        val bandTop = bounds.top.toInt().coerceIn(0, bmp.height - 1)
        val bandBottom = bounds.bottom.toInt().coerceIn(bandTop + 1, bmp.height)
        val frameWidth = (bounds.right - bounds.left).toInt().coerceAtLeast(100)
        val panelWidth = frameWidth / 5
        for (panel in 0 until 5) {
            val uniqueColors = HashSet<Int>()
            val xStart = (bounds.left.toInt() + panel * panelWidth + 6).coerceIn(0, bmp.width - 1)
            val xEnd = (bounds.left.toInt() + (panel + 1) * panelWidth - 6).coerceIn(xStart + 1, bmp.width)
            for (y in bandTop until bandBottom step 6) {
                for (x in xStart until xEnd step 6) {
                    uniqueColors.add(bmp.getPixel(x, y))
                }
            }
            println("PANEL_${panel + 1}_UNIQUE_COLORS=${uniqueColors.size}")
            assertTrue(
                "Panel ${panel + 1} looks flat/empty (uniqueColors=${uniqueColors.size})",
                uniqueColors.size > 40
            )
        }

        // Verify audio callback on mount + click toggle
        assertTrue(audioClicks >= 1)
        composeRule.onNodeWithTag("start_gate_audio_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.waitForIdle()
        assertTrue(audioClicks >= 2)

        // Verify Output tab opens Tamil calendar & birthday screen
        composeRule.onNodeWithTag("start_gate_calendar_button").performClick()
        assertEquals(1, calendarClicks)

        // Verify START enters main app (never auto-advanced earlier)
        assertEquals(0, homeClicks)
        composeRule.onNodeWithTag("start_gate_button").performClick()
        assertEquals(1, homeClicks)
    }

    @Test
    fun renderOriginalHomeScreen() {
        var rootView: View? = null
        val sampleKural = KuralEntity(
            uid = "original_kaadhal_1",
            collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
            kuralNumber = 1,
            sectionId = "orig_kaadhal",
            paalName = "காதல்",
            chapterNumber = 1,
            chapterName = "காதல் அறிமுகம்",
            line1 = "அன்பிலார் எல்லாம் தமக்குரியர் அன்புடையார்",
            line2 = "என்பும் உரியர் பிறர்க்கு.",
            meaning = "அன்பு இல்லாதவர் எல்லாப் பொருளையும் தமக்கே உரிமையாகக் கருதுவர்; அன்புடையவர் தம் உடம்பையும் பிறர்க்கே உரிமையாக்குவர்.",
            explanation = "உண்மையான அன்பு தன்னலத்தைக் கடந்தது."
        )
        composeRule.setContent {
            rootView = LocalView.current
            ProvideAppLanguage(language = AppLanguage.TAMIL) {
                KaadhalOlaichuvadiTheme {
                    HomeScreen(
                        activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                        collectionCounts = mapOf(
                            KuralCollection.ORIGINAL_KAADHAL.id to 1330,
                            KuralCollection.THIRUVALLUVAR.id to 1330
                        ),
                        dailyKural = sampleKural,
                        sectionCounts = mapOf("orig_kaadhal" to 1330),
                        onSelectCollection = {},
                        onOpenSection = {},
                        onOpenKural = { _, _ -> },
                        onToggleFavourite = {},
                        onShareDailyImage = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        saveViewScreenshot(rootView, "02_home_screen.png")
    }

    @Test
    fun renderCalendarAndBirthdayScreen() {
        var rootView: View? = null
        composeRule.setContent {
            rootView = LocalView.current
            KaadhalOlaichuvadiTheme {
                TamilCalendarAndBirthdayScreen(
                    calendarDay = TamilCalendarRepository.sampleDay20270101(),
                    allBirthdays = listOf(
                        BirthdayEntry(
                            id = "sample1",
                            name = "அருண்",
                            dateDdMm = "29-12",
                            wishMessage = "இனிய பிறந்தநாள் நல்வாழ்த்துகள்!",
                            dobFull = "29-12-1998"
                        )
                    ),
                    isAuthorizedAdmin = false,
                    overrideTodayDdMm = "29-12",
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        saveViewScreenshot(rootView, "03_calendar_birthday_screen.png")
    }
}
