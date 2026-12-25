package com.example.data

import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TargetProgressUi(
    val language: AppLanguage,
    val collection: KuralCollection,
    val completedCount: Int,
    val pendingCount: Int,
    val failedCount: Int,
    val reviewRequiredCount: Int,
    val nextCursorId: Int,
    val status: TranslationJobStatus,
    val lastErrorSummary: String = "",
    val lastUpdatedAtMillis: Long = 0L
) {
    val expectedCount: Int get() = collection.expectedCount
    val progressFraction: Float
        get() = if (expectedCount <= 0) 0f else (completedCount.toFloat() / expectedCount.toFloat()).coerceIn(0f, 1f)
}

data class TranslationManagerUiState(
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val selectedCollection: KuralCollection = KuralCollection.THIRUVALLUVAR,
    val targets: List<TargetProgressUi> = emptyList(),
    val budgetConfig: TranslationBudgetConfig = TranslationBudgetConfig(),
    val versesGeneratedToday: Int = 0,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val activeLanguage: AppLanguage? = null,
    val activeCollection: KuralCollection? = null,
    val runGeneratedCount: Int = 0,
    val runFailedCount: Int = 0,
    val consecutiveQuotaErrors: Int = 0,
    val statusMessage: String = "",
    val lastExportSummary: String = "",
    val lastExportZip: File? = null
) {
    val remainingDailyQuota: Int
        get() = (budgetConfig.dailyLimit - versesGeneratedToday).coerceAtLeast(0)

    val totalCompletedAllTargets: Int
        get() = targets.sumOf { it.completedCount }

    val totalExpectedAllTargets: Int
        get() = targets.sumOf { it.expectedCount }

    fun targetFor(language: AppLanguage, collection: KuralCollection): TargetProgressUi? =
        targets.firstOrNull { it.language == language && it.collection == collection }
}

/**
 * Resumable, budgeted, Admin/Owner-only batch translation manager backed by Firebase AI Logic.
 *
 * Guarantees:
 * - Never starts automatically or processes all 21,280 records without explicit confirmation.
 * - Requires verified Owner/Admin authorization (`isOwnerAuthorized`).
 * - Uses conservative 5-verse batches with pacing delays and exponential retry backoff.
 * - Persists every successful batch atomically AND updates durable progress independently.
 * - Never overwrites already valid completed translations.
 * - Automatically halts with `STOPPED_QUOTA` after repeated quota/429 errors.
 * - Supports Pause, Resume, Cancel, and exact next-missing-verse resumption across restarts.
 */
