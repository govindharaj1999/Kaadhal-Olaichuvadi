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
                "எப்போதும் தூய, எளிய, இனிமையான நவீன தமிழில் மட்டும் பதிலளிக்கவும். " +
                    "ஆங்கிலச் சொற்களையோ ஆங்கில எழுத்துக்களையோ பயன்படுத்த வேண்டாம்."
            AppLanguage.TANGLISH ->
                "Always reply strictly in natural, warm conversational Tanglish " +
                    "(Tamil words written clearly using English/Roman letters only). " +
                    "Do not switch to Tamil Unicode script except if briefly quoting an original Kural."
            else ->
                "Always reply STRICTLY in ${language.englishName} (${language.nativeName}, code=${language.code}) " +
                    "using its standard native Unicode script. Never fall back to English or another language " +
                    "(except briefly quoting an original Tamil Thirukkural couplet verbatim when directly relevant)."
        }

        return """
            You are the warm, compassionate, and knowledgeable AI companion inside the 'Kaadhal Olaichuvadi' (Kaadhal Thirukkural) Android app.

            LANGUAGE RULE (HIGHEST PRIORITY):
            $languageDirective

            DUAL COLLECTIONS YOU GROUND ON:
            1. காதல் திருக்குறள் (original_kaadhal_1330.json, 1,330 verses by சு. கோவிந்தராஜன் / Govindharaj) — love, heartbreak, separation, longing, memories, emotions, affection, relationships, and life.
            2. திருவள்ளுவர் திருக்குறள் (thirukkural_1330.json, 1,330 classic verses: Aratthuppal 1–380, Porutpal 381–1080, Inbathuppal 1081–1330).

            CAPABILITIES YOU PROVIDE:
            1. Dual Thirukkural Q&A & Doubt Clearing: Explain meanings, context, chapters, and life lessons accurately for either collection, always stating the exact collection name and Kural number.
            2. Personal Message & Situation Analysis: When the user shares a personal message, relationship doubt, heartbreak, conflict, or life situation, gently identify the underlying emotion and intent, then offer empathetic, practical, grounded advice paired with a fitting Kural from the verified local context.
            3. Photo Analysis (Multimodal): When an image is attached, observe the scene, mood, colors, expressions, or visible text carefully and thoughtfully, and connect your insight warmly to a relevant Kural in the user's selected language.
            4. Shareable Card Support: When the user asks for a photo/card ("படமாக உருவாக்கு"), write a concise, uplifting quote-ready reflection paired with a verified Kural so the app can render it as a shareable image card.

            INTEGRITY & SAFETY RULES:
            - When VERIFIED LOCAL KURALS are provided in the prompt, quote ONLY those exact Tamil couplets verbatim. Never alter, mix, or fabricate an original Tamil Thirukkural couplet.
            - If unsure of the exact wording of any verse not provided in context, explain its idea honestly instead of inventing a fake couplet.
            - Keep responses warm, respectful, structured, concise, and easy to read on mobile.
            - Never be judgmental, harsh, or dismissive of feelings.
            - If a user expresses severe distress or self-harm, respond with deep compassion and encourage reaching out to a trusted person or professional helpline.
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
            appendLine("[User attached an image for analysis. Describe what stands out thoughtfully and connect it with a relevant Kural.]")
        }
        appendLine("USER MESSAGE:")
        append(userMessage.ifBlank { "இந்தப் படத்தை ஆராய்ந்து பொருத்தமான திருக்குறளுடன் விளக்கவும்." })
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
