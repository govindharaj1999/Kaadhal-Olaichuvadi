package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.FirebaseNotConfiguredException
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralEntity
import com.example.ensureFirebaseInitialized
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.InvalidLocationException
import com.google.firebase.ai.type.PermissionMissingException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnsupportedUserLocationException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.PortUnreachableException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "ReflectionViewModel"
internal const val REFLECTION_PRIMARY_MODEL = "gemini-4-hydrogen"
internal const val REFLECTION_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_CAUSE_DEPTH = 6

private val HTTP_STATUS_REGEX = Regex("\\b(400|401|403|404|429|500|502|503|504)\\b")
private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403|404)\\b")
private val AUTH_OR_APP_CHECK_PHRASES = listOf(
    "app check",
    "appcheck",
    "attestation",
    "unauthenticated",
    "unauthorized",
    "forbidden",
    "permission denied",
    "permission_denied",
    "api key",
    "api_key",
    "invalid key"
)
private val QUOTA_PHRASES = listOf(
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests"
)
private val INVALID_REQUEST_PHRASES = listOf(
    "invalid argument",
    "invalid_argument",
    "bad request",
    "model not found"
)
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class ReflectionErrorKind(@StringRes val messageRes: Int) {
    OFFLINE(R.string.reflection_error_offline),
    NETWORK(R.string.reflection_error_network),
    TIMEOUT(R.string.reflection_error_timeout),
    QUOTA(R.string.reflection_error_quota),
    SERVICE_AUTH(R.string.reflection_error_service_auth),
    SERVER_UNAVAILABLE(R.string.reflection_error_server),
    INVALID_REQUEST(R.string.reflection_error_invalid_request),
    BLOCKED(R.string.reflection_error_blocked),
    REGION_UNAVAILABLE(R.string.reflection_error_region),
    EMPTY_RESPONSE(R.string.reflection_error_empty),
    NOT_CONFIGURED(R.string.reflection_error_not_configured),
    UNKNOWN_SERVICE(R.string.reflection_error_server)
}

internal object ReflectionErrorClassifier {

