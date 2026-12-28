package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AiAttachedImage
import com.example.data.AiChatRole
import com.example.data.AiChatTurn
import com.example.data.AppLanguage
import com.example.data.FirebaseKaadhalAiChatRepository
import com.example.data.GroundingResult
import com.example.data.KaadhalAiChatRepository
import com.example.data.KuralEntity
import com.example.data.KuralGroundingRetriever
import com.example.share.AiKuralCardGenerator
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "KaadhalAiViewModel"
private const val MAX_IMAGE_DIMENSION_PX = 1280
private const val JPEG_QUALITY = 84

data class KaadhalAiMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: AiChatRole,
    val text: String,
    val isStreaming: Boolean = false,
    val attachedImageUri: String? = null,
    val groundedKural: KuralEntity? = null,
    val generatedCardPath: String? = null,
    val isGeneratingCard: Boolean = false,
    val cardStatusMessage: String? = null
)

data class KaadhalAiUiState(
    val messages: List<KaadhalAiMessage> = emptyList(),
    val inputText: String = "",
    val isSending: Boolean = false,
    val errorMessage: String? = null,
    val errorKind: ReflectionErrorKind? = null,
    val canRetry: Boolean = false,
    val lastFailedPrompt: String? = null,
    val attachedImage: AiAttachedImage? = null,
    val attachedImageUri: String? = null,
    val isProcessingImage: Boolean = false
)

