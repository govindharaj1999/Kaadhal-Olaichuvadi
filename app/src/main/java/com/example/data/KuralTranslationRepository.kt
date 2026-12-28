package com.example.data

import android.content.Context
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class TranslationSource(val id: String) {
    BUNDLED("bundled"),
    ON_DEVICE_CACHE("on_device_cache")
}

/**
 * Verified or AI-generated translation content for a single verse.
 * Never populated with placeholder, copied-Tamil, or fabricated filler text.
 */
data class KuralTranslationEntry(
    val kuralNumber: Int,
    val languageCode: String,
    val line1: String,
    val line2: String,
    val meaning: String = "",
    val explanation: String = "",
    val realLifeExample: String = "",
    val lifeLesson: String = "",
    val collectionId: String = "",
    val sectionId: String = "",
    val sectionTitle: String = "",
    val sectionDescription: String = "",
    val chapterName: String = "",
    val provenance: String = "bundled",
    val needsReview: Boolean = false,
    val updatedAtMillis: Long = 0L,
    val sourceType: TranslationSource = TranslationSource.BUNDLED
)

sealed interface TranslationStatus {
    data object OriginalTamil : TranslationStatus
    data class Available(val entry: KuralTranslationEntry) : TranslationStatus
    data class NotAvailable(val language: AppLanguage) : TranslationStatus
}

data class TranslationCoverage(
    val language: AppLanguage,
    val originalKaadhalBundled: Int,
    val originalKaadhalCached: Int,
    val originalKaadhalTotal: Int,
    val thiruvalluvarBundled: Int,
    val thiruvalluvarCached: Int,
    val thiruvalluvarTotal: Int
) {
    val originalKaadhalAvailable: Int get() = originalKaadhalTotal
    val thiruvalluvarAvailable: Int get() = thiruvalluvarTotal
}

data class TranslationValidationReport(
    val languageCode: String,
    val collectionId: String,
    val recordCount: Int,
    val expectedCount: Int = 1330,
    val missingIds: List<Int> = emptyList(),
    val duplicateIds: List<Int> = emptyList(),
    val emptyEntries: List<Int> = emptyList(),
    val copiedTamilEntries: List<Int> = emptyList(),
    val invalidMetaEntries: List<Int> = emptyList()
) {
    val isCompleteAndValid: Boolean
        get() = recordCount == expectedCount &&
            missingIds.isEmpty() &&
            duplicateIds.isEmpty() &&
            emptyEntries.isEmpty() &&
            copiedTamilEntries.isEmpty() &&
            invalidMetaEntries.isEmpty()
}

/**
 * Loads real translation datasets with strict provenance and honesty:
 *  1. Bundled assets:
 *     - assets/translations/<languageCode>/thirukkural_1330.json
 *     - assets/translations/<languageCode>/original_kaadhal_1330.json
 *     (also falls back to legacy assets/translations/<languageCode>/<collectionId>.json)
 *  2. Persistent on-device cache written atomically after real Firebase AI Logic translations:
 *     - <filesDir>/translations/<languageCode>/<collectionId>.json
 *
 * When neither bundled nor cached translation exists for a verse, returns
 * [TranslationStatus.NotAvailable] so the UI honestly informs the reader instead of
 * pretending original Tamil is a translation.
 */
class KuralTranslationRepository(private val context: Context) {

    private val cacheLock = Any()
    private val bundledCache = mutableMapOf<String, Map<Int, KuralTranslationEntry>>()
    private val localCache = mutableMapOf<String, Map<Int, KuralTranslationEntry>>()
    private val mergedCache = mutableMapOf<String, Map<Int, KuralTranslationEntry>>()

    private val _cacheVersion = MutableStateFlow(0L)
    val cacheVersion: StateFlow<Long> = _cacheVersion.asStateFlow()

    fun getTranslationStatus(
        language: AppLanguage,
        collectionId: String,
        kuralNumber: Int
    ): TranslationStatus {
        if (language == AppLanguage.TAMIL) {
            return TranslationStatus.OriginalTamil
        }
        val map = loadMergedTranslationsMap(language, collectionId)
        val entry = map[kuralNumber]
        return if (entry != null && isRenderable(entry)) {
            TranslationStatus.Available(entry)
        } else {
            TranslationStatus.NotAvailable(language)
        }
    }

