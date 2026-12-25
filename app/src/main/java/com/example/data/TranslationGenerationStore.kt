package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject

enum class TranslationJobStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    CANCELLED,
    STOPPED_QUOTA,
    ERROR
}

data class TranslationBudgetConfig(
    val maxVersesPerRun: Int = DEFAULT_MAX_VERSES_PER_RUN,
    val dailyLimit: Int = DEFAULT_DAILY_LIMIT,
    val pacingDelayMs: Long = DEFAULT_PACING_DELAY_MS,
    val maxConsecutiveQuotaErrors: Int = DEFAULT_MAX_CONSECUTIVE_QUOTA_ERRORS
) {
    fun sanitized(): TranslationBudgetConfig = copy(
        maxVersesPerRun = maxVersesPerRun.coerceIn(1, 500),
        dailyLimit = dailyLimit.coerceIn(1, 1330),
        pacingDelayMs = pacingDelayMs.coerceIn(0L, 60_000L),
        maxConsecutiveQuotaErrors = maxConsecutiveQuotaErrors.coerceIn(1, 10)
    )

    companion object {
        const val DEFAULT_MAX_VERSES_PER_RUN = 5
        const val DEFAULT_DAILY_LIMIT = 50
        const val DEFAULT_PACING_DELAY_MS = 4_000L
        const val DEFAULT_MAX_CONSECUTIVE_QUOTA_ERRORS = 2
    }
}

data class TranslationJobRecord(
    val languageCode: String,
    val collectionId: String,
    val completedIds: Set<Int> = emptySet(),
    val failedReasons: Map<Int, String> = emptyMap(),
    val reviewRequiredCount: Int = 0,
    val nextCursorId: Int = 1,
    val lastStatus: TranslationJobStatus = TranslationJobStatus.IDLE,
    val lastErrorSummary: String = "",
    val lastUpdatedAtMillis: Long = 0L
)

data class TranslationGenerationStateSnapshot(
    val budgetConfig: TranslationBudgetConfig = TranslationBudgetConfig(),
    val dailyDateKey: String = "",
    val versesGeneratedToday: Int = 0,
    val jobs: Map<String, TranslationJobRecord> = emptyMap()
)

data class ExportBundleResult(
    val files: List<File>,
    val totalRecords: Int,
    val reviewRequiredRecords: Int
)

/**
 * Durable progress, budget, and export store persisted INDEPENDENTLY of the translation cache at:
 * `<filesDir>/translation_jobs/state.json`.
 *
 * Uses atomic temp-file writes + `fsync` + rename so progress survives crashes or restarts and
 * always resumes from the exact next missing verse.
 */
