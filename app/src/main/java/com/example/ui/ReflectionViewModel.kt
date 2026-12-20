package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.KuralEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "ReflectionViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface ReflectionUiState {
    data object Idle : ReflectionUiState
    data object Loading : ReflectionUiState
    data class Streaming(val text: String) : ReflectionUiState
    data class Success(val text: String) : ReflectionUiState
    data class Error(val message: String) : ReflectionUiState
}

class ReflectionViewModel(application: Application) : AndroidViewModel(application) {

    private val systemPrompt = content {
        text(
            "நீங்கள் 'காதல் ஓலைச்சுவடி' செயலியின் தமிழ் இலக்கிய வழிகாட்டி. " +
                "பயனரின் காதல், பிரிவு, ஏக்கம், ஊடல், நினைவுகள் அல்லது திருக்குறள் காமத்துப்பால் தொடர்பான கேள்விகளுக்கு " +
                "மிக எளிய, இனிமையான, தூய நவீன தமிழில் மட்டும் ஆழ்ந்த சிந்தனையும் ஆறுதலும் வழங்குங்கள். " +
                "ஆங்கிலச் சொற்களையோ ஆங்கில எழுத்துக்களையோ ஒருபோதும் பயன்படுத்தாதீர்கள். " +
                "மூலத் திருக்குறளை மாற்றவோ புதிதாகக் குறள் இயற்றவோ கூடாது; நீங்கள் எழுதுவது புதிய இலக்கிய விளக்கமாக மட்டுமே இருக்க வேண்டும்."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-3.8-flash", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<ReflectionUiState>(ReflectionUiState.Idle)
    val uiState: StateFlow<ReflectionUiState> = _uiState.asStateFlow()

    private val _promptText = MutableStateFlow("")
    val promptText: StateFlow<String> = _promptText.asStateFlow()

    fun updatePrompt(text: String) {
        _promptText.value = text
    }

    fun reflectOnKural(kural: KuralEntity) {
        val question =
            "திருக்குறள் எண் ${kural.kuralNumber} (அதிகாரம்: ${kural.chapterName}) — " +
                "\"${kural.line1} / ${kural.line2}\" என்பதன் ஆழ்ந்த வாழ்வியல் மற்றும் உளவியல் சிந்தனையை " +
                "எளிய தூய தமிழில் விளக்குங்கள்."
        _promptText.value = "குறள் ${kural.kuralNumber} — ஆழ்ந்த இலக்கியச் சிந்தனை"
        submitQuery(question)
    }

    fun submitUserQuery() {
        val query = _promptText.value.trim()
        if (query.isEmpty()) return
        submitQuery(query)
    }

    fun clearReflection() {
        _uiState.value = ReflectionUiState.Idle
    }

    private fun isNetworkAvailable(context: android.content.Context): Boolean {
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
            as? android.net.ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun submitQuery(prompt: String) {
        val context = getApplication<Application>()
        if (!isNetworkAvailable(context)) {
            _uiState.value = ReflectionUiState.Error(
                context.getString(R.string.reflection_error_offline)
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = ReflectionUiState.Loading
            try {
                val fullText = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.value = ReflectionUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (fullText.isNotBlank()) {
                    _uiState.value = ReflectionUiState.Success(fullText)
                } else {
                    _uiState.value = ReflectionUiState.Error(
                        context.getString(R.string.reflection_error_empty)
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Reflection timed out after fallback attempt", e)
                _uiState.value = ReflectionUiState.Error(
                    context.getString(R.string.reflection_error_timeout)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reflection generation failed", e)
                _uiState.value = ReflectionUiState.Error(
                    context.getString(R.string.reflection_error_network)
                )
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