    fun getAvailableTranslationCount(
        language: AppLanguage,
        collectionId: String
    ): Int {
        if (language == AppLanguage.TAMIL) {
            return KuralCollection.fromId(collectionId).expectedCount
        }
        return loadMergedTranslationsMap(language, collectionId).size
    }

    /**
     * Returns an immutable snapshot of all bundled + locally cached entries for [language]
     * and [collectionId]. Used by the Admin Translation Manager for resume checks and export.
     */
    fun getAllEntries(
        language: AppLanguage,
        collectionId: String
    ): Map<Int, KuralTranslationEntry> {
        if (language == AppLanguage.TAMIL) return emptyMap()
        return loadMergedTranslationsMap(language, collectionId).toMap()
    }

    fun getTranslationCoverage(language: AppLanguage): TranslationCoverage {
        if (language == AppLanguage.TAMIL) {
            val origExpected = KuralCollection.ORIGINAL_KAADHAL.expectedCount
            val tvExpected = KuralCollection.THIRUVALLUVAR.expectedCount
            return TranslationCoverage(
                language = language,
                originalKaadhalBundled = origExpected,
                originalKaadhalCached = 0,
                originalKaadhalTotal = origExpected,
                thiruvalluvarBundled = tvExpected,
                thiruvalluvarCached = 0,
                thiruvalluvarTotal = tvExpected
            )
        }
        val origId = KuralCollection.ORIGINAL_KAADHAL.id
        val tvId = KuralCollection.THIRUVALLUVAR.id
        val origBundled = loadBundledMap(language, origId).size
        val origCached = loadLocalMap(language, origId).size
        val origTotal = loadMergedTranslationsMap(language, origId).size
        val tvBundled = loadBundledMap(language, tvId).size
        val tvCached = loadLocalMap(language, tvId).size
        val tvTotal = loadMergedTranslationsMap(language, tvId).size
        return TranslationCoverage(
            language = language,
            originalKaadhalBundled = origBundled,
            originalKaadhalCached = origCached,
            originalKaadhalTotal = origTotal,
            thiruvalluvarBundled = tvBundled,
            thiruvalluvarCached = tvCached,
            thiruvalluvarTotal = tvTotal
        )
    }

    /**
     * Returns all kural numbers whose loaded translation text matches [query].
     */
    fun searchMatchingKuralNumbers(
        language: AppLanguage,
        collectionId: String,
        query: String
    ): Set<Int> {
        if (language == AppLanguage.TAMIL) return emptySet()
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return emptySet()
        val map = loadMergedTranslationsMap(language, collectionId)
        if (map.isEmpty()) return emptySet()
        return map.values.filter { entry ->
            entry.line1.lowercase().contains(normalized) ||
                entry.line2.lowercase().contains(normalized) ||
                entry.meaning.lowercase().contains(normalized) ||
                entry.explanation.lowercase().contains(normalized) ||
                entry.realLifeExample.lowercase().contains(normalized) ||
                entry.lifeLesson.lowercase().contains(normalized)
        }.mapTo(mutableSetOf()) { it.kuralNumber }
    }

    /**
     * Validates and atomically persists a single translated verse to on-device storage.
     * Rejects empty text, invalid verse IDs, mismatched language/collection, or copied Tamil text.
     */
    fun saveTranslation(
        entry: KuralTranslationEntry,
        sourceKural: KuralEntity? = null
    ): Boolean = saveTranslationsBatch(
        entries = listOf(entry),
        sourceKuralsByNumber = if (sourceKural != null) mapOf(sourceKural.kuralNumber to sourceKural) else emptyMap()
    ) > 0

