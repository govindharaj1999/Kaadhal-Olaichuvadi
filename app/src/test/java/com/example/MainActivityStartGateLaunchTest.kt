package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-port-xxhdpi")
class MainActivityStartGateLaunchTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_coldLaunchShowsStartGate_andNeverAutoAdvancesToHome() {
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(15_000L)
        rule.waitForIdle()

        // Must STILL be on KaadhalAppWithStartGate (NOT HomeScreen!)
        rule.onNodeWithTag("start_gate_screen").assertIsDisplayed()
        rule.onNodeWithTag("start_gate_portrait_frame").assertIsDisplayed()
        rule.onNodeWithTag("start_gate_button").assertIsDisplayed()
        rule.onNodeWithTag("start_gate_bottom_nav").assertIsDisplayed()

        // Tapping Output opens Tamil Calendar & Birthday screen
        rule.onNodeWithTag("start_gate_calendar_button").performClick()
        rule.mainClock.advanceTimeBy(500L)
        rule.waitForIdle()
        rule.onNodeWithTag("calendar_birthday_list").assertIsDisplayed()

        // Back returns to Start Gate
        rule.onNodeWithTag("calendar_back_button").performClick()
        rule.mainClock.advanceTimeBy(500L)
        rule.waitForIdle()
        rule.onNodeWithTag("start_gate_screen").assertIsDisplayed()

        // Tapping START enters original HomeScreen
        rule.onNodeWithTag("start_gate_button").performClick()
        rule.mainClock.advanceTimeBy(500L)
        rule.waitForIdle()
        rule.onNodeWithTag("nav_home").assertIsDisplayed()
    }
}
