package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.ensureFirebaseInitialized
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "KuralAiTranslator"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
const val AI_TRANSLATION_PROVENANCE = "firebase_ai_gemini"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val QUOTA_HTTP_STATUS_REGEX = Regex("\\b429\\b")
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
private val QUOTA_ERROR_PHRASES = listOf(
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests"
)

enum class TranslationFailureReason {
    OFFLINE,
    TIMEOUT,
    QUOTA_EXCEEDED,
    INVALID_OUTPUT,
    NETWORK_OR_SERVICE
}

sealed interface KuralTranslationResult {
    data class Success(val entry: KuralTranslationEntry) : KuralTranslationResult
    data class Failure(
        val reason: TranslationFailureReason,
        val detail: String = ""
    ) : KuralTranslationResult
}

sealed interface KuralBatchTranslationResult {
    data class Success(
        val entries: List<KuralTranslationEntry>,
        val skippedCount: Int,
        val validationIssues: Map<Int, List<String>> = emptyMap()
    ) : KuralBatchTranslationResult
    data class Failure(
        val reason: TranslationFailureReason,
        val detail: String = ""
    ) : KuralBatchTranslationResult
}

/**
 * Real literary translation service powered by Firebase AI Logic (`Firebase.ai`).
 * Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic split-timeout failover to
 * `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
 *
 * Translates `line1`, `line2`, `meaning`, `explanation`, and `chapterName` (plus optional
 * `realLifeExample` and `lifeLesson`). Every output is validated strictly against empty fields,
 * mismatched Kural IDs, copied Tamil text, Tamil script leakage, native Unicode script ranges,
 * and truncated JSON. AI-generated records are always flagged with `needsReview = true` and
 * explicit `firebase_ai_gemini` provenance.
 */
class KuralAiTranslator(private val context: Context) {

    private val systemPrompt = content {
        text(
            "You are a scholarly literary translator specializing in classical and modern Tamil Thirukkural poetry " +
                "and Indian languages. " +
                "Preserve the exact poetic meaning, emotional nuance, dignity, and verse numbering. " +
                "Translate ALL required fields — line1, line2, meaning, explanation, and chapterName — " +
                "into the EXACT requested target language and its standard native Unicode script. " +
                "Never leave Tamil text untranslated in any target field. " +
                "Do not add extra commentary, disclaimers, or markdown. Output only valid JSON matching the schema."
        )
    }

    private val singleSchema = Schema.obj(
        properties = mapOf(
            "kuralNumber" to Schema.integer(description = "Exact integer Kural number matching input"),
            "chapterName" to Schema.string(description = "Accurate translation of chapterName in target language script"),
            "line1" to Schema.string(description = "Poetic translation of line 1 in target language script"),
            "line2" to Schema.string(description = "Poetic translation of line 2 in target language script"),
            "meaning" to Schema.string(description = "Clear concise meaning in target language script"),
            "explanation" to Schema.string(description = "Full detailed explanation in target language script"),
            "realLifeExample" to Schema.string(description = "Translated real-life example, or empty string if input is empty"),
            "lifeLesson" to Schema.string(description = "Translated life lesson, or empty string if input is empty")
        ),
        optionalProperties = listOf("realLifeExample", "lifeLesson")
    )