    /**
     * Validates and atomically persists a batch of translations belonging to the same
     * language and collection. Returns the count of newly persisted valid entries.
     */
    fun saveTranslationsBatch(
        entries: List<KuralTranslationEntry>,
        sourceKuralsByNumber: Map<Int, KuralEntity> = emptyMap(),
        overwriteExisting: Boolean = true
    ): Int {
        if (entries.isEmpty()) return 0
        val validEntries = entries.filter { entry ->
            val language = AppLanguage.fromCode(entry.languageCode)
            if (language == AppLanguage.TAMIL) return@filter false
            if (!entry.languageCode.equals(language.code, ignoreCase = true)) return@filter false
            if (entry.collectionId.isBlank()) return@filter false
            if (entry.kuralNumber !in 1..KuralCollection.fromId(entry.collectionId).expectedCount) {
                return@filter false
            }
            if (!isRenderable(entry)) return@filter false
            val source = sourceKuralsByNumber[entry.kuralNumber]
            if (source != null) {
                if (source.collectionId != entry.collectionId) return@filter false
                if (entry.sectionId.isNotBlank() && source.sectionId.isNotBlank() &&
                    entry.sectionId != source.sectionId
                ) {
                    return@filter false
                }
                if (isCopiedTamil(entry, source)) return@filter false
            }
            true
        }
        if (validEntries.isEmpty()) return 0

        var savedCount = 0
        val grouped = validEntries.groupBy { it.languageCode.lowercase() to it.collectionId }
        synchronized(cacheLock) {
            for ((keyPair, group) in grouped) {
                val (langCode, collectionId) = keyPair
                val language = AppLanguage.fromCode(langCode)
                val cacheKey = cacheKey(language, collectionId)
                val existingLocal = loadLocalMapLocked(language, collectionId).toMutableMap()
                val existingBundled = loadBundledMapLocked(language, collectionId)
                val now = System.currentTimeMillis()
                var changed = false
                for (item in group) {
                    if (!overwriteExisting) {
                        val existing = existingBundled[item.kuralNumber] ?: existingLocal[item.kuralNumber]
                        if (existing != null && isRenderable(existing)) {
                            continue
                        }
                    }
                    val normalized = item.copy(
                        languageCode = language.code,
                        updatedAtMillis = if (item.updatedAtMillis > 0L) item.updatedAtMillis else now,
                        sourceType = TranslationSource.ON_DEVICE_CACHE
                    )
                    existingLocal[normalized.kuralNumber] = normalized
                    savedCount++
                    changed = true
                }
                if (changed) {
                    writeLocalCacheAtomically(language, collectionId, existingLocal)
                    localCache[cacheKey] = existingLocal.toMap()
                    mergedCache[cacheKey] = mergeMaps(existingBundled, existingLocal)
                }
            }
        }
        if (savedCount > 0) {
            _cacheVersion.value = _cacheVersion.value + 1L
        }
        return savedCount
    }

    /**
     * Clears cached on-device translations for a specific language/collection or all caches.
     * Never touches the original bundled Tamil datasets.
     */
    fun clearLocalCache(language: AppLanguage? = null, collectionId: String? = null) {
        synchronized(cacheLock) {
            val rootDir = File(context.filesDir, "translations")
            if (language == null) {
                rootDir.deleteRecursively()
                localCache.clear()
                mergedCache.clear()
            } else if (collectionId == null) {
                File(rootDir, language.code).deleteRecursively()
                val prefix = "${language.code}_"
                localCache.keys.removeAll { it.startsWith(prefix) }
                mergedCache.keys.removeAll { it.startsWith(prefix) }
            } else {
                localCacheFile(language, collectionId).delete()
                val key = cacheKey(language, collectionId)
                localCache.remove(key)
                mergedCache.remove(key)
            }
        }
        _cacheVersion.value = _cacheVersion.value + 1L
    }

