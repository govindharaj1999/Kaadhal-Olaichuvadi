package com.example.data

/**
 * Pure-Kotlin strict quality validator for translated Kural entries and datasets.
 * Mirrors `scripts/validate_translations.py` so Android runtime generation, pilot audits,
 * and offline Robolectric tests enforce identical standards:
 * - Target native Unicode script compliance
 * - Zero Tamil script leakage (U+0B80..U+0BFF) in non-Tamil translations
 * - Mandatory non-blank `line1`, `line2`, `meaning`, `explanation`, and `chapterName`
 * - Missing IDs & duplicate IDs across 1..1330
 * - Truncated/incomplete JSON detection
 * - AI-generated records must never be marked human-reviewed (`needsReview == true`)
 */
object TranslationQualityChecker {

    const val ISSUE_INVALID_ID = "invalid_id"
    const val ISSUE_INVALID_META = "invalid_meta"
    const val ISSUE_SECTION_MISMATCH = "section_mismatch"
    const val ISSUE_EMPTY_REQUIRED = "empty_required_field"
    const val ISSUE_MISSING_EXPLANATION = "missing_explanation"
    const val ISSUE_MISSING_CHAPTER_NAME = "missing_chapter_name"
    const val ISSUE_COPIED_TAMIL = "copied_tamil"
    const val ISSUE_WRONG_SCRIPT = "wrong_script"
    const val ISSUE_TAMIL_LEAK = "tamil_leak"
    const val ISSUE_AI_MARKED_REVIEWED = "ai_marked_human_reviewed"

    val TARGET_LANGUAGES: List<AppLanguage> = listOf(
        AppLanguage.ENGLISH,
        AppLanguage.HINDI,
        AppLanguage.TELUGU,
        AppLanguage.KANNADA,
        AppLanguage.MALAYALAM,
        AppLanguage.MARATHI,
        AppLanguage.GUJARATI,
        AppLanguage.BENGALI
    )

    val TARGET_LANGUAGE_CODES: List<String> = TARGET_LANGUAGES.map { it.code }

    private val TAMIL_RANGE = 0x0B80..0x0BFF

    private val SCRIPT_RANGES: Map<String, List<IntRange>> = mapOf(
        "as" to listOf(0x0980..0x09FF),
        "bn" to listOf(0x0980..0x09FF),
        "brx" to listOf(0x0900..0x097F),
        "doi" to listOf(0x0900..0x097F),
        "en" to listOf(0x0041..0x005A, 0x0061..0x007A),
        "gu" to listOf(0x0A80..0x0AFF),
        "hi" to listOf(0x0900..0x097F),
        "kn" to listOf(0x0C80..0x0CFF),
        "ks" to listOf(0x0600..0x06FF, 0x0750..0x077F, 0xFB50..0xFDFF, 0xFE70..0xFEFF),
        "kok" to listOf(0x0900..0x097F),
        "mai" to listOf(0x0900..0x097F),
        "ml" to listOf(0x0D00..0x0D7F),
        "mni" to listOf(0x0980..0x09FF, 0xABC0..0xABFF),
        "mr" to listOf(0x0900..0x097F),
        "ne" to listOf(0x0900..0x097F),
        "or" to listOf(0x0B00..0x0B7F),
        "pa" to listOf(0x0A00..0x0A7F),
        "sa" to listOf(0x0900..0x097F),
        "sat" to listOf(0x1C50..0x1C7F),
        "sd" to listOf(
            0x0900..0x097F,
            0x0600..0x06FF,
            0x0750..0x077F,
            0xFB50..0xFDFF,
            0xFE70..0xFEFF
        ),
        "te" to listOf(0x0C00..0x0C7F),
        "ur" to listOf(0x0600..0x06FF, 0x0750..0x077F, 0xFB50..0xFDFF, 0xFE70..0xFEFF)
    )

