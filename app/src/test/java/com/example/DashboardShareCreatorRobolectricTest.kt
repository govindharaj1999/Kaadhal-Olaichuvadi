package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.KuralSeedData
import com.example.share.KuralImageSharer
import com.example.share.KuralShareTemplate
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KuralReaderScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DashboardShareCreatorRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val sampleDailyKural = KuralEntity(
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
        explanation = "உண்மையான அன்பு வாழ்க்கைக்கு ஒளியூட்டுகிறது."
    )

    @Test
    fun `normal dashboard hides creator name`() {
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                HomeScreen(
                    activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                    collectionCounts = mapOf("original_kaadhal" to 1330, "thiruvalluvar" to 1330),
                    dailyKural = sampleDailyKural,
                    sectionCounts = mapOf(KuralSection.ORIG_KAADHAL.id to 133),
                    onSelectCollection = {},
                    onOpenSection = {},
                    onOpenKural = { _, _ -> },
                    onToggleFavourite = {},
                    onShareDailyImage = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        val matches = composeTestRule
            .onAllNodesWithText("சு.கோவிந்தராஜன்", substring = true)
            .fetchSemanticsNodes()
        assertTrue("Creator name must NOT appear on normal Dashboard", matches.isEmpty())
    }

    @Test
    fun `reader screen hides creator name`() {
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                KuralReaderScreen(
                    collection = KuralCollection.ORIGINAL_KAADHAL,
                    kural = sampleDailyKural,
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
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("kural_line_1").assertIsDisplayed()
        val matches = composeTestRule
            .onAllNodesWithText("சு.கோவிந்தராஜன்", substring = true)
            .fetchSemanticsNodes()
        assertTrue("Creator name must NOT appear on KuralReaderScreen", matches.isEmpty())
    }

    @Test
    fun `unified share template includes official creator attribution for all shares`() {
        val templateText = KuralShareTemplate.buildShareText(context, sampleDailyKural)
        val dashboardCaption = KuralImageSharer.buildShareCaption(
            context = context,
            kural = sampleDailyKural,
            isDashboardShare = true
        )
        val kuralCaption = KuralImageSharer.buildShareCaption(
            context = context,
            kural = sampleDailyKural,
            isDashboardShare = false
        )

        assertEquals(templateText, dashboardCaption)
        assertEquals(templateText, kuralCaption)

        val lines = templateText.lines()
        assertEquals("காதல் திருக்குறள்", lines[0])
        assertEquals("சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா", lines[1])
        assertTrue(templateText.contains("சு. கோவிந்தராஜன்"))
        assertTrue(templateText.contains("Govindharaj"))
        assertTrue(templateText.contains("தர்மபுரி, தமிழ்நாடு, இந்தியா"))
        assertTrue(templateText.contains("குறள் எண்: 1"))
        assertTrue(templateText.contains(sampleDailyKural.line1))
        assertTrue(templateText.contains(sampleDailyKural.line2))
        assertTrue(templateText.contains("பொருள்: ${sampleDailyKural.meaning}"))
        assertFalse(templateText.contains("மூல ஆசிரியர்: திருவள்ளுவர்"))

        val classicalKural = sampleDailyKural.copy(
            uid = "thiruvalluvar_1",
            collectionId = KuralCollection.THIRUVALLUVAR.id,
            sectionId = KuralSection.TV_ARATHUPPAL.id
        )
        val classicalCaption = KuralShareTemplate.buildShareText(context, classicalKural)
        assertTrue(classicalCaption.contains("மூல ஆசிரியர்: திருவள்ளுவர்"))
        assertTrue(classicalCaption.contains("சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா"))
        assertTrue(classicalCaption.contains("பொருள்: ${classicalKural.meaning}"))
    }

    @Test
    fun `dashboard and individual share bitmaps use the same unified header`() {
        val dashboardBitmap = KuralImageSharer.renderKuralScrollBitmap(
            context = context,
            kural = sampleDailyKural,
            isDashboardShare = true
        )
        val kuralBitmap = KuralImageSharer.renderKuralScrollBitmap(
            context = context,
            kural = sampleDailyKural,
            isDashboardShare = false
        )
        try {
            assertEquals(1080, dashboardBitmap.width)
            assertEquals(1350, dashboardBitmap.height)
            assertEquals(1080, kuralBitmap.width)
            assertEquals(1350, kuralBitmap.height)

            var headerDifferences = 0
            for (y in 100..330 step 2) {
                for (x in 80..1000 step 4) {
                    if (dashboardBitmap.getPixel(x, y) != kuralBitmap.getPixel(x, y)) {
                        headerDifferences++
                    }
                }
            }
            assertEquals(
                "Dashboard and individual Kural shares must render the identical unified header",
                0,
                headerDifferences
            )
        } finally {
            dashboardBitmap.recycle()
            kuralBitmap.recycle()
        }
    }

    @Test
    fun `both 1330 datasets parse cleanly after attribution metadata update`() {
        val originalKurals = KuralSeedData.loadOriginalKaadhalFromAssets(context)
        val classicalKurals = KuralSeedData.loadThiruvalluvarFromAssets(context)
        assertEquals(1330, originalKurals.size)
        assertEquals(1330, classicalKurals.size)
    }
}
