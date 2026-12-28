package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.aistudio.kaadhalolai.tvmkqz.features.launch.GRAND_LAUNCH_DURATION_MS
import com.aistudio.kaadhalolai.tvmkqz.features.launch.GrandLaunchScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-port-xxhdpi")
class GrandLaunchScreenRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun grandLaunchScreen_rendersHeaderShowcaseQuoteAndButtons() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                GrandLaunchScreen(onConfirm = {})
            }
        }

        // Verify midway through the 5.5s opening animation all elements are laid out
        composeRule.mainClock.advanceTimeBy(GRAND_LAUNCH_DURATION_MS.toLong() / 2)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("grand_launch_title").assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_subtitle").assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_showcase").assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_panel_2").assertIsSelected()
        composeRule.onNodeWithTag("grand_launch_quote_card").assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_confirm_button").assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_start_button").assertIsDisplayed()
    }

    @Test
    fun grandLaunchScreen_autoNavigatesOnceAfterFivePointFiveSeconds() {
        var confirmCalls = 0
        var confirmedIndex = -1
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                GrandLaunchScreen(
                    onConfirm = {
                        confirmCalls++
                        confirmedIndex = it
                    }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(GRAND_LAUNCH_DURATION_MS.toLong() - 200L)
        composeRule.waitForIdle()
        assertEquals(0, confirmCalls)

        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        assertEquals(1, confirmCalls)
        assertEquals(2, confirmedIndex)

        // Ensure it never fires a second time
        composeRule.mainClock.advanceTimeBy(2000L)
        composeRule.waitForIdle()
        assertEquals(1, confirmCalls)
    }

    @Test
    fun grandLaunchScreen_panelSelectionAndEarlyConfirmDoesNotDoubleNavigate() {
        var confirmCalls = 0
        var confirmedIndex = -1
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                GrandLaunchScreen(
                    onConfirm = {
                        confirmCalls++
                        confirmedIndex = it
                    }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(1500L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("grand_launch_panel_0").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("grand_launch_panel_0").assertIsSelected()

        composeRule.onNodeWithTag("grand_launch_confirm_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        assertEquals(1, confirmCalls)
        assertEquals(0, confirmedIndex)

        composeRule.mainClock.advanceTimeBy(GRAND_LAUNCH_DURATION_MS.toLong() + 500L)
        composeRule.waitForIdle()
        assertEquals(1, confirmCalls)
    }

    @Test
    fun grandLaunchScreen_secondaryStartButtonConfirmsCurrentSelection() {
        var confirmedIndex = -1
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                GrandLaunchScreen(onConfirm = { confirmedIndex = it })
            }
        }

        composeRule.mainClock.advanceTimeBy(1500L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("grand_launch_panel_4").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("grand_launch_start_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        assertEquals(4, confirmedIndex)
    }
}
