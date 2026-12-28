package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.screens.GrandLaunchScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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

        // Advance past the 4.5s opening fade/scale animation
        composeRule.mainClock.advanceTimeBy(4600)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("grand_launch_title").assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_subtitle").assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_showcase").assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_panel_2").assertIsSelected()
        composeRule.onNodeWithTag("grand_launch_quote_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_confirm_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("grand_launch_start_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun grandLaunchScreen_panelSelectionUpdatesConfirmedIndex() {
        var confirmedIndex = -1
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                GrandLaunchScreen(onConfirm = { confirmedIndex = it })
            }
        }

        composeRule.mainClock.advanceTimeBy(4600)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("grand_launch_panel_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("grand_launch_panel_0").assertIsSelected()

        composeRule.onNodeWithTag("grand_launch_confirm_button").performScrollTo().performClick()
        assertEquals(0, confirmedIndex)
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

        composeRule.mainClock.advanceTimeBy(4600)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("grand_launch_panel_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("grand_launch_start_button").performScrollTo().performClick()
        assertEquals(4, confirmedIndex)
    }
}