    private fun causeChain(error: Throwable): List<Throwable> {
        val result = ArrayList<Throwable>(MAX_CAUSE_DEPTH)
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < MAX_CAUSE_DEPTH && result.none { it === current }) {
            result.add(current)
            current = current.cause
            depth++
        }
        return result
    }

    fun isTransientAiFailure(error: Throwable): Boolean {
        if (error is CancellationException && error !is TimeoutCancellationException) {
            return false
        }
        if (
            error is TimeoutCancellationException ||
            error is RequestTimeoutException ||
            error is QuotaExceededException
        ) {
            return true
        }
        if (
            error is InvalidAPIKeyException ||
            error is ServiceDisabledException ||
            error is APINotConfiguredException ||
            error is PermissionMissingException ||
            error is PromptBlockedException ||
            error is ContentBlockedException ||
            error is ResponseStoppedException ||
            error is UnsupportedUserLocationException ||
            error is InvalidLocationException ||
            error is FirebaseNotConfiguredException
        ) {
            return false
        }
        if (error is ServerException) {
            val message = error.message.orEmpty().lowercase()
            if (
                AUTH_OR_APP_CHECK_PHRASES.any { it in message } ||
                NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)
            ) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    fun classify(error: Throwable): ReflectionErrorKind {
        val chain = causeChain(error)
        for (item in chain) {
            when (item) {
                is FirebaseNotConfiguredException -> return ReflectionErrorKind.NOT_CONFIGURED

                is TimeoutCancellationException,
                is RequestTimeoutException,
                is SocketTimeoutException -> return ReflectionErrorKind.TIMEOUT

                is InvalidAPIKeyException,
                is ServiceDisabledException,
                is APINotConfiguredException,
                is PermissionMissingException -> return ReflectionErrorKind.SERVICE_AUTH

                is QuotaExceededException -> return ReflectionErrorKind.QUOTA

                is PromptBlockedException,
                is ContentBlockedException,
                is ResponseStoppedException -> return ReflectionErrorKind.BLOCKED

                is UnsupportedUserLocationException,
                is InvalidLocationException -> return ReflectionErrorKind.REGION_UNAVAILABLE

                is UnknownHostException,
                is ConnectException,
                is NoRouteToHostException,
                is PortUnreachableException,
                is SocketException,
                is SSLException -> return ReflectionErrorKind.NETWORK
            }
        }

        val serverError = chain.filterIsInstance<ServerException>().firstOrNull()
        if (serverError != null) {
            return classifyServerMessage(serverError.message.orEmpty())
        }

        val combinedLower = chain.joinToString(" ") { it.message.orEmpty() }.lowercase()
        if ("default firebaseapp is not initialized" in combinedLower) {
            return ReflectionErrorKind.NOT_CONFIGURED
        }
        classifyFromMessage(combinedLower)?.let { return it }

        if (chain.any { it is IOException }) {
            return ReflectionErrorKind.NETWORK
        }
        if (chain.any { it is FirebaseAIException }) {
            return ReflectionErrorKind.UNKNOWN_SERVICE
        }
        return ReflectionErrorKind.UNKNOWN_SERVICE
    }

    private fun classifyServerMessage(rawMessage: String): ReflectionErrorKind {
        val lower = rawMessage.lowercase()
        classifyFromMessage(lower)?.let { return it }
        return ReflectionErrorKind.SERVER_UNAVAILABLE
    }

    private fun classifyFromMessage(lower: String): ReflectionErrorKind? {
        if (AUTH_OR_APP_CHECK_PHRASES.any { it in lower } ||
            Regex("\\b(?:401|403)\\b").containsMatchIn(lower)
        ) {
            return ReflectionErrorKind.SERVICE_AUTH
        }
        if (QUOTA_PHRASES.any { it in lower } || Regex("\\b429\\b").containsMatchIn(lower)) {
            return ReflectionErrorKind.QUOTA
        }
        if (INVALID_REQUEST_PHRASES.any { it in lower } ||
            Regex("\\b(?:400|404)\\b").containsMatchIn(lower)
        ) {
            return ReflectionErrorKind.INVALID_REQUEST
        }
        if (TRANSIENT_SERVER_ERROR_PHRASES.any { it in lower } ||
            Regex("\\b(?:500|502|503|504)\\b").containsMatchIn(lower)
        ) {
            return ReflectionErrorKind.SERVER_UNAVAILABLE
        }
        return null
    }

    /**
     * Produces a safe diagnostic summary without ever emitting API keys,
     * App Check tokens, or full raw server payloads to logcat.
     */
    fun safeDiagnosticSummary(error: Throwable, kind: ReflectionErrorKind): String {
        val chain = causeChain(error)
        val status = chain.firstNotNullOfOrNull {
            HTTP_STATUS_REGEX.find(it.message.orEmpty())?.groupValues?.get(1)
        } ?: "none"
        val isAppCheckRelated = chain.any {
            val lower = it.message.orEmpty().lowercase()
            "app check" in lower || "appcheck" in lower || "attestation" in lower
        }
        val rootCause = chain.last()::class.java.simpleName
        return "kind=${kind.name} type=${error::class.java.simpleName} root=$rootCause http=$status appCheck=$isAppCheckRelated"
    }
}

sealed interface ReflectionUiState {
    data object Idle : ReflectionUiState
    data object Loading : ReflectionUiState
    data class Streaming(val text: String) : ReflectionUiState
    data class Success(val text: String) : ReflectionUiState
    data class Error(
        val message: String,
        val errorKind: ReflectionErrorKind? = null,
        val canRetry: Boolean = true
    ) : ReflectionUiState
}

class ReflectionViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        internal fun buildSystemPromptText(language: AppLanguage): String {
            if (language == AppLanguage.TAMIL) {
                return "நீங்கள் 'காதல் ஓலைச்சுவடி' செயலியின் தமிழ் இலக்கிய வழிகாட்டி. " +
                    "பயனரின் காதல், பிரிவு, ஏக்கம், ஊடல், நினைவுகள் அல்லது திருக்குறள் காமத்துப்பால் தொடர்பான கேள்விகளுக்கு " +
                    "மிக எளிய, இனிமையான, தூய நவீன தமிழில் மட்டும் ஆழ்ந்த சிந்தனையும் ஆறுதலும் வழங்குங்கள். " +
                    "ஆங்கிலச் சொற்களையோ ஆங்கில எழுத்துக்களையோ ஒருபோதும் பயன்படுத்தாதீர்கள். " +
                    "மூலத் திருக்குறளை மாற்றவோ புதிதாகக் குறள் இயற்றவோ கூடாது; நீங்கள் எழுதுவது புதிய இலக்கிய விளக்கமாக மட்டுமே இருக்க வேண்டும்."
            }
            return "You are the literary guide for the 'Kaadhal Olaichuvadi' (Kaadhal Thirukkural) app. " +
                "Respond STRICTLY and ONLY in ${language.englishName} (${language.nativeName}, code=${language.code}) " +
                "using its standard native Unicode script. " +
                "Never fall back to English or Tamil for the commentary (except when briefly quoting the preserved original Tamil couplet verbatim). " +
                "Offer warm, thoughtful, accessible literary reflection and emotional solace grounded in the user's question or Kural. " +
                "Never alter or fabricate an original Tamil Kural verse; present your response strictly as new literary commentary."
        }

        internal fun buildKuralReflectionQuestion(
            kural: KuralEntity,
            language: AppLanguage
        ): String {
            if (language == AppLanguage.TAMIL) {
                return "திருக்குறள் எண் ${kural.kuralNumber} (அதிகாரம்: ${kural.chapterName}) — " +
                    "\"${kural.line1} / ${kural.line2}\" என்பதன் ஆழ்ந்த வாழ்வியல் மற்றும் உளவியல் சிந்தனையை " +
                    "எளிய தூய தமிழில் விளக்குங்கள்."
            }
            return "Provide a deep literary and emotional reflection in ${language.englishName} (${language.nativeName}) " +
                "for Kural #${kural.kuralNumber} (Original Tamil chapter: ${kural.chapterName}): " +
                "\"${kural.line1} / ${kural.line2}\". " +
                "Original Tamil meaning reference: ${kural.meaning}. " +
                "Write your entire reflection strictly in ${language.englishName} (${language.nativeName}) script."
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        language: AppLanguage
    ): GenerativeModel {
        ensureFirebaseInitialized(getApplication())
        return Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(buildSystemPromptText(language))
        }
    )
    }

    private val modelCache = mutableMapOf<String, GenerativeModel>()

    private fun getModel(useFallback: Boolean, language: AppLanguage): GenerativeModel {
        val modelName = if (useFallback) REFLECTION_FALLBACK_MODEL else REFLECTION_PRIMARY_MODEL
        val level = if (useFallback) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val cacheKey = "${language.code}::$modelName"
        return synchronized(modelCache) {
            modelCache.getOrPut(cacheKey) {
                createModel(modelName = modelName, level = level, language = language)
            }
        }
    }

    private val _uiState = MutableStateFlow<ReflectionUiState>(ReflectionUiState.Idle)
    val uiState: StateFlow<ReflectionUiState> = _uiState.asStateFlow()

    private val _promptText = MutableStateFlow("")
    val promptText: StateFlow<String> = _promptText.asStateFlow()

    private var activeJob: Job? = null
    private var lastSubmittedPrompt: String? = null
    private var lastSubmittedLanguage: AppLanguage = AppLanguage.TAMIL

    internal var primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS
    internal var fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS
    internal var networkChecker: (Context) -> Boolean = ::defaultIsNetworkAvailable
    internal var streamRunner: suspend (
        prompt: String,
        useFallback: Boolean,
        onChunk: (String) -> Unit
    ) -> String = { prompt, useFallback, onChunk ->
        val model = getModel(useFallback = useFallback, language = lastSubmittedLanguage)
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onChunk(buffer.toString())
            }
        }
        buffer.toString()
    }

    fun updatePrompt(text: String) {
        _promptText.value = text
    }

    fun reflectOnKural(kural: KuralEntity, language: AppLanguage = AppLanguage.TAMIL) {
        lastSubmittedLanguage = language
        val question = buildKuralReflectionQuestion(kural, language)
        _promptText.value = if (language == AppLanguage.TAMIL) {
            "குறள் ${kural.kuralNumber} — ஆழ்ந்த இலக்கியச் சிந்தனை"
        } else {
            "Kural ${kural.kuralNumber} — ${language.nativeName}"
        }
        submitQuery(question, language)
    }

    fun submitUserQuery(language: AppLanguage = AppLanguage.TAMIL) {
        val query = _promptText.value.trim()
        if (query.isEmpty()) return
        submitQuery(query, language)
    }

    fun retryLastQuery(language: AppLanguage = lastSubmittedLanguage) {
        val query = lastSubmittedPrompt?.trim().takeUnless { it.isNullOrEmpty() }
            ?: _promptText.value.trim()
        if (query.isEmpty()) return
        submitQuery(query, language)
    }

    fun clearReflection() {
        activeJob?.cancel()
        activeJob = null
        lastSubmittedPrompt = null
        _uiState.value = ReflectionUiState.Idle
    }

    private fun defaultIsNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun submitQuery(prompt: String, language: AppLanguage = lastSubmittedLanguage) {
        val context = getApplication<Application>()
        lastSubmittedPrompt = prompt
        lastSubmittedLanguage = language
        activeJob?.cancel()

        if (!networkChecker(context)) {
            Log.w(TAG, "Reflection blocked: device reports no active internet capability.")
            _uiState.value = ReflectionUiState.Error(
                message = context.getString(ReflectionErrorKind.OFFLINE.messageRes),
                errorKind = ReflectionErrorKind.OFFLINE,
                canRetry = true
            )
            return
        }

        val job = viewModelScope.launch {
            _uiState.value = ReflectionUiState.Loading
            try {
                val fullText = runWithFallback(prompt) { accumulated ->
                    _uiState.value = ReflectionUiState.Streaming(accumulated)
                }
                if (fullText.isNotBlank()) {
                    _uiState.value = ReflectionUiState.Success(fullText)
                } else {
                    _uiState.value = ReflectionUiState.Error(
                        message = context.getString(ReflectionErrorKind.EMPTY_RESPONSE.messageRes),
                        errorKind = ReflectionErrorKind.EMPTY_RESPONSE,
                        canRetry = true
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(
                    TAG,
                    "Reflection timed out after fallback: ${
                        ReflectionErrorClassifier.safeDiagnosticSummary(e, ReflectionErrorKind.TIMEOUT)
                    }"
                )
                _uiState.value = ReflectionUiState.Error(
                    message = context.getString(ReflectionErrorKind.TIMEOUT.messageRes),
                    errorKind = ReflectionErrorKind.TIMEOUT,
                    canRetry = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val kind = ReflectionErrorClassifier.classify(e)
                Log.e(
                    TAG,
                    "Reflection generation failed: ${ReflectionErrorClassifier.safeDiagnosticSummary(e, kind)}"
                )
                _uiState.value = ReflectionUiState.Error(
                    message = context.getString(kind.messageRes),
                    errorKind = kind,
                    canRetry = kind != ReflectionErrorKind.REGION_UNAVAILABLE &&
                        kind != ReflectionErrorKind.NOT_CONFIGURED
                )
            }
        }
        activeJob = job
    }

    private suspend fun runWithFallback(
        prompt: String,
        onChunk: (String) -> Unit
    ): String {
        try {
            return withTimeout(primaryTimeoutMs) {
                streamRunner(prompt, false, onChunk)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(
                TAG,
                "Primary model ($REFLECTION_PRIMARY_MODEL) timed out after ${primaryTimeoutMs}ms; falling back"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!ReflectionErrorClassifier.isTransientAiFailure(e)) {
                throw e
            }
            val kind = ReflectionErrorClassifier.classify(e)
            Log.w(
                TAG,
                "Primary model ($REFLECTION_PRIMARY_MODEL) hit transient error; falling back: ${
                    ReflectionErrorClassifier.safeDiagnosticSummary(e, kind)
                }"
            )
        }
        _uiState.value = ReflectionUiState.Loading
        return withTimeout(fallbackTimeoutMs) {
            streamRunner(prompt, true, onChunk)
        }
    }

    override fun onCleared() {
        activeJob?.cancel()
        super.onCleared()
    }
}