class KaadhalAiViewModel(
    application: Application,
    private val repository: KaadhalAiChatRepository = FirebaseKaadhalAiChatRepository(),
    private val groundingRetriever: KuralGroundingRetriever = KuralGroundingRetriever(application.applicationContext)
) : AndroidViewModel(application) {

    class Factory(
        private val application: Application,
        private val repository: KaadhalAiChatRepository = FirebaseKaadhalAiChatRepository(),
        private val groundingRetriever: KuralGroundingRetriever = KuralGroundingRetriever(application.applicationContext)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KaadhalAiViewModel(application, repository, groundingRetriever) as T
        }
    }

    private val _uiState = MutableStateFlow(KaadhalAiUiState())
    val uiState: StateFlow<KaadhalAiUiState> = _uiState.asStateFlow()

    internal var networkChecker: (Context) -> Boolean = ::defaultIsNetworkAvailable

    private var activeJob: Job? = null
    private var lastSubmittedLanguage: AppLanguage = AppLanguage.TAMIL
    private var lastFailedImage: AiAttachedImage? = null
    private var lastFailedImageUri: String? = null

    fun updateInput(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun attachImageFromUri(uri: Uri) {
        if (_uiState.value.isProcessingImage) return
        _uiState.update { it.copy(isProcessingImage = true, errorMessage = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                loadAndCompressImage(getApplication(), uri)
            }
            result.onSuccess { image ->
                _uiState.update {
                    it.copy(
                        attachedImage = image,
                        attachedImageUri = uri.toString(),
                        isProcessingImage = false,
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                Log.e(TAG, "Failed to read attached photo (type=${error::class.java.simpleName})")
                _uiState.update {
                    it.copy(
                        attachedImage = null,
                        attachedImageUri = null,
                        isProcessingImage = false,
                        errorMessage = "படத்தைப் படிக்க முடியவில்லை. வேறொரு JPG அல்லது PNG படத்தைத் தேர்ந்தெடுக்கவும்.",
                        canRetry = false
                    )
                }
            }
        }
    }

    fun clearAttachedImage() {
        _uiState.update {
            it.copy(attachedImage = null, attachedImageUri = null)
        }
    }

    fun sendCurrentInput(language: AppLanguage) {
        val currentState = _uiState.value
        val message = currentState.inputText.trim()
        val image = currentState.attachedImage
        val imageUri = currentState.attachedImageUri
        if ((message.isEmpty() && image == null) || currentState.isSending) return
        val promptText = message.ifBlank {
            "இந்தப் படத்தை ஆராய்ந்து பொருத்தமான திருக்குறளுடன் விளக்கவும்."
        }
        _uiState.update {
            it.copy(
                inputText = "",
                attachedImage = null,
                attachedImageUri = null
            )
        }
        sendMessage(
            text = promptText,
            language = language,
            attachedImage = image,
            attachedImageUri = imageUri
        )
    }

    fun sendSuggestedPrompt(prompt: String, language: AppLanguage) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _uiState.value.isSending) return
        sendMessage(trimmed, language)
    }

    fun retryLastMessage(language: AppLanguage = lastSubmittedLanguage) {
        val failed = _uiState.value.lastFailedPrompt?.trim() ?: return
        if (failed.isEmpty() || _uiState.value.isSending) return
        sendMessage(
            text = failed,
            language = language,
            appendUserBubble = false,
            attachedImage = lastFailedImage,
            attachedImageUri = lastFailedImageUri
        )
    }

    fun generateCardForMessage(messageId: String, language: AppLanguage) {
        val target = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return
        if (target.isGeneratingCard || target.isStreaming || target.text.isBlank()) return

        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(isGeneratingCard = true, cardStatusMessage = null)
                    } else {
                        msg
                    }
                }
            )
        }

        viewModelScope.launch {
            val result = AiKuralCardGenerator.generateAndCacheCard(
                context = getApplication(),
                messageId = messageId,
                kural = target.groundedKural,
                aiReply = target.text,
                language = language
            )
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map { msg ->
                        if (msg.id == messageId) {
                            result.fold(
                                onSuccess = { file ->
                                    msg.copy(
                                        generatedCardPath = file.absolutePath,
                                        isGeneratingCard = false,
                                        cardStatusMessage = null
                                    )
                                },
                                onFailure = {
                                    msg.copy(
                                        isGeneratingCard = false,
                                        cardStatusMessage = "படம் உருவாக்க முடியவில்லை. மீண்டும் முயற்சிக்கவும்."
                                    )
                                }
                            )
                        } else {
                            msg
                        }
                    }
                )
            }
        }
    }

    fun saveCardToGallery(messageId: String) {
        val target = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return
        val path = target.generatedCardPath ?: return
        viewModelScope.launch {
            val result = AiKuralCardGenerator.saveCardToGallery(
                context = getApplication(),
                sourceFile = File(path),
                displayName = "Kaadhal_AI_${target.groundedKural?.kuralNumber ?: "card"}_${System.currentTimeMillis()}.png"
            )
            val status = result.fold(
                onSuccess = { "படம் கேலரியில் (Pictures/KaadhalOlaichuvadi) சேமிக்கப்பட்டது!" },
                onFailure = { "சேமிக்க முடியவில்லை. பகிர் பொத்தானைப் பயன்படுத்தவும்." }
            )
            updateCardStatus(messageId, status)
        }
    }

    fun shareCard(messageId: String, language: AppLanguage) {
        val target = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return
        val path = target.generatedCardPath ?: return
        val quote = AiKuralCardGenerator.extractCardQuote(target.text)
        val result = AiKuralCardGenerator.shareCardFile(
            context = getApplication(),
            file = File(path),
            kural = target.groundedKural,
            aiQuote = quote,
            language = language
        )
        if (result.isFailure) {
            updateCardStatus(messageId, "படம் பகிர முடியவில்லை. மீண்டும் முயற்சிக்கவும்.")
        }
    }

    private fun updateCardStatus(messageId: String, status: String?) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) msg.copy(cardStatusMessage = status) else msg
                }
            )
        }
    }

    fun dismissError() {
        _uiState.update {
            it.copy(errorMessage = null, errorKind = null, canRetry = false)
        }
    }

    fun clearChat() {
        activeJob?.cancel()
        activeJob = null
        lastFailedImage = null
        lastFailedImageUri = null
        _uiState.value = KaadhalAiUiState()
    }

    private fun sendMessage(
        text: String,
        language: AppLanguage,
        appendUserBubble: Boolean = true,
        attachedImage: AiAttachedImage? = null,
        attachedImageUri: String? = null
    ) {
        val context = getApplication<Application>()
        lastSubmittedLanguage = language
        activeJob?.cancel()

        val priorHistory = _uiState.value.messages
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .let { list ->
                if (!appendUserBubble && list.lastOrNull()?.role == AiChatRole.USER && list.lastOrNull()?.text == text) {
                    list.dropLast(1)
                } else {
                    list
                }
            }
            .map { AiChatTurn(role = it.role, text = it.text) }

        val updatedWithUser = if (appendUserBubble) {
            _uiState.value.messages + KaadhalAiMessage(
                role = AiChatRole.USER,
                text = text,
                attachedImageUri = attachedImageUri
            )
        } else {
            _uiState.value.messages
        }

        if (!networkChecker(context)) {
            Log.w(TAG, "AI Chat blocked: device reports no active internet connection.")
            lastFailedImage = attachedImage
            lastFailedImageUri = attachedImageUri
            _uiState.update {
                it.copy(
                    messages = updatedWithUser,
                    isSending = false,
                    errorMessage = context.getString(ReflectionErrorKind.OFFLINE.messageRes),
                    errorKind = ReflectionErrorKind.OFFLINE,
                    canRetry = true,
                    lastFailedPrompt = text
                )
            }
            return
        }

        val assistantId = UUID.randomUUID().toString()
        val streamingPlaceholder = KaadhalAiMessage(
            id = assistantId,
            role = AiChatRole.ASSISTANT,
            text = "",
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                messages = updatedWithUser + streamingPlaceholder,
                isSending = true,
                errorMessage = null,
                errorKind = null,
                canRetry = false,
                lastFailedPrompt = null
            )
        }

        val autoGenerateCard = AiKuralCardGenerator.wantsGeneratedCard(text)

        val job = viewModelScope.launch {
            try {
                val grounding: GroundingResult = runCatching {
                    groundingRetriever.retrieveRelevant(text, maxMatches = 5)
                }.getOrDefault(GroundingResult.EMPTY)

                val reply = repository.sendMessageStream(
                    userMessage = text,
                    history = priorHistory,
                    language = language,
                    groundingContext = grounding.formattedContext,
                    attachedImage = attachedImage
                ) { accumulated ->
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantId) {
                                    msg.copy(
                                        text = accumulated,
                                        isStreaming = true,
                                        groundedKural = grounding.primaryKural
                                    )
                                } else {
                                    msg
                                }
                            }
                        )
                    }
                }

                if (reply.isNotBlank()) {
                    lastFailedImage = null
                    lastFailedImageUri = null
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantId) {
                                    msg.copy(
                                        text = reply,
                                        isStreaming = false,
                                        groundedKural = grounding.primaryKural
                                    )
                                } else {
                                    msg
                                }
                            },
                            isSending = false,
                            errorMessage = null,
                            errorKind = null,
                            canRetry = false,
                            lastFailedPrompt = null
                        )
                    }
                    if (autoGenerateCard) {
                        generateCardForMessage(assistantId, language)
                    }
                } else {
                    lastFailedImage = attachedImage
                    lastFailedImageUri = attachedImageUri
                    failAssistantMessage(
                        assistantId = assistantId,
                        failedPrompt = text,
                        kind = ReflectionErrorKind.EMPTY_RESPONSE,
                        canRetry = true
                    )
                }
            } catch (e: TimeoutCancellationException) {
                lastFailedImage = attachedImage
                lastFailedImageUri = attachedImageUri
                Log.e(
                    TAG,
                    "AI Chat timed out: " +
                        ReflectionErrorClassifier.safeDiagnosticSummary(e, ReflectionErrorKind.TIMEOUT)
                )
                failAssistantMessage(
                    assistantId = assistantId,
                    failedPrompt = text,
                    kind = ReflectionErrorKind.TIMEOUT,
                    canRetry = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastFailedImage = attachedImage
                lastFailedImageUri = attachedImageUri
                val kind = ReflectionErrorClassifier.classify(e)
                Log.e(
                    TAG,
                    "AI Chat failed: " + ReflectionErrorClassifier.safeDiagnosticSummary(e, kind)
                )
                failAssistantMessage(
                    assistantId = assistantId,
                    failedPrompt = text,
                    kind = kind,
                    canRetry = kind != ReflectionErrorKind.REGION_UNAVAILABLE &&
                        kind != ReflectionErrorKind.NOT_CONFIGURED
                )
            }
        }
        activeJob = job
    }

    private fun failAssistantMessage(
        assistantId: String,
        failedPrompt: String,
        kind: ReflectionErrorKind,
        canRetry: Boolean
    ) {
        val context = getApplication<Application>()
        _uiState.update { state ->
            state.copy(
                messages = state.messages.filterNot { it.id == assistantId && it.isStreaming },
                isSending = false,
                errorMessage = context.getString(kind.messageRes),
                errorKind = kind,
                canRetry = canRetry,
                lastFailedPrompt = failedPrompt
            )
        }
    }

    private fun loadAndCompressImage(context: Context, uri: Uri): Result<AiAttachedImage> = runCatching {
        val resolver = context.contentResolver
        val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open image stream.")
        check(rawBytes.isNotEmpty()) { "Selected image is empty." }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unsupported image format." }

        var sampleSize = 1
        while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > MAX_IMAGE_DIMENSION_PX) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: error("Failed to decode image.")

        val outStream = ByteArrayOutputStream()
        try {
            decoded.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outStream)
        } finally {
            decoded.recycle()
        }
        val compressed = outStream.toByteArray()
        val mime = resolver.getType(uri).orEmpty().ifBlank { "image/jpeg" }
        AiAttachedImage(
            bytes = compressed,
            mimeType = if (mime.startsWith("image/")) "image/jpeg" else "image/jpeg",
            displayName = uri.lastPathSegment.orEmpty()
        )
    }

    private fun defaultIsNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCleared() {
        activeJob?.cancel()
        super.onCleared()
    }
}