    data class QualityAuditReport(
        val languageCode: String,
        val collectionId: String,
        val expectedCount: Int,
        val recordCount: Int,
        val validCount: Int,
        val missingIds: List<Int>,
        val duplicateIds: List<Int>,
        val issuesByKuralNumber: Map<Int, List<String>>,
        val reviewRequiredCount: Int,
        val isTruncatedJson: Boolean = false
    ) {
        val hasIssues: Boolean
            get() = isTruncatedJson || duplicateIds.isNotEmpty() || issuesByKuralNumber.isNotEmpty()

        val isCompleteAndValid: Boolean
            get() = !hasIssues && missingIds.isEmpty() && recordCount == expectedCount
    }

    fun hasTamilScript(text: String): Boolean =
        text.any { it.code in TAMIL_RANGE }

    fun hasTargetScript(text: String, languageCode: String): Boolean {
        val ranges = SCRIPT_RANGES[languageCode.lowercase()] ?: return true
        return text.any { ch ->
            val cp = ch.code
            ranges.any { cp in it }
        }
    }

    fun isAiProvenance(provenance: String): Boolean {
        val lower = provenance.lowercase()
        return lower.contains("firebase_ai") ||
            lower.contains("gemini") ||
            lower.startsWith("ai_") ||
            lower.contains("ai_generated")
    }

    fun validateEntry(
        entry: KuralTranslationEntry,
        language: AppLanguage,
        sourceKural: KuralEntity? = null,
        expectedCount: Int = KuralCollection.fromId(
            entry.collectionId.ifBlank { sourceKural?.collectionId ?: KuralCollection.THIRUVALLUVAR.id }
        ).expectedCount
    ): List<String> {
        val issues = mutableListOf<String>()
        if (entry.kuralNumber !in 1..expectedCount) {
            return listOf(ISSUE_INVALID_ID)
        }
        if (!entry.languageCode.equals(language.code, ignoreCase = true)) {
            issues.add(ISSUE_INVALID_META)
        }
        if (sourceKural != null) {
            if (entry.collectionId.isNotBlank() && entry.collectionId != sourceKural.collectionId) {
                issues.add(ISSUE_INVALID_META)
            }
            if (entry.sectionId.isNotBlank() && sourceKural.sectionId.isNotBlank() &&
                entry.sectionId != sourceKural.sectionId
            ) {
                issues.add(ISSUE_SECTION_MISMATCH)
            }
        }

        val line1 = entry.line1.trim()
        val line2 = entry.line2.trim()
        val meaning = entry.meaning.trim()
        val explanation = entry.explanation.trim()
        val chapterName = entry.chapterName.trim()

        if (line1.isEmpty() || line2.isEmpty() || meaning.isEmpty()) {
            issues.add(ISSUE_EMPTY_REQUIRED)
        }
        if (explanation.isEmpty()) {
            issues.add(ISSUE_MISSING_EXPLANATION)
        }
        if (chapterName.isEmpty()) {
            issues.add(ISSUE_MISSING_CHAPTER_NAME)
        }

        if (language != AppLanguage.TAMIL) {
            if (sourceKural != null) {
                val copied = (line1.isNotEmpty() && line1 == sourceKural.line1.trim()) ||
                    (line2.isNotEmpty() && line2 == sourceKural.line2.trim()) ||
                    (meaning.isNotEmpty() && meaning == sourceKural.meaning.trim()) ||
                    (explanation.isNotEmpty() && explanation == sourceKural.explanation.trim()) ||
                    (chapterName.isNotEmpty() && sourceKural.chapterName.isNotBlank() &&
                        chapterName == sourceKural.chapterName.trim())
                if (copied) {
                    issues.add(ISSUE_COPIED_TAMIL)
                }
            }

            val allFields = listOf(
                line1,
                line2,
                meaning,
                explanation,
                chapterName,
                entry.realLifeExample.trim(),
                entry.lifeLesson.trim()
            )
            if (allFields.any { it.isNotEmpty() && hasTamilScript(it) }) {
                issues.add(ISSUE_TAMIL_LEAK)
            }

            val requiredNonBlank = listOf(line1, line2, meaning, explanation, chapterName)
                .filter { it.isNotEmpty() }
            if (requiredNonBlank.isNotEmpty() &&
                requiredNonBlank.any { !hasTargetScript(it, language.code) }
            ) {
                issues.add(ISSUE_WRONG_SCRIPT)
            }
        } else {
            val combined = "$line1 $line2 $meaning"
            if (combined.isNotBlank() && !hasTamilScript(combined)) {
                issues.add(ISSUE_WRONG_SCRIPT)
            }
        }

        if (isAiProvenance(entry.provenance) && !entry.needsReview) {
            issues.add(ISSUE_AI_MARKED_REVIEWED)
        }
        return issues.distinct()
    }

