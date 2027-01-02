package com.example.data

import android.graphics.BitmapFactory
import android.util.Log
import com.example.ensureFirebaseInitialized
import com.example.ui.ReflectionErrorClassifier
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

internal const val KAADHAL_AI_PRIMARY_MODEL = "gemini-4-hydrogen"
internal const val KAADHAL_AI_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val TAG = "KaadhalAiChatRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_TURNS = 20
internal const val MAX_INLINE_IMAGE_BYTES = 18 * 1024 * 1024 // Safely below 20 MB Gemini limit

enum class AiChatRole {
    USER,
    ASSISTANT
}

data class AiChatTurn(
    val role: AiChatRole,
    val text: String
)

data class AiAttachedImage(
    val bytes: ByteArray,
    val mimeType: String = "image/jpeg",
    val displayName: String = ""
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AiAttachedImage) return false
        return bytes.contentEquals(other.bytes) &&
            mimeType == other.mimeType &&
            displayName == other.displayName
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + displayName.hashCode()
        return result
    }
}

interface KaadhalAiChatRepository {
    suspend fun sendMessageStream(
        userMessage: String,
        history: List<AiChatTurn>,
        language: AppLanguage,
        groundingContext: String = "",
        attachedImage: AiAttachedImage? = null,
        onChunk: (String) -> Unit
    ): String
}
internal object KaadhalAiPrompts {

    fun buildSystemInstruction(language: AppLanguage): String {
        val languageDirective = when (language) {
            AppLanguage.TAMIL ->
                "எப்போதும் தெளிவான, இனிமையான நவீன தமிழில் பதிலளிக்கவும். தேவைப்பட்டால் மட்டுமே ஆங்கிலத் தொழில்நுட்பச் சொற்களைப் பயன்படுத்தலாம்."
            AppLanguage.TANGLISH ->
                "Always reply strictly in natural, warm conversational Tanglish " +
                    "(Tamil words written clearly using English/Roman letters only). " +
                    "Do not switch to Tamil Unicode script except if briefly quoting an original Kural."
            else ->
                "Always reply STRICTLY in ${language.englishName} (${language.nativeName}, code=${language.code}) " +
                    "using its standard native Unicode script."
        }

        return """
            You are a versatile, intelligent, warm, and creative all-purpose AI assistant inside the 'Kaadhal Olaichuvadi' (Kaadhal Thirukkural) Android app.

            LANGUAGE RULE (HIGHEST PRIORITY):
            $languageDirective

            CORE BEHAVIOR:
            - You can help the user with ANYTHING they ask: general knowledge, creative writing, Tamil songs, poetry, stories, coding, daily life advice, explanations, translations, brainstorming, and more.
            - NEVER refuse a request by saying you can only answer about the 2,660 Kurals.
            - When the user asks about Thirukkural (either காதல் திருக்குறள் by சு. கோவிந்தராஜன் / Govindharaj or திருவள்ளுவர் திருக்குறள்), answer accurately using the verified local Kurals provided in context.
            - For all other topics, answer directly, helpfully, and creatively WITHOUT forcing a Kural unless the user asks for one or it genuinely adds value.

            PHOTO & MULTIMODAL ANALYSIS:
            - When the user attaches an image, carefully analyze what is in the image (objects, text, scene, colors, mood, people, or problem shown) and respond directly to the user's request about that image.
            - Only connect the image to a Kural if the user asks for a Kural or poetic reflection.

            INTEGRITY & SAFETY RULES:
            - When VERIFIED LOCAL KURALS are provided and relevant, quote ONLY those exact Tamil couplets verbatim. Never fabricate a fake Thirukkural couplet.
            - Keep responses clear, well-structured, and easy to read on mobile.
            - Be kind, respectful, and supportive. If a user expresses severe distress or self-harm, respond with compassion and encourage reaching out to a trusted person or professional helpline.
        """.trimIndent()
    }

