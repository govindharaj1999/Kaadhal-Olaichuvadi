package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.analytics.ADMIN_EMAIL
import com.example.analytics.ActivityDashboardData
import com.example.analytics.ActivityDateRange
import com.example.analytics.ActivityEventType
import com.example.analytics.ActivityFilterEngine
import com.example.analytics.ActivityFilterState
import com.example.analytics.ActivityFilterType
import com.example.analytics.AdminAccessState
import com.example.analytics.AdminAnalyticsRepository
import com.example.analytics.AnalyticsManager
import com.example.analytics.AnalyticsRetentionPolicy
import com.example.analytics.AuthenticatedUserSnapshot
import com.example.analytics.PseudonymousIdGenerator
import com.example.analytics.SessionStatus
import com.example.analytics.UserActivityEvent
import com.example.analytics.UserActivityRepository
import com.example.analytics.UserActivitySession
import com.example.analytics.UserDisplayNameResolver
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.PreferencesRepository
import com.example.ui.ActivityDashboardState
import com.example.ui.AdminDashboardDataState
import com.example.ui.AdminDashboardUiState
import com.example.ui.AdminDashboardViewModel
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserActivityTrackingRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleKural(
        number: Int = 133,
        collection: KuralCollection = KuralCollection.ORIGINAL_KAADHAL
    ) = KuralEntity(
        uid = KuralEntity.makeUid(collection.id, number),
        collectionId = collection.id,
        kuralNumber = number,
        sectionId = "kaadhal",
        chapterName = "காதல்",
        line1 = "காதல் என்பது உயிரின் இசை",
        line2 = "இரு இதயங்களின் மௌன மொழி",
        meaning = "அன்பு பொருள்",
        explanation = "விளக்கம்"
    )

    @Test
    fun pseudonymousIdAndDisplayNameResolver_protectPrivacy() {
        val pid1 = PseudonymousIdGenerator.fromUid("user_alpha_123")
        val pid2 = PseudonymousIdGenerator.fromUid("user_alpha_123")
        val pidOther = PseudonymousIdGenerator.fromUid("user_beta_456")

        assertEquals(pid1, pid2)
        assertTrue(pid1.startsWith("USR-"))
        assertFalse(pid1 == pidOther)

        // Never store email addresses as display names
        assertEquals("", UserDisplayNameResolver.sanitizeForStorage("person@gmail.com"))
        assertEquals("அன்பழகன்", UserDisplayNameResolver.sanitizeForStorage("  அன்பழகன்  "))

        assertEquals(
            "அன்பழகன் ($pid1)",
            UserDisplayNameResolver.labelForAdmin("அன்பழகன்", pid1, showDisplayNames = true)
        )
        assertEquals(
            pid1,
            UserDisplayNameResolver.labelForAdmin("அன்பழகன்", pid1, showDisplayNames = false)
        )
        assertEquals(
            pid1,
            UserDisplayNameResolver.labelForAdmin("leak@gmail.com", pid1, showDisplayNames = true)
        )
    }

    @Test
    fun activityFilterEngine_filtersDateRangesUsersKuralsAndEventTypesAccurately() {
        val data = ActivityDashboardData(
            sessions = listOf(
                UserActivitySession(
                    sessionId = "s_today",
                    userId = "u1",
                    pseudonymousId = "USR-AAAA1111",
                    displayName = "கதிர்",
                    loginDate = "2026-12-23",
                    loginAtMs = 5_000L,
                    sessionStatus = SessionStatus.ACTIVE
                ),
                UserActivitySession(
                    sessionId = "s_yesterday",
                    userId = "u2",
                    pseudonymousId = "USR-BBBB2222",
                    displayName = "நிலா",
                    loginDate = "2026-12-22",
                    loginAtMs = 4_000L,
                    sessionStatus = SessionStatus.LOGGED_OUT
                ),
                UserActivitySession(
                    sessionId = "s_10d",
                    userId = "u3",
                    pseudonymousId = "USR-CCCC3333",
                    displayName = "மதி",
                    loginDate = "2026-12-13",
                    loginAtMs = 3_000L,
                    sessionStatus = SessionStatus.INTERRUPTED,
                    isEstimatedDuration = true
                )
            ),
            events = listOf(
                UserActivityEvent(
                    eventId = "e1",
                    userId = "u1",
                    pseudonymousId = "USR-AAAA1111",
                    displayName = "கதிர்",
                    eventType = ActivityEventType.COPY,
                    kuralId = "original_kaadhal_42",
                    kuralNumber = 42,
                    collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
                    eventDate = "2026-12-23",
                    eventAtMs = 5_100L,
                    deliveryStatus = "completed"
                ),
                UserActivityEvent(
                    eventId = "e2",
                    userId = "u2",
                    pseudonymousId = "USR-BBBB2222",
                    displayName = "நிலா",
                    eventType = ActivityEventType.SHARE_INITIATED,
                    kuralId = "thiruvalluvar_1330",
                    kuralNumber = 1330,
                    collectionId = KuralCollection.THIRUVALLUVAR.id,
                    eventDate = "2026-12-22",
                    eventAtMs = 4_100L,
                    deliveryStatus = "initiated"
                ),
                UserActivityEvent(
                    eventId = "e3",
                    userId = "u1",
                    pseudonymousId = "USR-AAAA1111",
                    displayName = "கதிர்",
                    eventType = ActivityEventType.LOGIN,
                    eventDate = "2026-12-23",
                    eventAtMs = 5_000L,
                    deliveryStatus = "none"
                )
            )
        )

        val today = ActivityFilterEngine.filter(
            data = data,
            filterState = ActivityFilterState(dateRange = ActivityDateRange.TODAY),
            todayUtc = "2026-12-23"
        )
        assertEquals(1, today.sessions.size)
        assertEquals(1, today.activeSessionsCount)
        assertEquals(1, today.copyEvents.size)
        assertEquals(0, today.shareEvents.size)

        val yesterday = ActivityFilterEngine.filter(
            data = data,
            filterState = ActivityFilterState(dateRange = ActivityDateRange.YESTERDAY),
            todayUtc = "2026-12-23"
        )
        assertEquals(1, yesterday.sessions.size)
        assertEquals("u2", yesterday.sessions.first().userId)
        assertEquals(1, yesterday.shareEvents.size)

        val last7 = ActivityFilterEngine.filter(
            data = data,
            filterState = ActivityFilterState(dateRange = ActivityDateRange.LAST_7_DAYS),
            todayUtc = "2026-12-23"
        )
        assertEquals(2, last7.sessions.size)

        val last30 = ActivityFilterEngine.filter(
            data = data,
            filterState = ActivityFilterState(dateRange = ActivityDateRange.LAST_30_DAYS),
            todayUtc = "2026-12-23"
        )
        assertEquals(3, last30.sessions.size)
        assertEquals(3, last30.totalUniqueUsers)

        val custom = ActivityFilterEngine.filter(
            data = data,
            filterState = ActivityFilterState(
                dateRange = ActivityDateRange.CUSTOM,
                customStartDate = "2026-12-12",
                customEndDate = "2026-12-15"
            ),
            todayUtc = "2026-12-23"
        )
        assertEquals(1, custom.sessions.size)
        assertEquals("s_10d", custom.sessions.first().sessionId)

        val byKural = ActivityFilterEngine.filter(
            data = data,
            filterState = ActivityFilterState(
                dateRange = ActivityDateRange.LAST_30_DAYS,
                kuralNumberQuery = "1330"
            ),
            todayUtc = "2026-12-23"
        )
        assertEquals(0, byKural.copyEvents.size)
        assertEquals(1, byKural.shareEvents.size)

        val copyOnly = ActivityFilterEngine.filter(
            data = data,
            filterState = ActivityFilterState(
                dateRange = ActivityDateRange.LAST_30_DAYS,
                filterType = ActivityFilterType.COPY,
                userQuery = "கதிர்"
            ),
            todayUtc = "2026-12-23"
        )
        assertEquals(1, copyOnly.copyEvents.size)
        assertEquals(0, copyOnly.shareEvents.size)
        assertEquals(0, copyOnly.loginLogoutEvents.size)
    }

    @Test
    fun repository_tracksLifecycleCopyShareAndIndividualLogoutWithoutClipboardOrPrefsLoss() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        prefs.setAppLanguage(AppLanguage.TAMIL.code)
        prefs.clearActiveActivitySession()

        val repo = UserActivityRepository(context, prefs)
        var nowMs = 1_766_500_000_000L
        repo.clockMs = { nowMs }
        repo.currentUserProvider = {
            AuthenticatedUserSnapshot(
                uid = "normal_uid_1",
                email = "reader@gmail.com",
                emailVerified = true,
                displayName = "தமிழ் வாசகர்"
            )
        }

        val createdSessions = mutableListOf<Pair<String, Map<String, Any?>>>()
        val updatedSessions = mutableListOf<Pair<String, Map<String, Any?>>>()
        val createdEvents = mutableListOf<Pair<String, Map<String, Any?>>>()

        repo.sessionCreator = { id, payload ->
            createdSessions += id to payload
            Result.success(Unit)
        }
        repo.sessionUpdater = { id, updates ->
            updatedSessions += id to updates
            Result.success(Unit)
        }
        repo.eventCreator = { id, payload ->
            createdEvents += id to payload
            Result.success(Unit)
        }

        // 1. First login starts active session
        val firstSessionId = repo.recordLogin().getOrNull()!!
        assertEquals(1, createdSessions.size)
        assertEquals("active", createdSessions.first().second["sessionStatus"])
        assertEquals("login", createdEvents.last().second["eventType"])

        // 2. Heartbeat advances lastSeen
        nowMs += 120_000L
        repo.recordHeartbeat()
        assertEquals(120, updatedSessions.last().second["durationSeconds"])

        // 3. Copy stores ONLY Kural metadata — NEVER clipboard text!
        repo.recordKuralCopy(sampleKural(number = 77, collection = KuralCollection.ORIGINAL_KAADHAL))
        val copyPayload = createdEvents.last().second
        assertEquals("copy", copyPayload["eventType"])
        assertEquals(77, copyPayload["kuralNumber"])
        assertEquals("original_kaadhal", copyPayload["collectionId"])
        assertEquals("completed", copyPayload["deliveryStatus"])
        assertFalse(copyPayload.containsKey("clipboardText"))
        assertFalse(copyPayload.containsKey("text"))
        assertFalse(copyPayload.containsKey("content"))

        // 4. Share ALWAYS stores deliveryStatus = "initiated"
        repo.recordKuralShareInitiated(sampleKural(number = 5, collection = KuralCollection.THIRUVALLUVAR))
        val sharePayload = createdEvents.last().second
        assertEquals("share_initiated", sharePayload["eventType"])
        assertEquals(5, sharePayload["kuralNumber"])
        assertEquals("thiruvalluvar", sharePayload["collectionId"])
        assertEquals("initiated", sharePayload["deliveryStatus"])

        // 5. Simulated restart without logout marks previous session as interrupted/estimated
        nowMs += 30_000L
        val secondSessionId = repo.recordLogin(markPreviousInterrupted = true).getOrNull()!!
        val interruptedUpdate = updatedSessions.first { it.first == firstSessionId && it.second["sessionStatus"] == "interrupted" }.second
        assertEquals(true, interruptedUpdate["isEstimatedDuration"])
        assertNull(interruptedUpdate["logoutAt"])
        assertEquals("", interruptedUpdate["logoutDate"])

        // 6. Clean individual logout transitions ONLY second session to logged_out and preserves preferences
        nowMs += 45_000L
        repo.recordLogoutForCurrentUser()
        val logoutUpdate = updatedSessions.last { it.first == secondSessionId }.second
        assertEquals("logged_out", logoutUpdate["sessionStatus"])
        assertEquals(false, logoutUpdate["isEstimatedDuration"])
        assertEquals("logout", createdEvents.last().second["eventType"])
        assertNull(prefs.getActiveActivitySession())
        assertEquals(AppLanguage.TAMIL.code, prefs.appSettings.first().languageCode)
    }

    @Test
    fun repository_deniesDashboardReadAndRetentionWriteForNonOwners() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        val repo = UserActivityRepository(context, prefs)
        repo.dashboardFetcher = { Result.success(ActivityDashboardData()) }
        repo.retentionWriter = { _, _ -> Result.success(Unit) }

        val deniedUsers = listOf(
            null,
            AuthenticatedUserSnapshot("u2", "ordinary@gmail.com", true, "Ordinary"),
            AuthenticatedUserSnapshot("u3", ADMIN_EMAIL, false, "Unverified"),
            AuthenticatedUserSnapshot("u4", "govindharaj716+alias@gmail.com", true, "Alias")
        )

        deniedUsers.forEach { user ->
            repo.currentUserProvider = { user }
            val readResult = repo.loadActivityDashboardData()
            assertTrue(readResult.exceptionOrNull() is SecurityException)

            val writeResult = repo.saveRetentionPolicy(30, false)
            assertTrue(writeResult.exceptionOrNull() is SecurityException)
        }

        // Verified owner succeeds
        repo.currentUserProvider = {
            AuthenticatedUserSnapshot("owner_uid", ADMIN_EMAIL, true, "Owner")
        }
        assertTrue(repo.loadActivityDashboardData().isSuccess)
        assertTrue(repo.saveRetentionPolicy(180, false).isSuccess)
        assertEquals(180, repo.saveRetentionPolicy(180, false).getOrThrow().retentionDays)
    }

    @Test
    fun adminViewModel_wipesActivityStateWhenSwitchingAwayFromOwner() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        val analyticsRepo = AdminAnalyticsRepository(context, prefs, AnalyticsManager(context, prefs))
        val activityRepo = UserActivityRepository(context, prefs)
        val vm = AdminDashboardViewModel(
            repository = analyticsRepo,
            ownerReleaseRepository = null,
            userActivityRepository = activityRepo
        )
        vm.accessStateEvaluator = { AdminAccessState.Authorized(ADMIN_EMAIL) }
        vm.applyAccessTransition(AdminAccessState.Authorized(ADMIN_EMAIL))
        vm.updateActivityFilter { it.copy(userQuery = "கதிர்", kuralNumberQuery = "42") }
        assertEquals("கதிர்", vm.uiState.value.activityFilter.userQuery)

        // Switch to non-owner -> everything wiped immediately
        vm.applyAccessTransition(AdminAccessState.Unauthorized("other@gmail.com", emailVerified = true))
        assertTrue(vm.uiState.value.activityState is ActivityDashboardState.Idle)
        assertEquals("", vm.uiState.value.activityFilter.userQuery)
        assertEquals("", vm.uiState.value.activityFilter.kuralNumberQuery)
    }

    @Test
    fun settingsScreen_showsIndividualLogoutDialogAndInvokesCallback() {
        var signedOut = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                SettingsScreen(
                    adminAccessState = AdminAccessState.Unauthorized("reader@gmail.com", true),
                    onBack = {},
                    onOpenAbout = {},
                    onOpenAdminDashboard = {},
                    isUserSignedIn = true,
                    currentUserLabel = "வாசகர் (USR-AAAA1111)",
                    onSignOut = { signedOut = true }
                )
            }
        }
        composeRule.onNodeWithTag("settings_screen_list")
            .performScrollToNode(hasTestTag("settings_account_card"))
        composeRule.onNodeWithTag("settings_logout_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("settings_logout_confirm_button").assertIsDisplayed().performClick()
        assertTrue(signedOut)
    }

    @Test
    fun privacyPolicyScreen_explainsClipboardNeverCollected() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                PrivacyPolicyScreen(onBack = {})
            }
        }
        composeRule.onNodeWithTag("privacy_policy_screen")
            .performScrollToNode(hasTestTag("privacy_activity_notice_card"))
        composeRule.onNodeWithText("Clipboard", substring = true).assertIsDisplayed()
    }

    @Test
    fun adminDashboard_authorizedShowsActivitySectionsAndNonOwnerSeesPureBlank() {
        // 1. Authorized Owner sees required sections & "பழைய பதிவு கிடைக்கவில்லை"
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.Authorized(ADMIN_EMAIL),
                        dataState = AdminDashboardDataState.Idle,
                        activityState = ActivityDashboardState.Loaded(
                            ActivityDashboardData(
                                retentionPolicy = AnalyticsRetentionPolicy(retentionDays = 90)
                            )
                        )
                    ),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {}
                )
            }
        }
        composeRule.onNodeWithTag("admin_authorized_dashboard")
            .performScrollToNode(hasTestTag("admin_user_activity_history_card"))
        composeRule.onNodeWithText("பயனர் செயல்பாட்டு வரலாறு").assertIsDisplayed()
        composeRule.onNodeWithText("பழைய பதிவு கிடைக்கவில்லை").assertIsDisplayed()

        composeRule.onNodeWithTag("admin_authorized_dashboard")
            .performScrollToNode(hasTestTag("admin_copy_audit_card"))
        composeRule.onNodeWithText("யார் எந்தக் குறளை Copy செய்தார்கள்").assertIsDisplayed()

        composeRule.onNodeWithTag("admin_authorized_dashboard")
            .performScrollToNode(hasTestTag("admin_share_audit_card"))
        composeRule.onNodeWithText("யார் எந்தக் குறளை Share செய்தார்கள்").assertIsDisplayed()
    }

    @Test
    fun adminDashboard_nonOwnerShowsInfoViewWithoutAnyActivitySections() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.Unauthorized("other@gmail.com", true),
                        activityState = ActivityDashboardState.Loaded(ActivityDashboardData())
                    ),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {},
                    announcements = emptyList()
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_non_admin_info_view").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("non_admin_updates_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("admin_activity_sections_root").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("பயனர் செயல்பாட்டு வரலாறு").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("யார் எந்தக் குறளை Copy செய்தார்கள்").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("யார் எந்தக் குறளை Share செய்தார்கள்").fetchSemanticsNodes().size)
    }
}
