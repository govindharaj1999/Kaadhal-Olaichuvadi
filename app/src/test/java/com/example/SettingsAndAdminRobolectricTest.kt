package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.example.analytics.ADMIN_EMAIL
import com.example.analytics.AdminAccessEvaluator
import com.example.analytics.AdminAccessState
import com.example.analytics.AnalyticsInstallRecord
import com.example.analytics.AnalyticsStatsCalculator
import com.example.analytics.InstallChannel
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.ui.AdminDashboardDataState
import com.example.ui.AdminDashboardUiState
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsAndAdminRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleKural() = KuralEntity(
        uid = KuralEntity.makeUid(KuralCollection.ORIGINAL_KAADHAL.id, 1),
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        kuralNumber = 1,
        sectionId = KuralSection.ORIG_KAADHAL.id,
        chapterName = "காதல்",
        line1 = "அன்பின் வழியது உயிர்நிலை அஃதிலார்க்கு",
        line2 = "என்புதோல் போர்த்த உடம்பு",
        meaning = "அன்புதான் உயிரின் அடிப்படை.",
        explanation = "அன்பு நிறைந்த வாழ்வு சிறக்கும்.",
        realLifeExample = "எடுத்துக்காட்டு.",
        lifeLesson = "அன்புடன் வாழ்க.",
        isFavourite = false
    )

    @Test
    fun adminAccessEvaluator_allowsOnlyExactVerifiedAdminEmail() {
        assertEquals(
            AdminAccessState.Authorized(ADMIN_EMAIL),
            AdminAccessEvaluator.evaluate(ADMIN_EMAIL, emailVerified = true)
        )
        assertTrue(
            AdminAccessEvaluator.evaluate(ADMIN_EMAIL, emailVerified = false)
                is AdminAccessState.Unauthorized
        )
        assertTrue(
            AdminAccessEvaluator.evaluate("govindharaj716+alias@gmail.com", emailVerified = true)
                is AdminAccessState.Unauthorized
        )
        assertTrue(
            AdminAccessEvaluator.evaluate("Govindharaj716@gmail.com", emailVerified = true)
                is AdminAccessState.Unauthorized
        )
        assertTrue(
            AdminAccessEvaluator.evaluate(" $ADMIN_EMAIL ", emailVerified = true)
                is AdminAccessState.Unauthorized
        )
        assertTrue(
            AdminAccessEvaluator.evaluate("normal.reader@example.com", emailVerified = true)
                is AdminAccessState.Unauthorized
        )
        assertEquals(
            AdminAccessState.SignedOut,
            AdminAccessEvaluator.evaluate(null, emailVerified = false)
        )
        assertEquals(
            AdminAccessState.SignedOut,
            AdminAccessEvaluator.evaluate("", emailVerified = true)
        )
    }

    @Test
    fun analyticsStatsCalculator_computesRealMetricsWithoutFabricatedHistory() {
        val today = "2026-12-19"
        val records = listOf(
            // New today via shared APK
            AnalyticsInstallRecord(
                userId = "u1",
                installId = "i1",
                installChannel = InstallChannel.DIRECT_SHARED_APK.wireValue,
                appVersion = "1.0",
                firstOpenDate = "2026-12-19",
                lastActiveDate = "2026-12-19",
                activeDates = listOf("2026-12-19"),
                openCount = 1
            ),
            // Returning today via shared APK (installed 5 days ago)
            AnalyticsInstallRecord(
                userId = "u2",
                installId = "i2",
                installChannel = InstallChannel.DIRECT_SHARED_APK.wireValue,
                appVersion = "1.0",
                firstOpenDate = "2026-12-14",
                lastActiveDate = "2026-12-19",
                activeDates = listOf("2026-12-19", "2026-12-14"),
                openCount = 4
            ),
            // Active 20 days ago via Google Play (counted in MAU only)
            AnalyticsInstallRecord(
                userId = "u3",
                installId = "i3",
                installChannel = InstallChannel.GOOGLE_PLAY.wireValue,
                appVersion = "1.0",
                firstOpenDate = "2026-11-01",
                lastActiveDate = "2026-11-29",
                activeDates = listOf("2026-11-29"),
                openCount = 7
            )
        )

        val stats = AnalyticsStatsCalculator.compute(
            records = records,
            historicalSummaries = emptyList(),
            todayUtcDate = today,
            firebaseAnalyticsConfiguredInJson = false
        )

        assertEquals(3, stats.totalRecordedInstalls)
        assertEquals(12L, stats.totalAppOpens)
        assertEquals(2, stats.dau)
        assertEquals(2, stats.wau)
        assertEquals(3, stats.mau)
        assertEquals(1, stats.newUsersToday)
        assertEquals(1, stats.returningUsersToday)
        assertEquals(2, stats.newUsersLast30Days)
        assertEquals(2, stats.returningUsersLast30Days)
        assertEquals(2, stats.channelCounts[InstallChannel.DIRECT_SHARED_APK])
        assertEquals(1, stats.channelCounts[InstallChannel.GOOGLE_PLAY])
        assertEquals(14, stats.dailyTrend.size)
        assertEquals("2026-12-19", stats.dailyTrend.last().dateKey)
        assertEquals(2, stats.dailyTrend.last().activeUsers)
        assertEquals(1, stats.dailyTrend.last().newInstalls)
        assertFalse(stats.historicalDataAvailable)
        assertEquals("2026-11-01", stats.collectionStartDate)
    }

    @Test
    fun homeScreen_hidesCreatorInfoAndShowsSettingsButton() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                HomeScreen(
                    activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                    collectionCounts = mapOf(
                        KuralCollection.ORIGINAL_KAADHAL.id to 1330,
                        KuralCollection.THIRUVALLUVAR.id to 1330
                    ),
                    dailyKural = sampleKural(),
                    sectionCounts = emptyMap(),
                    onSelectCollection = {},
                    onOpenSection = {},
                    onOpenKural = { _, _ -> },
                    onToggleFavourite = {},
                    onShareDailyImage = {},
                    onOpenSettings = {}
                )
            }
        }

        composeRule.onNodeWithTag("home_settings_button").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("கோவிந்தராஜ்", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("தர்மபுரி", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("சு. கோவிந்தராஜன்", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Govindharaj", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
    }

    @Test
    fun settingsScreen_hasAboutAndAdminAndNoPrivacyMenu() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                SettingsScreen(
                    adminAccessState = AdminAccessState.SignedOut,
                    onBack = {},
                    onOpenAbout = {},
                    onOpenAdminDashboard = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_about_item").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_admin_item").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("தனியுரிமை", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Privacy", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
    }

    @Test
    fun aboutScreen_displaysCreatorLocationCreditsAndVersion() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                AboutScreen(onBack = {})
            }
        }

        composeRule.onAllNodesWithText("சு. கோவிந்தராஜன்", substring = true)
            .fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        composeRule.onAllNodesWithText("Govindharaj", substring = true)
            .fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        composeRule.onAllNodesWithText("தர்மபுரி, தமிழ்நாடு, இந்தியா", substring = true)
            .fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        composeRule.onAllNodesWithText("காதல் திருக்குறள்", substring = true)
            .fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        composeRule.onAllNodesWithText(BuildConfig.VERSION_NAME, substring = true)
            .fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("about_credits_card"))
        composeRule.onAllNodesWithText("திருவள்ளுவர்", substring = true)
            .fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
    }

    @Test
    fun adminDashboardScreen_deniesNormalUserAndHidesAllMetrics() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.Unauthorized(
                            email = "reader@example.com",
                            emailVerified = true
                        ),
                        dataState = AdminDashboardDataState.Idle
                    ),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {}
                )
            }
        }

        composeRule.onNodeWithTag("admin_access_denied").assertIsDisplayed()
        composeRule.onNodeWithText("reader@example.com", substring = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("DAU", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("first_open", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun adminDashboardScreen_showsGoogleSignInWhenSignedOut() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.SignedOut,
                        dataState = AdminDashboardDataState.Idle
                    ),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {}
                )
            }
        }

        composeRule.onNodeWithTag("admin_signed_out_view").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_google_signin_button").assertIsDisplayed()
    }

    @Test
    fun adminDashboardScreen_authorizedShowsRealMetricsAndHistoricalNotice() {
        val stats = AnalyticsStatsCalculator.compute(
            records = listOf(
                AnalyticsInstallRecord(
                    userId = "u1",
                    installId = "i1",
                    installChannel = InstallChannel.DIRECT_SHARED_APK.wireValue,
                    appVersion = "1.0",
                    firstOpenDate = "2026-12-19",
                    lastActiveDate = "2026-12-19",
                    activeDates = listOf("2026-12-19"),
                    openCount = 2
                )
            ),
            historicalSummaries = emptyList(),
            todayUtcDate = "2026-12-19",
            firebaseAnalyticsConfiguredInJson = false
        )
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.Authorized(ADMIN_EMAIL),
                        dataState = AdminDashboardDataState.Loaded(stats)
                    ),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {}
                )
            }
        }

        composeRule.onNodeWithTag("admin_authorized_dashboard").assertIsDisplayed()
        composeRule.onNodeWithText(ADMIN_EMAIL, substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("DAU", substring = true).assertIsDisplayed()
    }
}