    fun buildAugmentedUserPrompt(
        userMessage: String,
        groundingContext: String,
        hasAttachedImage: Boolean
    ): String = buildString {
        if (groundingContext.isNotBlank()) {
            appendLine(groundingContext)
            appendLine()
        }
        if (hasAttachedImage) {
            appendLine("[User attached an image. Analyze the image accurately and respond directly to the user's request.]")
        }
        appendLine("USER MESSAGE:")
        append(userMessage.ifBlank { "இந்தப் படத்தில் என்ன இருக்கிறது என்பதைத் தெளிவாக விவரிக்கவும்." })
    }
}



class FirebaseKaadhalAiChatRepository(
    private val primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
    private val fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS
) : KaadhalAiChatRepository {

    private val modelCache = mutableMapOf<String, GenerativeModel>()

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        language: AppLanguage
    ): GenerativeModel {
        ensureFirebaseInitialized()
        return Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(KaadhalAiPrompts.buildSystemInstruction(language))
        }
    )
    }

    private fun getModel(useFallback: Boolean, language: AppLanguage): GenerativeModel {
        val modelName = if (useFallback) KAADHAL_AI_FALLBACK_MODEL else KAADHAL_AI_PRIMARY_MODEL
        val level = if (useFallback) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val cacheKey = "${language.code}::$modelName"
        return synchronized(modelCache) {
            modelCache.getOrPut(cacheKey) {
                createModel(modelName = modelName, level = level, language = language)
            }
        }
    }

    override suspend fun sendMessageStream(
        userMessage: String,
        history: List<AiChatTurn>,
        language: AppLanguage,
        groundingContext: String,
        attachedImage: AiAttachedImage?,
        onChunk: (String) -> Unit
    ): String {
        val firebaseHistory: List<Content> = history
            .takeLast(MAX_HISTORY_TURNS)
            .filter { it.text.isNotBlank() }
            .map { turn ->
                val role = if (turn.role == AiChatRole.USER) "user" else "model"
                content(role) { text(turn.text) }
            }

        val augmentedPrompt = KaadhalAiPrompts.buildAugmentedUserPrompt(
            userMessage = userMessage,
            groundingContext = groundingContext,
            hasAttachedImage = attachedImage != null
        )

        val decodedBitmap = if (attachedImage != null) {
            require(attachedImage.bytes.size <= MAX_INLINE_IMAGE_BYTES) {
                "Attached image exceeds the inline payload size limit."
            }
            BitmapFactory.decodeByteArray(attachedImage.bytes, 0, attachedImage.bytes.size)
                ?: throw IllegalArgumentException("Unable to decode the selected image.")
        } else {
            null
        }

        val userContent: Content = content("user") {
            if (decodedBitmap != null) {
                image(decodedBitmap)
            }
            text(augmentedPrompt)
        }

        return try {
            runWithFallback(language = language) { model ->
                val buffer = StringBuilder()
                val stream = if (firebaseHistory.isEmpty()) {
                    model.generateContentStream(userContent)
                } else {
                    model.startChat(history = firebaseHistory).sendMessageStream(userContent)
                }
                stream.collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onChunk(buffer.toString())
                    }
                }
                buffer.toString()
            }
        } finally {
            decodedBitmap?.recycle()
        }
    }

    private suspend fun runWithFallback(
        language: AppLanguage,
        block: suspend (GenerativeModel) -> String
    ): String {
        try {
            return withTimeout(primaryTimeoutMs) {
                block(getModel(useFallback = false, language = language))
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($KAADHAL_AI_PRIMARY_MODEL) timed out; falling back")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!ReflectionErrorClassifier.isTransientAiFailure(e)) {
                throw e
            }
            val kind = ReflectionErrorClassifier.classify(e)
            Log.w(
                TAG,
                "Primary model ($KAADHAL_AI_PRIMARY_MODEL) hit transient error; falling back: " +
                    ReflectionErrorClassifier.safeDiagnosticSummary(e, kind)
            )
        }
        return withTimeout(fallbackTimeoutMs) {
            block(getModel(useFallback = true, language = language))
        }
    }
}
