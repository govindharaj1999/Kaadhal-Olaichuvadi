package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppThemeMode
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.ui.REFLECTION_FALLBACK_MODEL
import com.example.ui.REFLECTION_PRIMARY_MODEL
import com.example.ui.ReflectionErrorClassifier
import com.example.ui.ReflectionErrorKind
import com.example.ui.ReflectionUiState
import com.example.ui.ReflectionViewModel
import com.example.ui.screens.ReflectionScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PermissionMissingException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.UnsupportedUserLocationException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReflectionErrorHandlingRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var app: Application

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        app = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun <T : Throwable> newAiException(
        clazz: Class<T>,
        message: String,
        cause: Throwable? = null
    ): T {
        val ctor = clazz.getDeclaredConstructor(String::class.java, Throwable::class.java)
        ctor.isAccessible = true
        return ctor.newInstance(message, cause)
    }

    private fun newRequestTimeout(message: String): RequestTimeoutException {
        val ctor = RequestTimeoutException::class.java.getDeclaredConstructor(
            String::class.java,
            Throwable::class.java,
            List::class.java
        )
        ctor.isAccessible = true
        return ctor.newInstance(message, null, emptyList<Any>())
    }

    private fun newUnsupportedLocation(): UnsupportedUserLocationException {
        val ctor = UnsupportedUserLocationException::class.java.getDeclaredConstructor(
            Throwable::class.java
        )
        ctor.isAccessible = true
        return ctor.newInstance(null)
    }

    @Test
    fun alignedModelIds_matchProjectStandard() {
        assertEquals("gemini-4-hydrogen", REFLECTION_PRIMARY_MODEL)
        assertEquals("gemini-3.5-flash-lite", REFLECTION_FALLBACK_MODEL)
    }

    @Test
    fun classifier_distinguishesAuthQuotaTimeoutAndNetwork_neverMasks403AsNetwork() {
        val appCheck403 = newAiException(
            ServerException::class.java,
            "HTTP 403 Forbidden: App Check token is invalid."
        )
        assertFalse(ReflectionErrorClassifier.isTransientAiFailure(appCheck403))
        assertEquals(ReflectionErrorKind.SERVICE_AUTH, ReflectionErrorClassifier.classify(appCheck403))

        val badRequest400 = newAiException(
            ServerException::class.java,
            "HTTP 400 Invalid argument: unsupported thinking level"
        )
        assertFalse(ReflectionErrorClassifier.isTransientAiFailure(badRequest400))
        assertEquals(ReflectionErrorKind.INVALID_REQUEST, ReflectionErrorClassifier.classify(badRequest400))

        assertEquals(
            ReflectionErrorKind.SERVICE_AUTH,
            ReflectionErrorClassifier.classify(newAiException(InvalidAPIKeyException::class.java, "bad key"))
        )
        assertEquals(
            ReflectionErrorKind.SERVICE_AUTH,
            ReflectionErrorClassifier.classify(newAiException(PermissionMissingException::class.java, "denied"))
        )
        assertEquals(
            ReflectionErrorKind.SERVICE_AUTH,
            ReflectionErrorClassifier.classify(newAiException(ServiceDisabledException::class.java, "disabled"))
        )
        assertEquals(
            ReflectionErrorKind.SERVICE_AUTH,
            ReflectionErrorClassifier.classify(newAiException(APINotConfiguredException::class.java, "not configured"))
        )

        val quota = newAiException(QuotaExceededException::class.java, "429 Too Many Requests")
        assertTrue(ReflectionErrorClassifier.isTransientAiFailure(quota))
        assertEquals(ReflectionErrorKind.QUOTA, ReflectionErrorClassifier.classify(quota))

        val overload503 = newAiException(ServerException::class.java, "503 Service Unavailable: high demand")
        assertTrue(ReflectionErrorClassifier.isTransientAiFailure(overload503))
        assertEquals(ReflectionErrorKind.SERVER_UNAVAILABLE, ReflectionErrorClassifier.classify(overload503))

        val reqTimeout = newRequestTimeout("timed out")
        assertTrue(ReflectionErrorClassifier.isTransientAiFailure(reqTimeout))
        assertEquals(ReflectionErrorKind.TIMEOUT, ReflectionErrorClassifier.classify(reqTimeout))

        val wrappedNetwork = newAiException(
            UnknownException::class.java,
            "network",
            UnknownHostException("firebase.googleapis.com")
        )
        assertEquals(ReflectionErrorKind.NETWORK, ReflectionErrorClassifier.classify(wrappedNetwork))
        assertEquals(ReflectionErrorKind.NETWORK, ReflectionErrorClassifier.classify(ConnectException("refused")))
        assertEquals(ReflectionErrorKind.TIMEOUT, ReflectionErrorClassifier.classify(SocketTimeoutException("timeout")))
        assertEquals(
            ReflectionErrorKind.BLOCKED,
            ReflectionErrorClassifier.classify(newAiException(PromptBlockedException::class.java, "blocked"))
        )
        assertEquals(
            ReflectionErrorKind.BLOCKED,
            ReflectionErrorClassifier.classify(newAiException(ContentBlockedException::class.java, "blocked"))
        )
        assertEquals(
            ReflectionErrorKind.REGION_UNAVAILABLE,
            ReflectionErrorClassifier.classify(newUnsupportedLocation())
        )
    }

    @Test
    fun safeDiagnosticSummary_neverLeaksSecretsOrTokens() {
        val fakeSecret = "AIzaSyFAKE_SECRET_DO_NOT_LOG_123456"
        val err = newAiException(
            ServerException::class.java,
            "HTTP 403 App Check token=$fakeSecret rejected"
        )
        val summary = ReflectionErrorClassifier.safeDiagnosticSummary(err, ReflectionErrorKind.SERVICE_AUTH)

        assertFalse("Summary must never include raw secret values", summary.contains(fakeSecret))
        assertTrue(summary.contains("kind=SERVICE_AUTH"))
        assertTrue(summary.contains("http=403"))
        assertTrue(summary.contains("appCheck=true"))
    }

    @Test
    fun offlineSubmission_showsOfflineError_andRetryAfterReconnectSucceeds() = runTest(testDispatcher) {
        val vm = ReflectionViewModel(app)
        var online = false
        val seenPrompts = mutableListOf<String>()
        vm.networkChecker = { online }
        vm.streamRunner = { prompt, _, onChunk ->
            seenPrompts.add(prompt)
            val reply = "அமைதி தரும் தமிழ் இலக்கியச் சிந்தனை."
            onChunk(reply)
            reply
        }

        vm.updatePrompt("பிரிவின் வலியை எப்படி ஆற்றுவது?")
        vm.submitUserQuery()

        val offlineState = vm.uiState.value as ReflectionUiState.Error
        assertEquals(ReflectionErrorKind.OFFLINE, offlineState.errorKind)
        assertEquals(app.getString(R.string.reflection_error_offline), offlineState.message)
        assertTrue(seenPrompts.isEmpty())

        online = true
        vm.retryLastQuery()
        advanceUntilIdle()

        assertEquals(ReflectionUiState.Success("அமைதி தரும் தமிழ் இலக்கியச் சிந்தனை."), vm.uiState.value)
        assertEquals(listOf("பிரிவின் வலியை எப்படி ஆற்றுவது?"), seenPrompts)
    }

    @Test
    fun transientPrimaryFailure_fallsBackToSecondaryModel_andSucceeds() = runTest(testDispatcher) {
        val vm = ReflectionViewModel(app)
        val attempts = mutableListOf<Boolean>()
        vm.networkChecker = { true }
        vm.streamRunner = { _, useFallback, onChunk ->
            attempts.add(useFallback)
            if (!useFallback) {
                throw newAiException(ServerException::class.java, "503 Service Unavailable")
            }
            val reply = "மாற்று மாதிரி வழங்கிய ஆழ்ந்த சிந்தனை."
            onChunk(reply)
            reply
        }

        vm.updatePrompt("ஊடல் ஏன் இனிமை?")
        vm.submitUserQuery()
        advanceUntilIdle()

        assertEquals(listOf(false, true), attempts)
        assertEquals(ReflectionUiState.Success("மாற்று மாதிரி வழங்கிய ஆழ்ந்த சிந்தனை."), vm.uiState.value)
    }

    @Test
    fun nonTransient403AppCheckError_doesNotFallback_andShowsAuthErrorNotNetworkError() = runTest(testDispatcher) {
        val vm = ReflectionViewModel(app)
        val attempts = mutableListOf<Boolean>()
        vm.networkChecker = { true }
        vm.streamRunner = { _, useFallback, _ ->
            attempts.add(useFallback)
            throw newAiException(ServerException::class.java, "HTTP 403 Forbidden: App Check attestation failed")
        }

        vm.updatePrompt("நினைவுகள் ஏன் வாட்டுகின்றன?")
        vm.submitUserQuery()
        advanceUntilIdle()

        assertEquals("Must not fall back on HTTP 403 / App Check error", listOf(false), attempts)
        val err = vm.uiState.value as ReflectionUiState.Error
        assertEquals(ReflectionErrorKind.SERVICE_AUTH, err.errorKind)
        assertEquals(app.getString(R.string.reflection_error_service_auth), err.message)
        assertFalse(
            "Auth/App Check failure must not blame the user's internet connection",
            err.message == app.getString(R.string.reflection_error_network)
        )
    }

    @Test
    fun primaryAndFallbackTimeout_reportsTimeoutError() = runTest(testDispatcher) {
        val vm = ReflectionViewModel(app)
        val attempts = mutableListOf<Boolean>()
        vm.networkChecker = { true }
        vm.primaryTimeoutMs = 50L
        vm.fallbackTimeoutMs = 50L
        vm.streamRunner = { _, useFallback, _ ->
            attempts.add(useFallback)
            delay(500L)
            "unreachable"
        }

        vm.updatePrompt("காதலின் பொருள் என்ன?")
        vm.submitUserQuery()
        advanceUntilIdle()

        assertEquals(listOf(false, true), attempts)
        val err = vm.uiState.value as ReflectionUiState.Error
        assertEquals(ReflectionErrorKind.TIMEOUT, err.errorKind)
        assertEquals(app.getString(R.string.reflection_error_timeout), err.message)
    }

    @Test
    fun cancellationException_isNotSwallowedIntoErrorState() = runTest(testDispatcher) {
        val vm = ReflectionViewModel(app)
        vm.networkChecker = { true }
        vm.streamRunner = { _, _, _ ->
            throw CancellationException("caller cancelled")
        }

        vm.updatePrompt("சோதனை")
        vm.submitUserQuery()
        advanceUntilIdle()

        assertFalse(
            "CancellationException must never become ReflectionUiState.Error",
            vm.uiState.value is ReflectionUiState.Error
        )
    }

    @Test
    fun retryAfterKuralDeepReflectionError_reusesOriginalKuralQuestion() = runTest(testDispatcher) {
        val vm = ReflectionViewModel(app)
        val kural = KuralEntity(
            uid = "thirukkural_1101",
            collectionId = KuralCollection.THIRUVALLUVAR.id,
            kuralNumber = 1101,
            sectionId = KuralSection.TV_KAMATHUPPAL.id,
            paalName = "காமத்துப்பால்",
            chapterNumber = 111,
            chapterName = "புணர்ச்சி மகிழ்தல்",
            line1 = "கண்டுகேட்டு உண்டுயிர்த்து உற்றறியும் ஐம்புலனும்",
            line2 = "ஒண்டொடி கண்ணே உள",
            meaning = "ஐம்புலன் இன்பமும் தலைவியிடமே உள்ளன.",
            explanation = "காதலின் முழுமையை விளக்கும் குறள்.",
            realLifeExample = "",
            lifeLesson = ""
        )
        val prompts = mutableListOf<String>()
        vm.networkChecker = { true }
        vm.streamRunner = { prompt, _, _ ->
            prompts.add(prompt)
            if (prompts.size == 1) {
                throw UnknownHostException("temporary drop")
            }
            "வெற்றிப் பதில்"
        }

        vm.reflectOnKural(kural)
        advanceUntilIdle()
        assertEquals(ReflectionErrorKind.NETWORK, (vm.uiState.value as ReflectionUiState.Error).errorKind)

        vm.retryLastQuery()
        advanceUntilIdle()

        assertEquals(2, prompts.size)
        assertEquals(prompts[0], prompts[1])
        assertTrue(prompts[0].contains("1101"))
        assertEquals(ReflectionUiState.Success("வெற்றிப் பதில்"), vm.uiState.value)
    }

    @Test
    fun blankQuery_doesNothing() = runTest(testDispatcher) {
        val vm = ReflectionViewModel(app)
        var called = false
        vm.streamRunner = { _, _, _ ->
            called = true
            "nope"
        }
        vm.updatePrompt("   ")
        vm.submitUserQuery()
        advanceUntilIdle()

        assertFalse(called)
        assertEquals(ReflectionUiState.Idle, vm.uiState.value)
    }

    @Test
    fun reflectionScreen_showsRetryButtonOnRetryableError_andInvokesOnRetry() {
        var retryClicks = 0
        var clearClicks = 0

        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme(themeMode = AppThemeMode.LIGHT) {
                ReflectionScreen(
                    promptText = "கேள்வி",
                    uiState = ReflectionUiState.Error(
                        message = app.getString(R.string.reflection_error_service_auth),
                        errorKind = ReflectionErrorKind.SERVICE_AUTH,
                        canRetry = true
                    ),
                    onPromptChange = {},
                    onSubmit = {},
                    onClear = { clearClicks++ },
                    onRetry = { retryClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("reflection_retry_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("reflection_retry_clear_button").assertIsDisplayed().performClick()

        assertEquals(1, retryClicks)
        assertEquals(1, clearClicks)
    }
}