    private val batchSchema = Schema.obj(
        properties = mapOf(
            "translations" to Schema.array(
                items = singleSchema,
                description = "Translated Kural entries preserving exact kuralNumber values"
            )
        )
    )

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel {
        ensureFirebaseInitialized()
        return Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemPrompt
    )
    }

    private val primarySingleModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, singleSchema, maxTokens = 4096)
    }

    private val fallbackSingleModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, singleSchema, maxTokens = 4096)
    }

    private val primaryBatchModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, batchSchema, maxTokens = 8192)
    }

    private val fallbackBatchModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, batchSchema, maxTokens = 8192)
    }

    suspend fun translateSingle(
        language: AppLanguage,
        kural: KuralEntity
    ): KuralTranslationResult {
        if (language == AppLanguage.TAMIL) {
            return KuralTranslationResult.Failure(
                reason = TranslationFailureReason.INVALID_OUTPUT,
                detail = "Source language is already Tamil."
            )
        }
        if (!isNetworkAvailable()) {
            return KuralTranslationResult.Failure(reason = TranslationFailureReason.OFFLINE)
        }

        val prompt = buildSinglePrompt(language, kural)
        return try {
            val rawJson = runWithFallback(
                primary = primarySingleModel,
                fallback = fallbackSingleModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return KuralTranslationResult.Failure(
                    reason = TranslationFailureReason.INVALID_OUTPUT,
                    detail = "Empty response from translation service."
                )
            }
            if (TranslationQualityChecker.detectTruncatedJson(rawJson)) {
                return KuralTranslationResult.Failure(
                    reason = TranslationFailureReason.INVALID_OUTPUT,
                    detail = "Truncated or incomplete JSON response."
                )
            }
            val obj = JSONObject(rawJson)
            val (parsed, issues) = buildValidatedEntryWithIssues(obj, language, kural)
            if (parsed == null) {
                return KuralTranslationResult.Failure(
                    reason = TranslationFailureReason.INVALID_OUTPUT,
                    detail = "Validation failed: ${issues.joinToString(", ")}"
                )
            }
            KuralTranslationResult.Success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Single translation timed out for kural ${kural.kuralNumber} (${language.code})", e)
            KuralTranslationResult.Failure(
                reason = TranslationFailureReason.TIMEOUT,
                detail = e.message.orEmpty()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Single translation failed for kural ${kural.kuralNumber} (${language.code})", e)
            val reason = if (isQuotaError(e)) {
                TranslationFailureReason.QUOTA_EXCEEDED
            } else {
                TranslationFailureReason.NETWORK_OR_SERVICE
            }
            KuralTranslationResult.Failure(
                reason = reason,
                detail = e.localizedMessage.orEmpty()
            )
        }
    }

    suspend fun translateBatch(
        language: AppLanguage,
        kurals: List<KuralEntity>
    ): KuralBatchTranslationResult {
        if (language == AppLanguage.TAMIL || kurals.isEmpty()) {
            return KuralBatchTranslationResult.Success(emptyList(), kurals.size)
        }
        if (!isNetworkAvailable()) {
            return KuralBatchTranslationResult.Failure(reason = TranslationFailureReason.OFFLINE)
        }

        val slice = kurals.take(MAX_BATCH_SIZE)
        val sourceByNumber = slice.associateBy { it.kuralNumber }
        val prompt = buildBatchPrompt(language, slice)

        return try {
            val rawJson = runWithFallback(
                primary = primaryBatchModel,
                fallback = fallbackBatchModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return KuralBatchTranslationResult.Failure(
                    reason = TranslationFailureReason.INVALID_OUTPUT,
                    detail = "Empty batch response."
                )
            }
            if (TranslationQualityChecker.detectTruncatedJson(rawJson)) {
                return KuralBatchTranslationResult.Failure(
                    reason = TranslationFailureReason.INVALID_OUTPUT,
                    detail = "Truncated or incomplete JSON batch response."
                )
            }
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("translations")
                ?: return KuralBatchTranslationResult.Failure(
                    reason = TranslationFailureReason.INVALID_OUTPUT,
                    detail = "Missing translations array."
                )
            val valid = mutableListOf<KuralTranslationEntry>()
            val seen = mutableSetOf<Int>()
            val issuesMap = linkedMapOf<Int, List<String>>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val num = obj.optInt("kuralNumber", -1)
                val source = sourceByNumber[num] ?: continue
                if (!seen.add(num)) {
                    issuesMap[num] = (issuesMap[num].orEmpty() + "duplicate_id").distinct()
                    continue
                }
                val (entry, issues) = buildValidatedEntryWithIssues(obj, language, source)
                if (entry != null) {
                    valid.add(entry)
                } else {
                    issuesMap[num] = issues
                }
            }
            if (valid.isEmpty()) {
                val summary = issuesMap.entries.joinToString("; ") { (id, list) ->
                    "#$id:${list.joinToString(",")}"
                }.ifBlank { "No valid translated entries returned." }
                KuralBatchTranslationResult.Failure(
                    reason = TranslationFailureReason.INVALID_OUTPUT,
                    detail = summary
                )
            } else {
                KuralBatchTranslationResult.Success(
                    entries = valid,
                    skippedCount = (slice.size - valid.size).coerceAtLeast(0),
                    validationIssues = issuesMap
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Batch translation timed out (${language.code})", e)
            KuralBatchTranslationResult.Failure(
                reason = TranslationFailureReason.TIMEOUT,
                detail = e.message.orEmpty()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Batch translation failed (${language.code})", e)
            val reason = if (isQuotaError(e)) {
                TranslationFailureReason.QUOTA_EXCEEDED
            } else {
                TranslationFailureReason.NETWORK_OR_SERVICE
            }
            KuralBatchTranslationResult.Failure(
                reason = reason,
                detail = e.localizedMessage.orEmpty()
            )
        }
    }

    internal fun buildSinglePrompt(language: AppLanguage, kural: KuralEntity): String {
        val scriptGuidance = scriptGuidanceFor(language)
        return buildString {
            appendLine("Target language: ${language.englishName} (${language.nativeName}, code=${language.code}).")
            appendLine("Script requirement: $scriptGuidance")
            appendLine("Return ONLY valid JSON with non-empty chapterName, line1, line2, meaning, and explanation.")
            appendLine("Do NOT leave any Tamil Unicode characters in any translated field.")
            appendLine("Collection: ${kural.collectionId}")
            appendLine("kuralNumber: ${kural.kuralNumber}")
            appendLine("Tamil chapterName: ${kural.chapterName}")
            appendLine("Tamil line1: ${kural.line1}")
            appendLine("Tamil line2: ${kural.line2}")
            appendLine("Tamil meaning: ${kural.meaning}")
            appendLine("Tamil explanation: ${kural.explanation}")
            if (kural.realLifeExample.isNotBlank()) {
                appendLine("Tamil realLifeExample: ${kural.realLifeExample}")
            }
            if (kural.lifeLesson.isNotBlank()) {
                appendLine("Tamil lifeLesson: ${kural.lifeLesson}")
            }
        }
    }

    internal fun buildBatchPrompt(language: AppLanguage, kurals: List<KuralEntity>): String {
        val scriptGuidance = scriptGuidanceFor(language)
        return buildString {
            appendLine("Translate ALL ${kurals.size} Tamil Kural entries below into ${language.englishName} (${language.nativeName}, code=${language.code}).")
            appendLine("Script requirement: $scriptGuidance")
            appendLine("For every entry, preserve the exact kuralNumber and provide non-empty translated chapterName, line1, line2, meaning, and explanation.")
            appendLine("Do NOT leave any Tamil Unicode characters in any translated field.")
            kurals.forEach { k ->
                appendLine("---")
                appendLine("kuralNumber: ${k.kuralNumber}")
                appendLine("chapterName: ${k.chapterName}")
                appendLine("line1: ${k.line1}")
                appendLine("line2: ${k.line2}")
                appendLine("meaning: ${k.meaning}")
                appendLine("explanation: ${k.explanation}")
                if (k.realLifeExample.isNotBlank()) appendLine("realLifeExample: ${k.realLifeExample}")
                if (k.lifeLesson.isNotBlank()) appendLine("lifeLesson: ${k.lifeLesson}")
            }
        }
    }

    private fun scriptGuidanceFor(language: AppLanguage): String = when (language) {
        AppLanguage.ASSAMESE -> "Assamese (Bengali-Assamese Unicode script)."
        AppLanguage.BENGALI -> "Bengali Unicode script."
        AppLanguage.BODO -> "Devanagari Unicode script (standard Bodo)."
        AppLanguage.DOGRI -> "Devanagari Unicode script."
        AppLanguage.ENGLISH -> "Standard English (Latin script), poetic and faithful to the Tamil original."
        AppLanguage.GUJARATI -> "Gujarati Unicode script."
        AppLanguage.HINDI -> "Devanagari Unicode script."
        AppLanguage.KANNADA -> "Kannada Unicode script."
        AppLanguage.KASHMIRI -> "Perso-Arabic Kashmiri Unicode script (RTL)."
        AppLanguage.KONKANI -> "Devanagari Unicode script."
        AppLanguage.MAITHILI -> "Devanagari Unicode script."
        AppLanguage.MALAYALAM -> "Malayalam Unicode script."
        AppLanguage.MANIPURI -> "Bengali/Meitei standard literary Unicode script (মৈতৈলোন্)."
        AppLanguage.MARATHI -> "Devanagari Unicode script."
        AppLanguage.NEPALI -> "Devanagari Unicode script."
        AppLanguage.ODIA -> "Odia Unicode script."
        AppLanguage.PUNJABI -> "Gurmukhi Unicode script."
        AppLanguage.SANSKRIT -> "Devanagari Unicode script."
        AppLanguage.SANTALI -> "Ol Chiki Unicode script."
        AppLanguage.SINDHI -> "Devanagari or Perso-Arabic Sindhi Unicode script (keep one consistent script)."
        AppLanguage.TAMIL -> "Tamil Unicode script."
        AppLanguage.TANGLISH -> "Tanglish (natural Tamil written in the Latin alphabet)."
        AppLanguage.TELUGU -> "Telugu Unicode script."
        AppLanguage.URDU -> "Perso-Arabic Urdu Nastaliq Unicode script (RTL)."
    }

    private fun buildValidatedEntryWithIssues(
        obj: JSONObject,
        language: AppLanguage,
        sourceKural: KuralEntity
    ): Pair<KuralTranslationEntry?, List<String>> {
        val number = obj.optInt("kuralNumber", -1)
        if (number != sourceKural.kuralNumber) {
            return null to listOf(TranslationQualityChecker.ISSUE_INVALID_ID)
        }
        val entry = KuralTranslationEntry(
            kuralNumber = sourceKural.kuralNumber,
            languageCode = language.code,
            line1 = obj.optString("line1", "").trim(),
            line2 = obj.optString("line2", "").trim(),
            meaning = obj.optString("meaning", "").trim(),
            explanation = obj.optString("explanation", "").trim(),
            realLifeExample = if (sourceKural.realLifeExample.isNotBlank()) {
                obj.optString("realLifeExample", "").trim()
            } else "",
            lifeLesson = if (sourceKural.lifeLesson.isNotBlank()) {
                obj.optString("lifeLesson", "").trim()
            } else "",
            collectionId = sourceKural.collectionId,
            sectionId = sourceKural.sectionId,
            chapterName = obj.optString("chapterName", "").trim(),
            provenance = AI_TRANSLATION_PROVENANCE,
            needsReview = true,
            updatedAtMillis = System.currentTimeMillis(),
            sourceType = TranslationSource.ON_DEVICE_CACHE
        )
        val issues = TranslationQualityChecker.validateEntry(
            entry = entry,
            language = language,
            sourceKural = sourceKural
        )
        return if (issues.isEmpty()) entry to emptyList() else null to issues
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    companion object {
        const val MAX_BATCH_SIZE = 5

        fun isQuotaError(error: Throwable): Boolean {
            if (error is QuotaExceededException) return true
            val message = error.message.orEmpty().lowercase()
            if (message.isBlank()) return false
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return QUOTA_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                QUOTA_ERROR_PHRASES.any { it in message }
        }
    }
}
