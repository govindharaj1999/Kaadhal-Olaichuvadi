package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.analytics.ADMIN_EMAIL
import com.example.analytics.AdminAccessState
import com.example.analytics.AdminAnalyticsRepository
import com.example.analytics.AnalyticsManager
import com.example.analytics.OwnerReleaseDownloadResult
import com.example.analytics.OwnerReleaseMetadata
import com.example.analytics.OwnerReleaseRepository
import com.example.analytics.OwnerReleaseValidator
import com.example.audio.OperationType
import com.example.audio.handleFirestoreError
import com.example.data.PreferencesRepository
import com.example.ui.AdminDashboardDataState
import com.example.ui.AdminDashboardUiState
import com.example.ui.AdminDashboardViewModel
import com.example.ui.OwnerReleaseUiState
import com.example.ui.screens.AdminDashboardScreen
import com.example.data.AppThemeMode
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import java.io.File
import kotlinx.coroutines.runBlocking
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
class OwnerAccessSecurityRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val validSha256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"

    private fun validRelease() = OwnerReleaseMetadata(
        versionName = "1.1.0",
        versionCode = 2,
        fileName = "kaadhal-latest.apk",
        storagePath = "owner_releases/kaadhal-latest.apk",
        sha256 = validSha256,
        sizeBytes = 12_345_678L,
        notes = "Owner verified build"
    )

    private fun createRepo(access: AdminAccessState): Pair<OwnerReleaseRepository, File> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = OwnerReleaseRepository(context)
        repo.accessStateProvider = { access }
        repo.storageBucketProvider = { "example-bucket.appspot.com" }
        repo.idTokenProvider = { "dummy-test-token" }
        repo.releaseDocumentFetcher = { Result.success(validRelease()) }
        val cacheDir = File(context.cacheDir, "owner_apk").apply { mkdirs() }
        return repo to cacheDir
    }

    @Test
    fun ownerReleaseValidator_acceptsValidReleaseAndRejectsUnsafeInputs() {
        assertTrue(OwnerReleaseValidator.isValidRelease(validRelease()))
        assertFalse(OwnerReleaseValidator.isValidStoragePath("https://public.example.com/app.apk"))
        assertFalse(OwnerReleaseValidator.isValidStoragePath("owner_releases/../secret.apk"))
        assertFalse(OwnerReleaseValidator.isValidStoragePath("owner_releases\\kaadhal.apk"))
        assertFalse(OwnerReleaseValidator.isValidStoragePath("owner_releases/archive.zip"))
        assertFalse(OwnerReleaseValidator.isValidStoragePath("public/kaadhal.apk"))
        assertFalse(OwnerReleaseValidator.isValidStoragePath("owner_releases/app.apk?token=123"))
        assertFalse(OwnerReleaseValidator.isValidFileName("../evil.apk"))
        assertFalse(OwnerReleaseValidator.isValidFileName("dir/app.apk"))
        assertFalse(OwnerReleaseValidator.isValidFileName("app.zip"))
        assertFalse(OwnerReleaseValidator.isValidSha256("not-a-valid-sha256"))
        assertFalse(OwnerReleaseValidator.isValidRelease(validRelease().copy(sizeBytes = 250L * 1024L * 1024L)))
    }

    @Test
    fun ownerReleaseRepository_deniesFetchDownloadAndInstallForNonOwnerAndSignedOut() = runBlocking {
        val deniedStates = listOf(
            AdminAccessState.SignedOut,
            AdminAccessState.Unauthorized(email = "different.user@gmail.com", emailVerified = true),
            AdminAccessState.Unauthorized(email = ADMIN_EMAIL, emailVerified = false),
            AdminAccessState.Unauthorized(email = "govindharaj716+alias@gmail.com", emailVerified = true),
            AdminAccessState.Unauthorized(email = "Govindharaj716@gmail.com", emailVerified = true)
        )
        val context = ApplicationProvider.getApplicationContext<Context>()

        deniedStates.forEach { state ->
            val (repo, cacheDir) = createRepo(state)
            val dummyApk = File(cacheDir, "kaadhal-latest.apk").apply { writeText("test") }

            val fetchResult = repo.fetchLatestRelease()
            assertTrue("Fetch must fail for $state", fetchResult.isFailure)
            assertTrue(
                "Expected SecurityException for $state",
                fetchResult.exceptionOrNull() is SecurityException
            )

            val downloadResult = repo.downloadVerifiedApk(validRelease())
            assertTrue("Download must fail for $state", downloadResult is OwnerReleaseDownloadResult.Failure)
            assertTrue(
                "Expected SecurityException on download for $state",
                (downloadResult as OwnerReleaseDownloadResult.Failure).error is SecurityException
            )

            val intentResult = runCatching { repo.buildInstallIntent(context, dummyApk) }
            assertTrue("buildInstallIntent must fail for $state", intentResult.isFailure)
            assertTrue(
                "Expected SecurityException on intent for $state",
                intentResult.exceptionOrNull() is SecurityException
            )
            dummyApk.delete()
        }
    }

    @Test
    fun ownerReleaseRepository_allowsMetadataFetchOnlyForExactVerifiedOwner() = runBlocking {
        val (repo, _) = createRepo(AdminAccessState.Authorized(ADMIN_EMAIL))
        val fetchResult = repo.fetchLatestRelease()
        assertTrue(fetchResult.isSuccess)
        assertEquals("1.1.0", fetchResult.getOrNull()?.versionName)
    }

    @Test
    fun adminDashboardViewModel_wipesStateAndCachedApkWhenSwitchingOffOwner() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        val analyticsManager = AnalyticsManager(context, prefs)
        val analyticsRepo = AdminAnalyticsRepository(context, prefs, analyticsManager)
        val (releaseRepo, cacheDir) = createRepo(AdminAccessState.Authorized(ADMIN_EMAIL))

        val cachedApk = File(cacheDir, "owner-build.apk").apply { writeText("apk-bytes") }
        assertTrue(cachedApk.exists())

        val viewModel = AdminDashboardViewModel(analyticsRepo, releaseRepo)
        viewModel.accessStateEvaluator = { AdminAccessState.Unauthorized("other@gmail.com", true) }
        viewModel.applyAccessTransition(AdminAccessState.Unauthorized("other@gmail.com", true))

        assertTrue(viewModel.uiState.value.accessState is AdminAccessState.Unauthorized)
        assertEquals(AdminDashboardDataState.Idle, viewModel.uiState.value.dataState)
        assertEquals(OwnerReleaseUiState.Idle, viewModel.uiState.value.ownerReleaseState)
        assertFalse("Cached private APK must be deleted on non-owner switch", cachedApk.exists())

        val cachedApk2 = File(cacheDir, "owner-build-2.apk").apply { writeText("apk-bytes") }
        viewModel.applyAccessTransition(AdminAccessState.SignedOut)
        assertEquals(AdminAccessState.SignedOut, viewModel.uiState.value.accessState)
        assertEquals(AdminDashboardDataState.Idle, viewModel.uiState.value.dataState)
        assertEquals(OwnerReleaseUiState.Idle, viewModel.uiState.value.ownerReleaseState)
        assertFalse("Cached private APK must be deleted on sign-out", cachedApk2.exists())
    }

    @Test
    fun firestoreErrorHandler_redactsEmailAddressesFromDiagnosticJson() {
        val output = handleFirestoreError(
            exception = RuntimeException("PERMISSION_DENIED"),
            operationType = OperationType.GET,
            path = "owner_releases/latest"
        )
        assertFalse(output.contains(ADMIN_EMAIL, ignoreCase = true))
        assertFalse(output.contains("\"email\"", ignoreCase = true))
        assertTrue(output.contains("\"hasEmail\""))
    }

    @Test
    fun adminDashboardScreen_ownerInstallCardSupportsNoReleaseAvailableAndDownloadedStates() {
        val rel = validRelease()
        val fakeFile = File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "owner_apk/kaadhal-latest.apk")

        composeRule.setContent {
            KaadhalOlaichuvadiTheme(themeMode = AppThemeMode.DARK) {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.Authorized(ADMIN_EMAIL),
                        dataState = AdminDashboardDataState.Idle,
                        ownerReleaseState = OwnerReleaseUiState.Downloaded(
                            release = rel,
                            file = fakeFile,
                            sha256Hex = validSha256
                        )
                    ),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {}
                )
            }
        }

        composeRule.onNodeWithTag("admin_owner_install_card").assertIsDisplayed()
        composeRule.onNodeWithTag("owner_open_apk_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("owner_save_apk_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("SHA-256", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun adminDashboardScreen_ownerInstallCardAvailableAndNoReleaseStates() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme(themeMode = AppThemeMode.LIGHT) {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.Authorized(ADMIN_EMAIL),
                        dataState = AdminDashboardDataState.Idle,
                        ownerReleaseState = OwnerReleaseUiState.Available(validRelease())
                    ),
                    onBack = {},
                    onGoogleSignIn = {},
                    onSignOut = {},
                    onRefresh = {}
                )
            }
        }

        composeRule.onNodeWithTag("admin_owner_install_card").assertIsDisplayed()
        composeRule.onNodeWithTag("owner_download_apk_button").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasTestTag("owner_open_apk_button")).fetchSemanticsNodes().size)
    }

    @Test
    fun adminDashboardScreen_nonOwnerShowsKaadhalInfoWithoutAdminDetailsInDarkTheme() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme(themeMode = AppThemeMode.DARK) {
                AdminDashboardScreen(
                    uiState = AdminDashboardUiState(
                        accessState = AdminAccessState.Unauthorized(
                            email = "govindharaj716@gmail.com",
                            emailVerified = false
                        ),
                        dataState = AdminDashboardDataState.Idle,
                        ownerReleaseState = OwnerReleaseUiState.Available(validRelease())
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
        composeRule.onNodeWithTag("non_admin_back_button").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasTestTag("admin_owner_install_card")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasTestTag("non_admin_updates_card")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText(ADMIN_EMAIL, substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("1.1.0", substring = true).fetchSemanticsNodes().size)
    }
}
