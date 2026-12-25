package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.analytics.AdminAccessState
import com.example.analytics.FirstOpenTimestampFormatter
import com.example.data.PreferencesRepository
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirstOpenTimestampRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun utcEpoch(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, day, hour, minute, 0)
        }.timeInMillis
    }

    @Test
    fun formatter_convertsUtcToIstIncludingMidnightDateRollover() {
        // 2026-12-24 19:05 UTC == 2026-12-25 00:35 AM IST
        val epochNextDayIst = utcEpoch(2026, Calendar.DECEMBER, 24, 19, 5)
        val formattedRollover = FirstOpenTimestampFormatter.format(epochNextDayIst)
        assertTrue(formattedRollover.isAvailable)
        assertEquals("First Opened: 25-12-2026", formattedRollover.dateLine)
        assertEquals("Time: 12:35 AM IST", formattedRollover.timeLine)

        // 2026-12-24 16:00 UTC == 2026-12-24 09:30 PM IST
        val epochEveningIst = utcEpoch(2026, Calendar.DECEMBER, 24, 16, 0)
        val formattedEvening = FirstOpenTimestampFormatter.format(epochEveningIst)
        assertTrue(formattedEvening.isAvailable)
        assertEquals("First Opened: 24-12-2026", formattedEvening.dateLine)
        assertEquals("Time: 09:30 PM IST", formattedEvening.timeLine)
    }

    @Test
    fun formatter_reportsNotAvailableWhenMissingOrInvalid() {
        val nullResult = FirstOpenTimestampFormatter.format(null)
        assertFalse(nullResult.isAvailable)
        assertEquals("First Open Date: Not Available", nullResult.dateLine)
        assertNull(nullResult.timeLine)

        val zeroResult = FirstOpenTimestampFormatter.format(0L)
        assertFalse(zeroResult.isAvailable)
        assertEquals("First Open Date: Not Available", zeroResult.dateLine)
        assertNull(zeroResult.timeLine)

        val negativeResult = FirstOpenTimestampFormatter.format(-1000L)
        assertFalse(negativeResult.isAvailable)
        assertEquals("First Open Date: Not Available", negativeResult.dateLine)
        assertNull(negativeResult.timeLine)
    }

    @Test
    fun preferencesRepository_recordsOnceAndNeverOverwritesOnSubsequentLaunches() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        val firstLaunchMs = utcEpoch(2026, Calendar.DECEMBER, 24, 10, 0)
        val secondLaunchMs = utcEpoch(2026, Calendar.DECEMBER, 29, 22, 15)
        val serverLateMs = utcEpoch(2026, Calendar.DECEMBER, 30, 5, 0)

        val recordedFirst = repo.recordOrGetFirstOpenTimestampMs(firstLaunchMs)
        val recordedSecond = repo.recordOrGetFirstOpenTimestampMs(secondLaunchMs)
        val afterServerAttempt = repo.saveServerFirstOpenTimestampIfMissing(serverLateMs)
        val persisted = repo.firstOpenTimestampMs.first()

        assertEquals(firstLaunchMs, recordedFirst)
        assertEquals(firstLaunchMs, recordedSecond)
        assertEquals(firstLaunchMs, afterServerAttempt)
        assertEquals(firstLaunchMs, persisted)
    }

    @Test
    fun preferencesRepository_doesNotFabricateTimestampForLegacyInstall() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        val nowMs = utcEpoch(2026, Calendar.DECEMBER, 24, 10, 0)
        val existingMs = utcEpoch(2026, Calendar.DECEMBER, 20, 4, 15)

        // Legacy install with no saved epoch timestamp must return null instead of inventing nowMs
        assertNull(
            repo.resolveFirstOpenTimestampMs(
                existingMs = null,
                hasLegacyInstallState = true,
                nowMs = nowMs
            )
        )
        // Fresh install with no legacy state records nowMs once
        assertEquals(
            nowMs,
            repo.resolveFirstOpenTimestampMs(
                existingMs = null,
                hasLegacyInstallState = false,
                nowMs = nowMs
            )
        )
        // Existing timestamp is always preserved unchanged even if legacy flags are present
        assertEquals(
            existingMs,
            repo.resolveFirstOpenTimestampMs(
                existingMs = existingMs,
                hasLegacyInstallState = true,
                nowMs = nowMs
            )
        )
        // Invalid clock returns null rather than persisting a bad timestamp
        assertNull(
            repo.resolveFirstOpenTimestampMs(
                existingMs = null,
                hasLegacyInstallState = false,
                nowMs = 0L
            )
        )
    }

    @Test
    fun settingsScreen_displaysFormattedFirstOpenBelowCreatorAttribution() {
        val epochMs = utcEpoch(2026, Calendar.DECEMBER, 24, 16, 0) // 24-12-2026, 09:30 PM IST
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                SettingsScreen(
                    adminAccessState = AdminAccessState.SignedOut,
                    onBack = {},
                    onOpenAbout = {},
                    onOpenAdminDashboard = {},
                    firstOpenTimestampMs = epochMs
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_creator_card"))
        composeRule.waitForIdle()

        val creatorBounds = composeRule.onNodeWithText("தர்மபுரி, தமிழ்நாடு, இந்தியா", substring = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val dateBounds = composeRule.onNodeWithTag("first_open_date_text")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val timeBounds = composeRule.onNodeWithTag("first_open_time_text")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        composeRule.onNodeWithText("First Opened: 24-12-2026").assertIsDisplayed()
        composeRule.onNodeWithText("Time: 09:30 PM IST").assertIsDisplayed()
        assertTrue(dateBounds.top >= creatorBounds.bottom)
        assertTrue(timeBounds.top >= dateBounds.bottom)
    }

    @Test
    fun settingsScreen_displaysNotAvailableWhenTimestampMissing() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                SettingsScreen(
                    adminAccessState = AdminAccessState.SignedOut,
                    onBack = {},
                    onOpenAbout = {},
                    onOpenAdminDashboard = {},
                    firstOpenTimestampMs = null
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_creator_card"))
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("first_open_unavailable_text").assertIsDisplayed()
        composeRule.onNodeWithText("First Open Date: Not Available").assertIsDisplayed()
    }
}