    /**
     * Validates an existing translation map against expected Tamil source verses.
     */
    fun validateLoadedDataset(
        language: AppLanguage,
        collectionId: String,
        sourceKurals: List<KuralEntity> = emptyList()
    ): TranslationValidationReport {
        val map = if (language == AppLanguage.TAMIL) {
            emptyMap()
        } else {
            loadMergedTranslationsMap(language, collectionId)
        }
        val expected = KuralCollection.fromId(collectionId).expectedCount
        if (language == AppLanguage.TAMIL) {
            return TranslationValidationReport(
                languageCode = language.code,
                collectionId = collectionId,
                recordCount = sourceKurals.size.takeIf { it > 0 } ?: expected,
                expectedCount = expected
            )
        }
        val sourceByNum = sourceKurals.associateBy { it.kuralNumber }
        val missing = (1..expected).filter { it !in map }
        val empty = map.values.filter { !isRenderable(it) }.map { it.kuralNumber }
        val copied = map.values.filter { entry ->
            val src = sourceByNum[entry.kuralNumber]
            src != null && isCopiedTamil(entry, src)
        }.map { it.kuralNumber }
        val invalidMeta = map.values.filter { entry ->
            entry.languageCode != language.code ||
                (entry.collectionId.isNotBlank() && entry.collectionId != collectionId)
        }.map { it.kuralNumber }
        return TranslationValidationReport(
            languageCode = language.code,
            collectionId = collectionId,
            recordCount = map.size,
            expectedCount = expected,
            missingIds = missing,
            duplicateIds = emptyList(),
            emptyEntries = empty,
            copiedTamilEntries = copied,
            invalidMetaEntries = invalidMeta
        )
    }

    private fun loadMergedTranslationsMap(
        language: AppLanguage,
        collectionId: String
    ): Map<Int, KuralTranslationEntry> {
        val key = cacheKey(language, collectionId)
        synchronized(cacheLock) {
            mergedCache[key]?.let { return it }
            val bundled = loadBundledMapLocked(language, collectionId)
            val local = loadLocalMapLocked(language, collectionId)
            val merged = mergeMaps(bundled, local)
            mergedCache[key] = merged
            return merged
        }
    }

    private fun loadBundledMap(
        language: AppLanguage,
        collectionId: String
    ): Map<Int, KuralTranslationEntry> = synchronized(cacheLock) {
        loadBundledMapLocked(language, collectionId)
    }

    private fun loadLocalMap(
        language: AppLanguage,
        collectionId: String
    ): Map<Int, KuralTranslationEntry> = synchronized(cacheLock) {
        loadLocalMapLocked(language, collectionId)
    }

    private fun loadBundledMapLocked(
        language: AppLanguage,
        collectionId: String
    ): Map<Int, KuralTranslationEntry> {
        val key = cacheKey(language, collectionId)
        bundledCache[key]?.let { return it }
        val loaded = readAssetTranslations(language, collectionId)
        bundledCache[key] = loaded
        return loaded
    }

    private fun loadLocalMapLocked(
        language: AppLanguage,
        collectionId: String
    ): Map<Int, KuralTranslationEntry> {
        val key = cacheKey(language, collectionId)
        localCache[key]?.let { return it }
        val file = localCacheFile(language, collectionId)
        val loaded = if (file.exists() && file.canRead()) {
            try {
                parseTranslationJson(
                    rawJson = file.readText(Charsets.UTF_8),
                    languageCode = language.code,
                    defaultCollectionId = collectionId,
                    defaultSourceType = TranslationSource.ON_DEVICE_CACHE
                )
            } catch (_: Exception) {
                emptyMap()
            }
        } else {
            emptyMap()
        }
        localCache[key] = loaded
        return loaded
    }

    private fun readAssetTranslations(
        language: AppLanguage,
        collectionId: String
    ): Map<Int, KuralTranslationEntry> {
        val candidatePaths = buildList {
            add("translations/${language.code}/${assetFileNameForCollection(collectionId)}")
            add("translations/${language.code}/$collectionId.json")
            if (collectionId == KuralCollection.THIRUVALLUVAR.id) {
                add("translations/${language.code}.json")
            }
        }
        for (assetPath in candidatePaths) {
            val jsonText = try {
                context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: Exception) {
                null
            }
            if (!jsonText.isNullOrBlank()) {
                return parseTranslationJson(
                    rawJson = jsonText,
                    languageCode = language.code,
                    defaultCollectionId = collectionId,
                    defaultSourceType = TranslationSource.BUNDLED
                )
            }
        }
        return emptyMap()
    }

