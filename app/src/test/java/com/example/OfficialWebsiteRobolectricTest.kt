package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.KuralCollection
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OFFICIAL_WEBSITE_URL
import com.example.ui.screens.WebsiteNavigationDecision
import com.example.ui.screens.classifyWebsiteUrl
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfficialWebsiteRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun classifyWebsiteUrl_allowsOfficialHttpsAndSafelyRoutesOrBlocksOthers() {
        assertEquals(
            "https://ancient-mountain-5bb4.govindharaj716.workers.dev/",
            OFFICIAL_WEBSITE_URL
        )
        assertEquals(
            WebsiteNavigationDecision.LOAD_IN_WEBVIEW,
            classifyWebsiteUrl(OFFICIAL_WEBSITE_URL)
        )
        assertEquals(
            WebsiteNavigationDecision.LOAD_IN_WEBVIEW,
            classifyWebsiteUrl("${OFFICIAL_WEBSITE_URL}#verse/thiruvalluvar/1")
        )
        assertEquals(
            WebsiteNavigationDecision.OPEN_EXTERNAL_BROWSER,
            classifyWebsiteUrl("https://github.com/govindharaj1999/Kaadhal-Olaichuvadi")
        )
        assertEquals(
            WebsiteNavigationDecision.OPEN_EXTERNAL_BROWSER,
            classifyWebsiteUrl("https://ancient-mountain-5bb4.govindharaj716.workers.dev.evil.example/")
        )
        assertEquals(
            WebsiteNavigationDecision.OPEN_EXTERNAL_BROWSER,
            classifyWebsiteUrl("http://ancient-mountain-5bb4.govindharaj716.workers.dev/")
        )
        assertEquals(
            WebsiteNavigationDecision.OPEN_EXTERNAL_BROWSER,
            classifyWebsiteUrl("https://other-worker.example.workers.dev/")
        )
        assertEquals(WebsiteNavigationDecision.BLOCK, classifyWebsiteUrl("javascript:alert(1)"))
        assertEquals(WebsiteNavigationDecision.BLOCK, classifyWebsiteUrl("file:///etc/passwd"))
        assertEquals(WebsiteNavigationDecision.BLOCK, classifyWebsiteUrl("content://com.example/data"))
        assertEquals(WebsiteNavigationDecision.BLOCK, classifyWebsiteUrl("intent://scan/#Intent;end"))
        assertEquals(WebsiteNavigationDecision.BLOCK, classifyWebsiteUrl("data:text/html,<h1>x</h1>"))
    }

    @Test
    fun homeScreen_displaysReadOnlineCardAndTriggersCallback() {
        var openedWebsite = false
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                HomeScreen(
                    activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                    collectionCounts = mapOf(
                        KuralCollection.ORIGINAL_KAADHAL.id to 1330,
                        KuralCollection.THIRUVALLUVAR.id to 1330
                    ),
                    dailyKural = null,
                    sectionCounts = emptyMap(),
                    onSelectCollection = {},
                    onOpenSection = {},
                    onOpenKural = { _, _ -> },
                    onToggleFavourite = {},
                    onShareDailyImage = {},
                    onOpenWebsite = { openedWebsite = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("home_read_online_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("காதல் திருக்குறள் — முழு இணையதளம்").assertIsDisplayed()
        composeTestRule.onNodeWithText("நேரடி இணையதளத்தை செயலியிலேயே திறக்கவும்").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_read_online_card").performClick()
        assertTrue(openedWebsite)
    }

    @Test
    fun aboutScreen_displaysCreatorAndOfficialWebsiteAttribution() {
        var openedWebsite = false
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                AboutScreen(
                    onBack = {},
                    onOpenWebsite = { openedWebsite = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("about_official_website_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(OFFICIAL_WEBSITE_URL).assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_official_website_row").performClick()
        assertTrue(openedWebsite)
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("about_credits_card"))
        composeTestRule.onNodeWithTag("about_credits_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("© காதல் திருக்குறள் — சு. கோவிந்தராஜன் (Govindharaj).").assertIsDisplayed()
    }
}