class TranslationBatchManager(
    private val translationRepository: KuralTranslationRepository,
    private val generationStore: TranslationGenerationStore,
    private val sourceLoader: suspend (KuralCollection) -> List<KuralEntity>,
    private val batchExecutor: suspend (AppLanguage, List<KuralEntity>) -> KuralBatchTranslationResult,
    private val isOwnerAuthorized: () -> Boolean,
    private val delayFn: suspend (Long) -> Unit = { ms -> delay(ms) },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) {
    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<TranslationManagerUiState> = _uiState.asStateFlow()

    @Volatile
    private var paused: Boolean = false

    @Volatile
    private var cancelled: Boolean = false

    private var activeJob: Job? = null

    private fun buildInitialState(): TranslationManagerUiState {
        val snapshot = generationStore.loadState()
        val targets = buildTargetList(snapshot)
        return TranslationManagerUiState(
            targets = targets,
            budgetConfig = snapshot.budgetConfig,
            versesGeneratedToday = snapshot.versesGeneratedToday
        )
    }

    private fun buildTargetList(snapshot: TranslationGenerationStateSnapshot): List<TargetProgressUi> {
        val collections = listOf(KuralCollection.THIRUVALLUVAR, KuralCollection.ORIGINAL_KAADHAL)
        return buildList {
            for (lang in TranslationQualityChecker.TARGET_LANGUAGES) {
                for (col in collections) {
                    val key = generationStore.jobKey(lang.code, col.id)
                    val record = snapshot.jobs[key]
                    val cachedMap = translationRepository.getAllEntries(lang, col.id)
                    val completedIds = cachedMap.keys.filter { id ->
                        val entry = cachedMap[id]
                        entry != null && TranslationQualityChecker.validateEntry(entry, lang).isEmpty()
                    }.toSet()
                    val reviewCount = cachedMap.values.count { it.needsReview }
                    val failedIds = (record?.failedReasons.orEmpty().keys) - completedIds
                    val nextCursor = (1..col.expectedCount).firstOrNull { it !in completedIds }
                        ?: (col.expectedCount + 1)
                    val completedCount = completedIds.size
                    val pendingCount = (col.expectedCount - completedCount).coerceAtLeast(0)
                    val status = when {
                        completedCount >= col.expectedCount -> TranslationJobStatus.COMPLETED
                        record != null -> record.lastStatus
                        else -> TranslationJobStatus.IDLE
                    }
                    add(
                        TargetProgressUi(
                            language = lang,
                            collection = col,
                            completedCount = completedCount,
                            pendingCount = pendingCount,
                            failedCount = failedIds.size,
                            reviewRequiredCount = reviewCount,
                            nextCursorId = nextCursor,
                            status = status,
                            lastErrorSummary = record?.lastErrorSummary.orEmpty(),
                            lastUpdatedAtMillis = record?.lastUpdatedAtMillis ?: 0L
                        )
                    )
                }
            }
        }
    }

    fun selectLanguage(language: AppLanguage) {
        if (language in TranslationQualityChecker.TARGET_LANGUAGES) {
            _uiState.update { it.copy(selectedLanguage = language) }
        }
    }

    fun selectCollection(collection: KuralCollection) {
        _uiState.update { it.copy(selectedCollection = collection) }
    }

    fun syncProgressFromCache() {
        val snapshot = generationStore.loadState()
        _uiState.update { state ->
            state.copy(
                targets = buildTargetList(snapshot),
                budgetConfig = snapshot.budgetConfig,
                versesGeneratedToday = snapshot.versesGeneratedToday
            )
        }
    }

    fun updateBudgetConfig(
        maxVersesPerRun: Int,
        dailyLimit: Int,
        pacingDelayMs: Long = _uiState.value.budgetConfig.pacingDelayMs
    ) {
        val updated = generationStore.updateBudgetConfig(
            _uiState.value.budgetConfig.copy(
                maxVersesPerRun = maxVersesPerRun,
                dailyLimit = dailyLimit,
                pacingDelayMs = pacingDelayMs
            )
        )
        _uiState.update {
            it.copy(
                budgetConfig = updated.budgetConfig,
                versesGeneratedToday = updated.versesGeneratedToday,
                targets = buildTargetList(updated)
            )
        }
    }

    fun clearFailuresForTarget(language: AppLanguage, collection: KuralCollection) {
        val updated = generationStore.updateJobRecord(language.code, collection.id) { record ->
            record.copy(failedReasons = emptyMap(), lastErrorSummary = "")
        }
        _uiState.update { it.copy(targets = buildTargetList(updated)) }
    }

    fun pause() {
        if (!_uiState.value.isRunning) return
        paused = true
        val lang = _uiState.value.activeLanguage
        val col = _uiState.value.activeCollection
        if (lang != null && col != null) {
            val updated = generationStore.updateJobRecord(lang.code, col.id) { record ->
                record.copy(lastStatus = TranslationJobStatus.PAUSED)
            }
            _uiState.update {
                it.copy(
                    isPaused = true,
                    statusMessage = "Paused — ready to resume from next missing verse.",
                    targets = buildTargetList(updated)
                )
            }
        } else {
            _uiState.update { it.copy(isPaused = true) }
        }
    }

    fun resume() {
        if (!_uiState.value.isRunning) return
        paused = false
        val lang = _uiState.value.activeLanguage
        val col = _uiState.value.activeCollection
        if (lang != null && col != null) {
            val updated = generationStore.updateJobRecord(lang.code, col.id) { record ->
                record.copy(lastStatus = TranslationJobStatus.RUNNING)
            }
            _uiState.update {
                it.copy(
                    isPaused = false,
                    statusMessage = "Resuming ${lang.englishName} (${col.id})...",
                    targets = buildTargetList(updated)
                )
            }
        } else {
            _uiState.update { it.copy(isPaused = false) }
        }
    }

    fun cancel() {
        cancelled = true
        paused = false
        activeJob?.cancel()
        val lang = _uiState.value.activeLanguage
        val col = _uiState.value.activeCollection
        if (lang != null && col != null) {
            val updated = generationStore.updateJobRecord(lang.code, col.id) { record ->
                record.copy(lastStatus = TranslationJobStatus.CANCELLED)
            }
            _uiState.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    activeLanguage = null,
                    activeCollection = null,
                    statusMessage = "Cancelled. Completed batches remain safely saved.",
                    targets = buildTargetList(updated)
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    statusMessage = "Cancelled."
                )
            }
        }
    }

    /**
     * Starts a confirmed, budgeted run for a single `(language, collection)` pair.
     * Refuses to execute unless:
     * 1. Caller is authorized Owner/Admin (`isOwnerAuthorized() == true`).
     * 2. Explicit user confirmation was granted (`userConfirmed == true`).
     * 3. Language is one of the 8 target non-Tamil languages.
     */
    fun startRun(
        language: AppLanguage,
        collection: KuralCollection,
        userConfirmed: Boolean
    ): Boolean {
        if (!isOwnerAuthorized()) {
            _uiState.update { it.copy(statusMessage = "Blocked: Admin/Owner authorization required.") }
            return false
        }
        if (!userConfirmed) {
            _uiState.update { it.copy(statusMessage = "Blocked: Explicit confirmation required before starting.") }
            return false
        }
        if (language !in TranslationQualityChecker.TARGET_LANGUAGES) {
            _uiState.update { it.copy(statusMessage = "Unsupported target language: ${language.code}") }
            return false
        }
        if (_uiState.value.isRunning) {
            _uiState.update { it.copy(statusMessage = "A translation job is already running.") }
            return false
        }

        val initialSnapshot = generationStore.loadState()
        val remainingToday = (initialSnapshot.budgetConfig.dailyLimit - initialSnapshot.versesGeneratedToday)
            .coerceAtLeast(0)
        if (remainingToday <= 0) {
            _uiState.update {
                it.copy(
                    versesGeneratedToday = initialSnapshot.versesGeneratedToday,
                    statusMessage = "Daily limit (${initialSnapshot.budgetConfig.dailyLimit}) reached. Try again tomorrow (IST)."
                )
            }
            return false
        }

        paused = false
        cancelled = false
        _uiState.update {
            it.copy(
                selectedLanguage = language,
                selectedCollection = collection,
                isRunning = true,
                isPaused = false,
                activeLanguage = language,
                activeCollection = collection,
                runGeneratedCount = 0,
                runFailedCount = 0,
                consecutiveQuotaErrors = 0,
                statusMessage = "Starting ${language.englishName} (${collection.id})..."
            )
        }

        activeJob = scope.launch {
            executeRunSuspend(language, collection)
        }
        return true
    }

    /**
     * Suspend entry point for deterministic Robolectric testing and sequential execution.
     */
    internal suspend fun executeRunSuspend(
        language: AppLanguage,
        collection: KuralCollection
    ) {
        try {
            val snapshot = generationStore.loadState()
            val config = snapshot.budgetConfig.sanitized()
            val remainingToday = (config.dailyLimit - snapshot.versesGeneratedToday).coerceAtLeast(0)
            val runCap = minOf(config.maxVersesPerRun, remainingToday)

            val allSources = sourceLoader(collection).sortedBy { it.kuralNumber }
            val existingEntries = translationRepository.getAllEntries(language, collection.id)
            val missingSources = allSources.filter { src ->
                val existing = existingEntries[src.kuralNumber]
                existing == null || TranslationQualityChecker.validateEntry(existing, language, src).isNotEmpty()
            }.filter { src ->
                // Never overwrite a valid already-completed entry even if source audit had warnings.
                val existing = existingEntries[src.kuralNumber]
                existing == null || !KuralTranslationRepository.isRenderable(existing) ||
                    TranslationQualityChecker.validateEntry(existing, language, src).isNotEmpty()
            }

            if (missingSources.isEmpty()) {
                val updated = generationStore.updateJobRecord(language.code, collection.id) { record ->
                    record.copy(
                        completedIds = existingEntries.keys,
                        failedReasons = emptyMap(),
                        reviewRequiredCount = existingEntries.values.count { it.needsReview },
                        nextCursorId = collection.expectedCount + 1,
                        lastStatus = TranslationJobStatus.COMPLETED,
                        lastErrorSummary = ""
                    )
                }
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        activeLanguage = null,
                        activeCollection = null,
                        statusMessage = "${language.englishName} (${collection.id}) is already complete.",
                        targets = buildTargetList(updated)
                    )
                }
                return
            }

            val planned = missingSources.take(runCap)
            val batches = planned.chunked(KuralAiTranslator.MAX_BATCH_SIZE)
            var runSaved = 0
            var runFailed = 0
            var consecutiveQuota = 0
            var finalStatus = TranslationJobStatus.PAUSED
            var finalMessage = "Run finished ($runCap-verse cap). Saved $runSaved verse(s)."

            generationStore.updateJobRecord(language.code, collection.id) { record ->
                record.copy(
                    lastStatus = TranslationJobStatus.RUNNING,
                    lastErrorSummary = ""
                )
            }

            for ((batchIndex, batch) in batches.withIndex()) {
                if (cancelled) {
                    finalStatus = TranslationJobStatus.CANCELLED
                    finalMessage = "Cancelled after saving $runSaved verse(s)."
                    break
                }
                while (paused && !cancelled) {
                    delayFn(250L)
                }
                if (cancelled) {
                    finalStatus = TranslationJobStatus.CANCELLED
                    finalMessage = "Cancelled after saving $runSaved verse(s)."
                    break
                }
                if (batchIndex > 0 && config.pacingDelayMs > 0L) {
                    delayFn(config.pacingDelayMs)
                }

                val result = executeBatchWithRetry(language, batch)
                when (result) {
                    is KuralBatchTranslationResult.Success -> {
                        consecutiveQuota = 0
                        val sourceByNum = batch.associateBy { it.kuralNumber }
                        val safeEntries = result.entries.map { entry ->
                            entry.copy(
                                provenance = entry.provenance.ifBlank { AI_TRANSLATION_PROVENANCE },
                                needsReview = true
                            )
                        }
                        val saved = translationRepository.saveTranslationsBatch(
                            entries = safeEntries,
                            sourceKuralsByNumber = sourceByNum,
                            overwriteExisting = false
                        )
                        val savedIds = safeEntries.map { it.kuralNumber }.toSet()
                        val missingInBatch = batch.map { it.kuralNumber }.filter { it !in savedIds }
                        runSaved += saved
                        runFailed += missingInBatch.size

                        val mergedAfter = translationRepository.getAllEntries(language, collection.id)
                        val completedIds = mergedAfter.keys.toSet()
                        val nextCursor = (1..collection.expectedCount).firstOrNull { it !in completedIds }
                            ?: (collection.expectedCount + 1)
                        val updatedSnap = generationStore.updateJobRecord(
                            languageCode = language.code,
                            collectionId = collection.id,
                            additionalGeneratedToday = saved
                        ) { record ->
                            val newFailed = record.failedReasons.toMutableMap()
                            savedIds.forEach { newFailed.remove(it) }
                            missingInBatch.forEach { id ->
                                val reasons = result.validationIssues[id]?.joinToString(", ")
                                    ?: "skipped_or_invalid"
                                newFailed[id] = reasons
                            }
                            record.copy(
                                completedIds = completedIds,
                                failedReasons = newFailed,
                                reviewRequiredCount = mergedAfter.values.count { it.needsReview },
                                nextCursorId = nextCursor,
                                lastStatus = if (completedIds.size >= collection.expectedCount) {
                                    TranslationJobStatus.COMPLETED
                                } else {
                                    TranslationJobStatus.RUNNING
                                },
                                lastErrorSummary = if (missingInBatch.isNotEmpty()) {
                                    "${missingInBatch.size} verse(s) failed validation in batch"
                                } else {
                                    ""
                                }
                            )
                        }
                        _uiState.update {
                            it.copy(
                                runGeneratedCount = runSaved,
                                runFailedCount = runFailed,
                                consecutiveQuotaErrors = 0,
                                versesGeneratedToday = updatedSnap.versesGeneratedToday,
                                targets = buildTargetList(updatedSnap),
                                statusMessage = "Saved batch ${batchIndex + 1}/${batches.size} ($runSaved saved so far)."
                            )
                        }
                        if (completedIds.size >= collection.expectedCount) {
                            finalStatus = TranslationJobStatus.COMPLETED
                            finalMessage = "Completed ${language.englishName} (${collection.id})!"
                            break
                        }
                    }

                    is KuralBatchTranslationResult.Failure -> {
                        runFailed += batch.size
                        val errorText = result.detail.ifBlank { result.reason.name }
                        if (result.reason == TranslationFailureReason.QUOTA_EXCEEDED) {
                            consecutiveQuota++
                        } else {
                            consecutiveQuota = 0
                        }
                        val updatedSnap = generationStore.updateJobRecord(
                            language.code,
                            collection.id
                        ) { record ->
                            val newFailed = record.failedReasons.toMutableMap()
                            batch.forEach { k -> newFailed[k.kuralNumber] = "${result.reason.name}: $errorText" }
                            record.copy(
                                failedReasons = newFailed,
                                lastStatus = if (consecutiveQuota >= config.maxConsecutiveQuotaErrors) {
                                    TranslationJobStatus.STOPPED_QUOTA
                                } else {
                                    TranslationJobStatus.ERROR
                                },
                                lastErrorSummary = errorText
                            )
                        }
                        _uiState.update {
                            it.copy(
                                runFailedCount = runFailed,
                                consecutiveQuotaErrors = consecutiveQuota,
                                targets = buildTargetList(updatedSnap),
                                statusMessage = "Batch ${batchIndex + 1} failed: ${result.reason.name}"
                            )
                        }
                        if (consecutiveQuota >= config.maxConsecutiveQuotaErrors) {
                            finalStatus = TranslationJobStatus.STOPPED_QUOTA
                            finalMessage = "Auto-stopped after $consecutiveQuota consecutive quota/429 errors. Progress safely saved."
                            break
                        }
                    }
                }
            }

            if (finalStatus == TranslationJobStatus.PAUSED) {
                finalMessage = "Run cap reached: saved $runSaved verse(s), $runFailed failed. Resume anytime."
            }
            val finalSnap = generationStore.updateJobRecord(language.code, collection.id) { record ->
                record.copy(
                    lastStatus = finalStatus,
                    lastErrorSummary = if (finalStatus == TranslationJobStatus.STOPPED_QUOTA) finalMessage else record.lastErrorSummary
                )
            }
            _uiState.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    activeLanguage = null,
                    activeCollection = null,
                    runGeneratedCount = runSaved,
                    runFailedCount = runFailed,
                    consecutiveQuotaErrors = consecutiveQuota,
                    versesGeneratedToday = finalSnap.versesGeneratedToday,
                    targets = buildTargetList(finalSnap),
                    statusMessage = finalMessage
                )
            }
        } catch (e: CancellationException) {
            val snap = generationStore.updateJobRecord(language.code, collection.id) { record ->
                record.copy(lastStatus = TranslationJobStatus.CANCELLED)
            }
            _uiState.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    activeLanguage = null,
                    activeCollection = null,
                    targets = buildTargetList(snap),
                    statusMessage = "Cancelled. Completed batches remain safely saved."
                )
            }
            throw e
        } catch (e: Exception) {
            val snap = generationStore.updateJobRecord(language.code, collection.id) { record ->
                record.copy(
                    lastStatus = TranslationJobStatus.ERROR,
                    lastErrorSummary = e.localizedMessage.orEmpty()
                )
            }
            _uiState.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    activeLanguage = null,
                    activeCollection = null,
                    targets = buildTargetList(snap),
                    statusMessage = "Stopped due to error: ${e.localizedMessage.orEmpty()}"
                )
            }
        }
    }

    private suspend fun executeBatchWithRetry(
        language: AppLanguage,
        batch: List<KuralEntity>,
        maxRetries: Int = 3
    ): KuralBatchTranslationResult {
        var attempt = 0
        var lastFailure: KuralBatchTranslationResult.Failure? = null
        while (attempt <= maxRetries) {
            if (cancelled) {
                throw CancellationException("Translation job cancelled")
            }
            val result = batchExecutor(language, batch)
            if (result is KuralBatchTranslationResult.Success) {
                return result
            }
            val failure = result as KuralBatchTranslationResult.Failure
            lastFailure = failure
            val retryable = failure.reason == TranslationFailureReason.TIMEOUT ||
                failure.reason == TranslationFailureReason.NETWORK_OR_SERVICE
            if (!retryable || attempt == maxRetries) {
                return failure
            }
            val backoffMs = 2_000L * (1L shl attempt) // 2s, 4s, 8s
            delayFn(backoffMs)
            attempt++
        }
        return lastFailure ?: KuralBatchTranslationResult.Failure(
            reason = TranslationFailureReason.NETWORK_OR_SERVICE,
            detail = "Exhausted retries."
        )
    }

    suspend fun exportZipBundle(): Result<Pair<File, ExportBundleResult>> = withContext(ioDispatcher) {
        if (!isOwnerAuthorized()) {
            return@withContext Result.failure(SecurityException("Admin/Owner authorization required."))
        }
        runCatching {
            val pair = generationStore.exportZipBundle(translationRepository)
            _uiState.update {
                it.copy(
                    lastExportZip = pair.first,
                    lastExportSummary = "Exported ${pair.second.files.size} JSON files (${pair.second.totalRecords} records, ${pair.second.reviewRequiredRecords} needsReview)."
                )
            }
            pair
        }
    }
}