    private fun writeLocalCacheAtomically(
        language: AppLanguage,
        collectionId: String,
        entries: Map<Int, KuralTranslationEntry>
    ) {
        val target = localCacheFile(language, collectionId)
        val parent = target.parentFile ?: return
        if (!parent.exists()) {
            parent.mkdirs()
        }
        val array = JSONArray()
        entries.toSortedMap().values.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("kuralNumber", entry.kuralNumber)
                    put("id", entry.kuralNumber)
                    put("collectionId", entry.collectionId.ifBlank { collectionId })
                    if (entry.sectionId.isNotBlank()) {
                        put("sectionId", entry.sectionId)
                    }
                    if (entry.sectionTitle.isNotBlank()) {
                        put("sectionTitle", entry.sectionTitle)
                    }
                    if (entry.sectionDescription.isNotBlank()) {
                        put("sectionDescription", entry.sectionDescription)
                    }
                    if (entry.chapterName.isNotBlank()) {
                        put("chapterName", entry.chapterName)
                    }
                    put("languageCode", entry.languageCode)
                    put("line1", entry.line1)
                    put("line2", entry.line2)
                    put("meaning", entry.meaning)
                    put("explanation", entry.explanation)
                    put("realLifeExample", entry.realLifeExample)
                    put("lifeLesson", entry.lifeLesson)
                    put("provenance", entry.provenance)
                    put("needsReview", entry.needsReview)
                    put("updatedAtMillis", entry.updatedAtMillis)
                }
            )
        }
        val root = JSONObject().apply {
            put("languageCode", language.code)
            put("collectionId", collectionId)
            put("schemaVersion", 1)
            put("translations", array)
        }
        val tmpFile = File(parent, "${target.name}.tmp")
        tmpFile.outputStream().use { out ->
            out.write(root.toString().toByteArray(Charsets.UTF_8))
            out.flush()
            runCatching { out.fd.sync() }
        }
        if (target.exists() && !target.delete()) {
            // Fall back to direct overwrite if delete fails on an unusual filesystem.
            target.writeBytes(root.toString().toByteArray(Charsets.UTF_8))
            tmpFile.delete()
            return
        }
        if (!tmpFile.renameTo(target)) {
            tmpFile.copyTo(target, overwrite = true)
            tmpFile.delete()
        }
    }

    private fun localCacheFile(language: AppLanguage, collectionId: String): File =
        File(File(context.filesDir, "translations/${language.code}"), "$collectionId.json")

    private fun cacheKey(language: AppLanguage, collectionId: String): String =
        "${language.code}_$collectionId"

    private fun mergeMaps(
        bundled: Map<Int, KuralTranslationEntry>,
        local: Map<Int, KuralTranslationEntry>
    ): Map<Int, KuralTranslationEntry> {
        if (local.isEmpty()) return bundled
        if (bundled.isEmpty()) return local
        // Bundled verified datasets take precedence over runtime on-device cache.
        val combined = LinkedHashMap<Int, KuralTranslationEntry>(local.size + bundled.size)
        combined.putAll(local)
        combined.putAll(bundled)
        return combined
    }

    companion object {
        fun assetFileNameForCollection(collectionId: String): String = when (collectionId) {
            KuralCollection.THIRUVALLUVAR.id -> "thirukkural_1330.json"
            KuralCollection.ORIGINAL_KAADHAL.id -> "original_kaadhal_1330.json"
            else -> "$collectionId.json"
        }

        fun isRenderable(entry: KuralTranslationEntry): Boolean =
            entry.line1.isNotBlank() || entry.meaning.isNotBlank()

        fun isCopiedTamil(entry: KuralTranslationEntry, source: KuralEntity): Boolean {
            if (entry.languageCode.equals(AppLanguage.TAMIL.code, ignoreCase = true)) {
                return false
            }
            val normEntryL1 = entry.line1.trim()
            val normSrcL1 = source.line1.trim()
            val normEntryMeaning = entry.meaning.trim()
            val normSrcMeaning = source.meaning.trim()
            val line1Copied = normEntryL1.isNotEmpty() && normEntryL1 == normSrcL1
            val meaningCopied = normEntryMeaning.isNotEmpty() && normEntryMeaning == normSrcMeaning
            return line1Copied || meaningCopied
        }

        fun validateRawJson(
            rawJson: String,
            languageCode: String,
            collectionId: String,
            sourceKurals: List<KuralEntity> = emptyList()
        ): TranslationValidationReport {
            val expected = KuralCollection.fromId(collectionId).expectedCount
            val seenIds = mutableSetOf<Int>()
            val duplicates = mutableListOf<Int>()
            val emptyIds = mutableListOf<Int>()
            val copiedIds = mutableListOf<Int>()
            val invalidMetaIds = mutableListOf<Int>()
            val sourceByNum = sourceKurals.associateBy { it.kuralNumber }
            val trimmed = rawJson.trim()
            val array = try {
                when {
                    trimmed.startsWith("[") -> JSONArray(trimmed)
                    trimmed.startsWith("{") -> JSONObject(trimmed).optJSONArray("translations") ?: JSONArray()
                    else -> return TranslationValidationReport(
                        languageCode = languageCode,
                        collectionId = collectionId,
                        recordCount = 0,
                        expectedCount = expected,
                        missingIds = (1..expected).toList()
                    )
                }
            } catch (_: Exception) {
                return TranslationValidationReport(
                    languageCode = languageCode,
                    collectionId = collectionId,
                    recordCount = 0,
                    expectedCount = expected,
                    missingIds = (1..expected).toList()
                )
            }

            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val number = obj.optInt("kuralNumber", obj.optInt("id", -1))
                if (number !in 1..expected) {
                    invalidMetaIds.add(number)
                    continue
                }
                if (!seenIds.add(number)) {
                    duplicates.add(number)
                }
                val entryLang = obj.optString("languageCode", languageCode).trim()
                val entryCol = obj.optString("collectionId", collectionId).trim()
                if (!entryLang.equals(languageCode, ignoreCase = true) ||
                    (entryCol.isNotBlank() && entryCol != collectionId)
                ) {
                    invalidMetaIds.add(number)
                }
                val entrySection = obj.optString("sectionId", "").trim()
                val entry = KuralTranslationEntry(
                    kuralNumber = number,
                    languageCode = entryLang,
                    line1 = obj.optString("line1", "").trim(),
                    line2 = obj.optString("line2", "").trim(),
                    meaning = obj.optString("meaning", "").trim(),
                    explanation = obj.optString("explanation", "").trim(),
                    realLifeExample = obj.optString("realLifeExample", "").trim(),
                    lifeLesson = obj.optString("lifeLesson", "").trim(),
                    collectionId = entryCol,
                    sectionId = entrySection,
                    chapterName = obj.optString("chapterName", "").trim()
                )
                if (!isRenderable(entry)) {
                    emptyIds.add(number)
                }
                val src = sourceByNum[number]
                if (src != null) {
                    if (entrySection.isNotBlank() && src.sectionId.isNotBlank() &&
                        entrySection != src.sectionId
                    ) {
                        invalidMetaIds.add(number)
                    }
                    if (isCopiedTamil(entry, src)) {
                        copiedIds.add(number)
                    }
                }
            }
            val missing = (1..expected).filter { it !in seenIds }
            return TranslationValidationReport(
                languageCode = languageCode,
                collectionId = collectionId,
                recordCount = seenIds.size,
                expectedCount = expected,
                missingIds = missing,
                duplicateIds = duplicates,
                emptyEntries = emptyIds,
                copiedTamilEntries = copiedIds,
                invalidMetaEntries = invalidMetaIds
            )
        }

        internal fun parseTranslationJson(
            rawJson: String,
            languageCode: String
        ): Map<Int, KuralTranslationEntry> = parseTranslationJson(
            rawJson = rawJson,
            languageCode = languageCode,
            defaultCollectionId = "",
            defaultSourceType = TranslationSource.BUNDLED
        )

        internal fun parseTranslationJson(
            rawJson: String,
            languageCode: String,
            defaultCollectionId: String,
            defaultSourceType: TranslationSource
        ): Map<Int, KuralTranslationEntry> {
            return try {
                val trimmed = rawJson.trim()
                val rootObject = if (trimmed.startsWith("{")) JSONObject(trimmed) else null
                if (rootObject != null) {
                    val rootLang = rootObject.optString("language_code", "").trim()
                    if (rootLang.isNotBlank() && !rootLang.equals(languageCode, ignoreCase = true)) {
                        return emptyMap()
                    }
                }
                val isKuralsSchema = rootObject != null &&
                    rootObject.has("kurals") &&
                    !rootObject.has("translations")
                val array = when {
                    trimmed.startsWith("[") -> JSONArray(trimmed)
                    rootObject != null -> rootObject.optJSONArray("translations")
                        ?: rootObject.optJSONArray("kurals")
                        ?: JSONArray()
                    else -> return emptyMap()
                }
                val result = mutableMapOf<Int, KuralTranslationEntry>()
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val number = if (isKuralsSchema) {
                        obj.optInt("number", obj.optInt("kuralNumber", obj.optInt("id", -1)))
                    } else {
                        obj.optInt("kuralNumber", obj.optInt("id", -1))
                    }
                    if (number <= 0) continue
                    val declaredLang = obj.optString("languageCode", languageCode).trim()
                    if (declaredLang.isNotBlank() && !declaredLang.equals(languageCode, ignoreCase = true)) {
                        continue
                    }
                    val line1: String
                    val line2: String
                    val meaning: String
                    val explanation: String
                    val chapterName: String
                    if (isKuralsSchema) {
                        val translitLines = obj.optString("kural_transliteration", "")
                            .trim()
                            .split('\n', limit = 2)
                        line1 = translitLines.getOrNull(0)?.trim().orEmpty()
                        line2 = translitLines.getOrNull(1)?.trim().orEmpty()
                        val directTranslation = obj.optString("translation", "").trim()
                        val proseMeaning = obj.optString("meaning", "").trim()
                        meaning = directTranslation.ifBlank { proseMeaning }
                        explanation = proseMeaning.ifBlank { directTranslation }
                        chapterName = obj.optString("adhigaram", obj.optString("chapterName", "")).trim()
                    } else {
                        line1 = obj.optString("line1", "").trim()
                        line2 = obj.optString("line2", "").trim()
                        meaning = obj.optString("meaning", "").trim()
                        explanation = obj.optString("explanation", "").trim()
                        chapterName = obj.optString("chapterName", "").trim()
                    }
                    if (line1.isBlank() && line2.isBlank() && meaning.isBlank() && explanation.isBlank()) {
                        continue
                    }
                    val collectionId = obj.optString("collectionId", defaultCollectionId).trim()
                    val sectionId = obj.optString("sectionId", "").trim()
                    val sectionTitle = obj.optString("sectionTitle", "").trim()
                    val sectionDescription = obj.optString("sectionDescription", "").trim()
                    val provenance = obj.optString("provenance", defaultSourceType.id).trim()
                        .ifBlank { defaultSourceType.id }
                    val needsReview = obj.optBoolean(
                        "needsReview",
                        defaultSourceType == TranslationSource.ON_DEVICE_CACHE
                    )
                    val updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                    result[number] = KuralTranslationEntry(
                        kuralNumber = number,
                        languageCode = languageCode,
                        line1 = line1,
                        line2 = line2,
                        meaning = meaning,
                        explanation = explanation,
                        realLifeExample = obj.optString("realLifeExample", "").trim(),
                        lifeLesson = obj.optString("lifeLesson", "").trim(),
                        collectionId = collectionId,
                        sectionId = sectionId,
                        sectionTitle = sectionTitle,
                        sectionDescription = sectionDescription,
                        chapterName = chapterName,
                        provenance = provenance,
                        needsReview = needsReview,
                        updatedAtMillis = updatedAtMillis,
                        sourceType = defaultSourceType
                    )
                }
                result
            } catch (_: Exception) {
                emptyMap()
            }
        }
    }
}