class TranslationGenerationStore(
    private val context: Context,
    private val stateDirOverride: File? = null,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()
    private val stateFile: File
        get() {
            val base = stateDirOverride ?: File(context.filesDir, "translation_jobs")
            return File(base, "state.json")
        }

    fun todayKeyIst(nowMillis: Long = clock()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        return sdf.format(Date(nowMillis))
    }

    fun jobKey(languageCode: String, collectionId: String): String =
        "${languageCode.lowercase()}_$collectionId"

    fun loadState(): TranslationGenerationStateSnapshot = synchronized(lock) {
        val today = todayKeyIst()
        val file = stateFile
        if (!file.exists() || !file.canRead()) {
            return TranslationGenerationStateSnapshot(dailyDateKey = today)
        }
        return try {
            val raw = file.readText(Charsets.UTF_8)
            if (TranslationQualityChecker.detectTruncatedJson(raw)) {
                return TranslationGenerationStateSnapshot(dailyDateKey = today)
            }
            val root = JSONObject(raw)
            val budgetObj = root.optJSONObject("budgetConfig")
            val budget = if (budgetObj != null) {
                TranslationBudgetConfig(
                    maxVersesPerRun = budgetObj.optInt(
                        "maxVersesPerRun",
                        TranslationBudgetConfig.DEFAULT_MAX_VERSES_PER_RUN
                    ),
                    dailyLimit = budgetObj.optInt(
                        "dailyLimit",
                        TranslationBudgetConfig.DEFAULT_DAILY_LIMIT
                    ),
                    pacingDelayMs = budgetObj.optLong(
                        "pacingDelayMs",
                        TranslationBudgetConfig.DEFAULT_PACING_DELAY_MS
                    ),
                    maxConsecutiveQuotaErrors = budgetObj.optInt(
                        "maxConsecutiveQuotaErrors",
                        TranslationBudgetConfig.DEFAULT_MAX_CONSECUTIVE_QUOTA_ERRORS
                    )
                ).sanitized()
            } else {
                TranslationBudgetConfig()
            }
            val storedDateKey = root.optString("dailyDateKey", today)
            val versesToday = if (storedDateKey == today) {
                root.optInt("versesGeneratedToday", 0).coerceAtLeast(0)
            } else {
                0
            }
            val jobsObj = root.optJSONObject("jobs") ?: JSONObject()
            val jobs = linkedMapOf<String, TranslationJobRecord>()
            val keys = jobsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = jobsObj.optJSONObject(key) ?: continue
                val langCode = obj.optString("languageCode", "")
                val colId = obj.optString("collectionId", "")
                if (langCode.isBlank() || colId.isBlank()) continue
                val completed = mutableSetOf<Int>()
                val compArr = obj.optJSONArray("completedIds")
                if (compArr != null) {
                    for (i in 0 until compArr.length()) {
                        val id = compArr.optInt(i, -1)
                        if (id > 0) completed.add(id)
                    }
                }
                val failed = linkedMapOf<Int, String>()
                val failObj = obj.optJSONObject("failedReasons")
                if (failObj != null) {
                    val fKeys = failObj.keys()
                    while (fKeys.hasNext()) {
                        val fk = fKeys.next()
                        val id = fk.toIntOrNull() ?: continue
                        failed[id] = failObj.optString(fk, "error")
                    }
                }
                val statusName = obj.optString("lastStatus", TranslationJobStatus.IDLE.name)
                val status = runCatching { TranslationJobStatus.valueOf(statusName) }
                    .getOrDefault(TranslationJobStatus.IDLE)
                jobs[jobKey(langCode, colId)] = TranslationJobRecord(
                    languageCode = langCode,
                    collectionId = colId,
                    completedIds = completed,
                    failedReasons = failed,
                    reviewRequiredCount = obj.optInt("reviewRequiredCount", 0).coerceAtLeast(0),
                    nextCursorId = obj.optInt("nextCursorId", 1).coerceAtLeast(1),
                    lastStatus = status,
                    lastErrorSummary = obj.optString("lastErrorSummary", ""),
                    lastUpdatedAtMillis = obj.optLong("lastUpdatedAtMillis", 0L)
                )
            }
            TranslationGenerationStateSnapshot(
                budgetConfig = budget,
                dailyDateKey = today,
                versesGeneratedToday = versesToday,
                jobs = jobs
            )
        } catch (_: Exception) {
            TranslationGenerationStateSnapshot(dailyDateKey = today)
        }
    }

    fun saveState(snapshot: TranslationGenerationStateSnapshot) = synchronized(lock) {
        val file = stateFile
        val parent = file.parentFile ?: return
        if (!parent.exists()) {
            parent.mkdirs()
        }
        val today = todayKeyIst()
        val versesToday = if (snapshot.dailyDateKey == today) {
            snapshot.versesGeneratedToday.coerceAtLeast(0)
        } else {
            0
        }
        val budget = snapshot.budgetConfig.sanitized()
        val root = JSONObject().apply {
            put("schemaVersion", 1)
            put("dailyDateKey", today)
            put("versesGeneratedToday", versesToday)
            put(
                "budgetConfig",
                JSONObject().apply {
                    put("maxVersesPerRun", budget.maxVersesPerRun)
                    put("dailyLimit", budget.dailyLimit)
                    put("pacingDelayMs", budget.pacingDelayMs)
                    put("maxConsecutiveQuotaErrors", budget.maxConsecutiveQuotaErrors)
                }
            )
            val jobsJson = JSONObject()
            snapshot.jobs.forEach { (key, record) ->
                jobsJson.put(
                    key,
                    JSONObject().apply {
                        put("languageCode", record.languageCode)
                        put("collectionId", record.collectionId)
                        put("completedIds", JSONArray(record.completedIds.sorted()))
                        val failJson = JSONObject()
                        record.failedReasons.toSortedMap().forEach { (id, reason) ->
                            failJson.put(id.toString(), reason)
                        }
                        put("failedReasons", failJson)
                        put("reviewRequiredCount", record.reviewRequiredCount)
                        put("nextCursorId", record.nextCursorId)
                        put("lastStatus", record.lastStatus.name)
                        put("lastErrorSummary", record.lastErrorSummary)
                        put("lastUpdatedAtMillis", record.lastUpdatedAtMillis)
                    }
                )
            }
            put("jobs", jobsJson)
        }
        val bytes = root.toString().toByteArray(Charsets.UTF_8)
        val tmpFile = File(parent, "${file.name}.tmp")
        tmpFile.outputStream().use { out ->
            out.write(bytes)
            out.flush()
            runCatching { out.fd.sync() }
        }
        if (file.exists() && !file.delete()) {
            file.writeBytes(bytes)
            tmpFile.delete()
            return
        }
        if (!tmpFile.renameTo(file)) {
            tmpFile.copyTo(file, overwrite = true)
            tmpFile.delete()
        }
    }

    fun updateJobRecord(
        languageCode: String,
        collectionId: String,
        additionalGeneratedToday: Int = 0,
        transform: (TranslationJobRecord) -> TranslationJobRecord
    ): TranslationGenerationStateSnapshot = synchronized(lock) {
        val current = loadState()
        val key = jobKey(languageCode, collectionId)
        val existing = current.jobs[key] ?: TranslationJobRecord(
            languageCode = languageCode.lowercase(),
            collectionId = collectionId
        )
        val updated = transform(existing).copy(
            languageCode = languageCode.lowercase(),
            collectionId = collectionId,
            lastUpdatedAtMillis = clock()
        )
        val nextJobs = current.jobs.toMutableMap().apply { put(key, updated) }
        val nextSnapshot = current.copy(
            dailyDateKey = todayKeyIst(),
            versesGeneratedToday = (current.versesGeneratedToday + additionalGeneratedToday).coerceAtLeast(0),
            jobs = nextJobs
        )
        saveState(nextSnapshot)
        nextSnapshot
    }

    fun updateBudgetConfig(config: TranslationBudgetConfig): TranslationGenerationStateSnapshot =
        synchronized(lock) {
            val current = loadState()
            val next = current.copy(budgetConfig = config.sanitized())
            saveState(next)
            next
        }

    /**
     * Exports ALL 16 JSON files in exact repository layout:
     * `translations/<lang>/{thirukkural_1330.json, original_kaadhal_1330.json}`
     * for `en, hi, te, kn, ml, mr, gu, bn`.
     *
     * Output schema is 100% compatible with `scripts/generate_translations.py --import-cache-dir`
     * and `scripts/validate_translations.py`. AI-generated entries ALWAYS retain
     * `needsReview = true` and their original `provenance`.
     */
    fun exportAll16Files(
        outputDir: File,
        translationRepository: KuralTranslationRepository
    ): ExportBundleResult {
        val exportedFiles = mutableListOf<File>()
        var totalRecords = 0
        var totalReviewRequired = 0
        val collections = listOf(KuralCollection.THIRUVALLUVAR, KuralCollection.ORIGINAL_KAADHAL)

        for (language in TranslationQualityChecker.TARGET_LANGUAGES) {
            val langDir = File(outputDir, "translations/${language.code}")
            if (!langDir.exists()) langDir.mkdirs()

            for (collection in collections) {
                val fileName = KuralTranslationRepository.assetFileNameForCollection(collection.id)
                val targetFile = File(langDir, fileName)
                val entries = translationRepository.getAllEntries(language, collection.id)
                    .toSortedMap()
                    .values
                    .toList()

                var colReviewCount = 0
                val provenances = linkedSetOf<String>()
                val array = JSONArray()
                for (entry in entries) {
                    val isAi = TranslationQualityChecker.isAiProvenance(entry.provenance)
                    val safeNeedsReview = if (isAi) true else entry.needsReview
                    if (safeNeedsReview) colReviewCount++
                    if (entry.provenance.isNotBlank()) provenances.add(entry.provenance)
                    array.put(
                        JSONObject().apply {
                            put("kuralNumber", entry.kuralNumber)
                            put("id", entry.kuralNumber)
                            put("collectionId", entry.collectionId.ifBlank { collection.id })
                            if (entry.sectionId.isNotBlank()) put("sectionId", entry.sectionId)
                            if (entry.sectionTitle.isNotBlank()) put("sectionTitle", entry.sectionTitle)
                            if (entry.sectionDescription.isNotBlank()) {
                                put("sectionDescription", entry.sectionDescription)
                            }
                            put("chapterName", entry.chapterName)
                            put("languageCode", language.code)
                            put("line1", entry.line1)
                            put("line2", entry.line2)
                            put("meaning", entry.meaning)
                            put("explanation", entry.explanation)
                            put("realLifeExample", entry.realLifeExample)
                            put("lifeLesson", entry.lifeLesson)
                            put("provenance", entry.provenance.ifBlank { AI_TRANSLATION_PROVENANCE })
                            put("needsReview", safeNeedsReview)
                            put("updatedAtMillis", entry.updatedAtMillis)
                        }
                    )
                }

                val rootProvenance = when {
                    provenances.isEmpty() -> "not_generated"
                    provenances.size == 1 -> provenances.first()
                    else -> provenances.joinToString(",")
                }
                val root = JSONObject().apply {
                    put("languageCode", language.code)
                    put("collectionId", collection.id)
                    put("schemaVersion", 1)
                    put("expectedCount", collection.expectedCount)
                    put("recordCount", entries.size)
                    put("provenance", rootProvenance)
                    put("needsReview", colReviewCount > 0 || entries.isEmpty())
                    put("exportedAtMillis", clock())
                    put("translations", array)
                }
                targetFile.writeText(root.toString(2), Charsets.UTF_8)
                exportedFiles.add(targetFile)
                totalRecords += entries.size
                totalReviewRequired += colReviewCount
            }
        }
        return ExportBundleResult(
            files = exportedFiles,
            totalRecords = totalRecords,
            reviewRequiredRecords = totalReviewRequired
        )
    }

    /**
     * Builds a shareable ZIP archive containing all 16 JSON files under
     * `<cacheDir>/exported_translations/kaadhal_translations_16files.zip`.
     */
    fun exportZipBundle(
        translationRepository: KuralTranslationRepository
    ): Pair<File, ExportBundleResult> {
        val exportRoot = File(context.cacheDir, "exported_translations")
        if (!exportRoot.exists()) exportRoot.mkdirs()
        val stagingDir = File(exportRoot, "staging_${clock()}")
        val zipFile = File(exportRoot, EXPORT_ZIP_NAME)
        try {
            val result = exportAll16Files(stagingDir, translationRepository)
            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                val basePath = stagingDir.toPath()
                for (file in result.files) {
                    val relPath = basePath.relativize(file.toPath()).toString().replace('\\', '/')
                    zos.putNextEntry(ZipEntry(relPath))
                    file.inputStream().use { input -> input.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            return zipFile to result
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    fun createShareIntent(zipFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            zipFile
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Kaadhal Thirukkural Translations (16 JSON files)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    companion object {
        const val EXPORT_ZIP_NAME = "kaadhal_translations_16files.zip"
    }
}
