package com.example

import android.app.Application
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.test.core.app.ApplicationProvider
import com.example.audio.attemptAutoSignIn
import com.example.audio.onGoogleSignInClicked
import com.example.audio.signOutGoogle
import com.example.data.AppLanguage
import com.example.data.FirebaseKaadhalAiChatRepository
import com.example.ui.ReflectionErrorClassifier
import com.example.ui.ReflectionErrorKind
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FirebaseUnconfiguredGracefulRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Application>()
        FirebaseApp.clearInstancesForTest()
    }

    @Test
    fun firebaseHelpers_reportUninitializedSafely() {
        assertFalse(isFirebaseInitialized(context))
        assertNull(safeFirebaseAuth(context))
    }

    @Test
    fun attemptAutoSignIn_whenFirebaseUninitialized_invokesUnauthenticatedWithoutCrash() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val credentialManager = CredentialManager.create(context)
        var unauthenticatedCalled = false
        var successCalled = false

        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { successCalled = true },
            onUnauthenticated = { unauthenticatedCalled = true },
            scope = scope
        )
        scope.advanceUntilIdle()

        assertTrue(unauthenticatedCalled)
        assertFalse(successCalled)
    }

    @Test
    fun onGoogleSignInClicked_doesNotReturnNotConfiguredNotice() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val credentialManager = CredentialManager.create(context)
        var errorMessage: String? = null
        var successCalled = false

        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { successCalled = true },
            onAuthError = { errorMessage = it },
            scope = scope
        )
        scope.advanceUntilIdle()

        assertFalse(successCalled)
        assertTrue(!errorMessage.isNullOrBlank())
        assertFalse(errorMessage!!.contains("இணைக்கப்படவில்லை"))
    }

    @Test
    fun signOutGoogle_whenFirebaseUninitialized_completesWithoutCrash() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val credentialManager = object : CredentialManager {
            override fun getCredentialAsync(
                context: Context,
                request: androidx.credentials.GetCredentialRequest,
                cancellationSignal: android.os.CancellationSignal?,
                executor: java.util.concurrent.Executor,
                callback: androidx.credentials.CredentialManagerCallback<androidx.credentials.GetCredentialResponse, androidx.credentials.exceptions.GetCredentialException>
            ) = Unit

            override fun getCredentialAsync(
                context: Context,
                preparedGetCredentialHandle: androidx.credentials.PrepareGetCredentialResponse.PendingGetCredentialHandle,
                cancellationSignal: android.os.CancellationSignal?,
                executor: java.util.concurrent.Executor,
                callback: androidx.credentials.CredentialManagerCallback<androidx.credentials.GetCredentialResponse, androidx.credentials.exceptions.GetCredentialException>
            ) = Unit

            override fun prepareGetCredentialAsync(
                request: androidx.credentials.GetCredentialRequest,
                cancellationSignal: android.os.CancellationSignal?,
                executor: java.util.concurrent.Executor,
                callback: androidx.credentials.CredentialManagerCallback<androidx.credentials.PrepareGetCredentialResponse, androidx.credentials.exceptions.GetCredentialException>
            ) = Unit

            override fun createCredentialAsync(
                context: Context,
                request: androidx.credentials.CreateCredentialRequest,
                cancellationSignal: android.os.CancellationSignal?,
                executor: java.util.concurrent.Executor,
                callback: androidx.credentials.CredentialManagerCallback<androidx.credentials.CreateCredentialResponse, androidx.credentials.exceptions.CreateCredentialException>
            ) = Unit

            override fun clearCredentialStateAsync(
                request: androidx.credentials.ClearCredentialStateRequest,
                cancellationSignal: android.os.CancellationSignal?,
                executor: java.util.concurrent.Executor,
                callback: androidx.credentials.CredentialManagerCallback<Void?, androidx.credentials.exceptions.ClearCredentialException>
            ) {
                callback.onResult(null)
            }

            override fun createSettingsPendingIntent(): android.app.PendingIntent {
                error("Not used in test")
            }
        }
        var completed = false

        signOutGoogle(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = { completed = true },
            context = context
        )
        scope.advanceUntilIdle()

        assertTrue(completed)
    }

    @Test
    fun reflectionErrorClassifier_mapsUninitializedFirebaseToNotConfigured() {
        val raw = IllegalStateException(
            "Default FirebaseApp is not initialized in this process com.aistudio.kaadhalolai.tvmkqz."
        )
        assertEquals(
            ReflectionErrorKind.NOT_CONFIGURED,
            ReflectionErrorClassifier.classify(raw)
        )
        assertEquals(
            ReflectionErrorKind.NOT_CONFIGURED,
            ReflectionErrorClassifier.classify(FirebaseNotConfiguredException())
        )
        assertFalse(ReflectionErrorClassifier.isTransientAiFailure(FirebaseNotConfiguredException()))
    }

    @Test
    fun aiChatRepository_whenFirebaseUninitialized_throwsFirebaseNotConfiguredException() = runTest {
        val repo = FirebaseKaadhalAiChatRepository()
        var thrown: Throwable? = null
        try {
            repo.sendMessageStream(
                userMessage = "அன்பு என்றால் என்ன?",
                history = emptyList(),
                language = AppLanguage.TAMIL,
                onChunk = {}
            )
        } catch (e: Throwable) {
            thrown = e
        }
        assertTrue(
            "Expected FirebaseNotConfiguredException but got $thrown",
            thrown is FirebaseNotConfiguredException
        )
    }
}