    /**
     * Audits a list of entries against expected IDs (`1..expectedCount`, or a pilot subset when
     * `expectedIds` is explicitly supplied).
     */
    fun validateDataset(
        entries: List<KuralTranslationEntry>,
        language: AppLanguage,
        collectionId: String,
        sourceKurals: List<KuralEntity> = emptyList(),
        expectedIds: IntRange? = null,
        rawJsonForTruncationCheck: String? = null
    ): QualityAuditReport {
        val collectionExpected = KuralCollection.fromId(collectionId).expectedCount
        val targetIds = expectedIds ?: (1..collectionExpected)
        val isTruncated = rawJsonForTruncationCheck?.let { detectTruncatedJson(it) } ?: false
        val sourceByNumber = sourceKurals.associateBy { it.kuralNumber }
        val seenIds = mutableSetOf<Int>()
        val duplicateIds = mutableListOf<Int>()
        val issuesByNum = linkedMapOf<Int, List<String>>()
        var reviewRequired = 0
        var validCount = 0

        for (entry in entries) {
            val num = entry.kuralNumber
            if (!seenIds.add(num)) {
                duplicateIds.add(num)
            }
            if (entry.needsReview) {
                reviewRequired++
            }
            val issues = validateEntry(
                entry = entry,
                language = language,
                sourceKural = sourceByNumber[num],
                expectedCount = collectionExpected
            )
            if (issues.isNotEmpty()) {
                val merged = (issuesByNum[num].orEmpty() + issues).distinct()
                issuesByNum[num] = merged
            } else {
                validCount++
            }
        }

        val missingIds = targetIds.filter { it !in seenIds }
        return QualityAuditReport(
            languageCode = language.code,
            collectionId = collectionId,
            expectedCount = targetIds.count(),
            recordCount = seenIds.size,
            validCount = validCount,
            missingIds = missingIds,
            duplicateIds = duplicateIds.distinct(),
            issuesByKuralNumber = issuesByNum,
            reviewRequiredCount = reviewRequired,
            isTruncatedJson = isTruncated
        )
    }

    /**
     * Pure-Kotlin structural check for truncated or incomplete JSON payloads (unclosed strings,
     * unmatched braces/brackets, dangling trailing commas, or non-object/non-array roots).
     */
    fun detectTruncatedJson(rawJson: String): Boolean {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return true
        val first = trimmed.first()
        val last = trimmed.last()
        if ((first == '{' && last != '}') || (first == '[' && last != ']')) {
            return true
        }
        if (first != '{' && first != '[') {
            return true
        }

        val stack = ArrayDeque<Char>()
        var inString = false
        var escaped = false
        var lastSignificant = '\u0000'

        for (ch in trimmed) {
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                    lastSignificant = '"'
                }
                continue
            }
            when (ch) {
                ' ', '\t', '\r', '\n' -> Unit
                '"' -> {
                    inString = true
                    escaped = false
                }
                '{', '[' -> {
                    stack.addLast(ch)
                    lastSignificant = ch
                }
                '}' -> {
                    if (stack.isEmpty() || stack.removeLast() != '{') return true
                    if (lastSignificant == ',') return true
                    lastSignificant = ch
                }
                ']' -> {
                    if (stack.isEmpty() || stack.removeLast() != '[') return true
                    if (lastSignificant == ',') return true
                    lastSignificant = ch
                }
                else -> lastSignificant = ch
            }
        }
        return inString || escaped || stack.isNotEmpty()
    }
}
