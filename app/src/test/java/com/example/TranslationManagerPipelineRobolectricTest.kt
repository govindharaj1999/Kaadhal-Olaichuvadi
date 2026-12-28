package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.AI_TRANSLATION_PROVENANCE
import com.example.data.AppLanguage
import com.example.data.KuralAiTranslator
import com.example.data.KuralBatchTranslationResult
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralTranslationEntry
import com.example.data.KuralTranslationRepository
import com.example.data.TargetProgressUi
import com.example.data.TranslationBatchManager
import com.example.data.TranslationBudgetConfig
import com.example.data.TranslationFailureReason
import com.example.data.TranslationGenerationStore
import com.example.data.TranslationJobStatus
import com.example.data.TranslationManagerUiState
import com.example.data.TranslationQualityChecker
import com.example.ui.i18n.ProvideAppLanguage
import com.example.ui.screens.AdminTranslationManagerScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TranslationManagerPipelineRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var repo: KuralTranslationRepository
    private lateinit var storeDir: File
    private lateinit var exportDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repo = KuralTranslationRepository(context)
        repo.clearLocalCache()
        storeDir = File(context.cacheDir, "test_translation_jobs_${System.nanoTime()}").apply { mkdirs() }
        exportDir = File(context.cacheDir, "test_export_16_${System.nanoTime()}").apply { mkdirs() }
    }

    private fun tamilSource(num: Int): KuralEntity = KuralEntity(
        uid = "tv_$num",
        collectionId = KuralCollection.THIRUVALLUVAR.id,
        sectionId = "tv_aram",
        kuralNumber = num,
        chapterName = "கடவுள் வாழ்த்து",
        line1 = "அகர முதல எழுத்தெல்லாம் ஆதி",
        line2 = "பகவன் முதற்றே உலகு",
        meaning = "எழுத்துக்கள் எல்லாம் அகரத்தை முதலாக உடையன.",
        explanation = "உலகம் இறைவனை முதலாக உடையது என்பதே இக்குறளின் பொருள்."
    )

    private fun validEntry(
        num: Int,
        lang: AppLanguage,
        line1: String,
        line2: String,
        meaning: String,
        explanation: String,
        chapterName: String,
        needsReview: Boolean = true,
        provenance: String = AI_TRANSLATION_PROVENANCE
    ): KuralTranslationEntry = KuralTranslationEntry(
        kuralNumber = num,
        languageCode = lang.code,
        line1 = line1,
        line2 = line2,
        meaning = meaning,
        explanation = explanation,
        chapterName = chapterName,
        collectionId = KuralCollection.THIRUVALLUVAR.id,
        sectionId = "tv_aram",
        provenance = provenance,
        needsReview = needsReview
    )

    @Test
    fun qualityChecker_pilotAcrossAll8Scripts_passesCleanEntries() {
        val fixtures = listOf(
            Triple(AppLanguage.ENGLISH, "In Praise of God", listOf("As A is the first of all letters", "The Eternal is first in the world", "All letters begin with A.", "The world has its beginning in the Divine.")),
            Triple(AppLanguage.HINDI, "ईश्वर की स्तुति", listOf("जैसे सभी अक्षरों का आदि अ है", "वैसे ही जगत का आदि परमेश्वर है", "सभी अक्षर अ से आरंभ होते हैं।", "संपूर्ण संसार का मूल आदि ईश्वर है।")),
            Triple(AppLanguage.TELUGU, "భగవత్ స్తుతి", listOf("అక్షరాలన్నింటికీ ఆది అకారము", "లోకానికంతటికీ ఆది భగవంతుడు", "అన్ని అక్షరాలు అకారంతో మొదలవుతాయి.", "ఈ ప్రపంచం భగవంతునితోనే ఆరంభమవుతుంది.")),
            Triple(AppLanguage.KANNADA, "ಭಗವಂತನ ಸ್ತುತಿ", listOf("ಎಲ್ಲಾ ಅಕ್ಷರಗಳಿಗೂ ಅಕಾರವೇ ಆದಿ", "ಜಗತ್ತಿಗೆಲ್ಲಾ ಭಗವಂತನೇ ಆದಿ", "ಎಲ್ಲಾ ಅಕ್ಷರಗಳು ಅಕಾರದಿಂದ ಆರಂಭವಾಗುತ್ತವೆ.", "ಈ ಲೋಕದ ಮೂಲ ಭಗವಂತನಾಗಿದ್ದಾನೆ.")),
            Triple(AppLanguage.MALAYALAM, "ഈശ്വരസ്തുതി", listOf("എല്ലാ അക്ഷരങ്ങൾക്കും ആദി അകാരം", "ലോകത്തിനാകെ ആദി ഭഗവാൻ", "എല്ലാ അക്ഷരങ്ങളും അകാരത്തിൽ തുടങ്ങുന്നു.", "ഈ ലോകത്തിന്റെ മൂലം ദൈവമാണ്.")),
            Triple(AppLanguage.MARATHI, "ईश्वर स्तुती", listOf("सर्व अक्षरांचे मूळ अकार आहे", "तसेच जगाचे मूळ परमेश्वर आहे", "सर्व अक्षरे अकाराने सुरू होतात.", "संपूर्ण विश्वाचे मूळ आदि ईश्वर आहे.")),
            Triple(AppLanguage.GUJARATI, "ઈશ્વર સ્તુતિ", listOf("સર્વ અક્ષરોનું આદિ અકાર છે", "તેમ જગતનું આદિ પરમેશ્વર છે", "બધા અક્ષરો અકારથી શરૂ થાય છે.", "સમગ્ર વિશ્વનું મૂળ ઈશ્વર છે.")),
            Triple(AppLanguage.BENGALI, "ঈশ্বর স্তুতি", listOf("সকল অক্ষরের আদি অ-কার", "তেমনই জগতের আদি পরমেশ্বর", "সব অক্ষর অ দিয়ে শুরু হয়।", "এই সমগ্র জগতের মূল হলেন ঈশ্বর।"))
        )
        assertEquals(8, fixtures.size)
        for ((lang, chapter, texts) in fixtures) {
            val entries = (1..5).map { id ->
                validEntry(
                    num = id,
                    lang = lang,
                    line1 = texts[0],
                    line2 = texts[1],
                    meaning = texts[2],
                    explanation = texts[3],
                    chapterName = chapter
                )
            }
            val sources = (1..5).map { tamilSource(it) }
            val report = TranslationQualityChecker.validateDataset(
                entries = entries,
                language = lang,
                collectionId = KuralCollection.THIRUVALLUVAR.id,
                sourceKurals = sources,
                expectedIds = 1..5
            )
            assertTrue("Expected ${lang.code} pilot to pass: $report", report.isCompleteAndValid)
            assertEquals(5, report.reviewRequiredCount)
        }
    }

    @Test
    fun qualityChecker_catchesLeakageMissingFieldsDuplicatesAndHumanReviewMislabel() {
        val source = tamilSource(1)
        val leak = validEntry(
            num = 1,
            lang = AppLanguage.ENGLISH,
            line1 = "As A is first அகர",
            line2 = "The Eternal is first in the world",
            meaning = "Letters start with A.",
            explanation = "Detailed explanation in English.",
            chapterName = "Praise of God"
        )
        assertTrue(
            TranslationQualityChecker.ISSUE_TAMIL_LEAK in
                TranslationQualityChecker.validateEntry(leak, AppLanguage.ENGLISH, source)
        )

        val missingChapterAndExpl = validEntry(
            num = 2,
            lang = AppLanguage.HINDI,
            line1 = "जैसे सभी अक्षरों का आदि अ है",
            line2 = "वैसे ही जगत का आदि परमेश्वर है",
            meaning = "सभी अक्षर अ से शुरू होते हैं।",
            explanation = "",
            chapterName = ""
        )
        val issues2 = TranslationQualityChecker.validateEntry(missingChapterAndExpl, AppLanguage.HINDI, tamilSource(2))
        assertTrue(TranslationQualityChecker.ISSUE_MISSING_EXPLANATION in issues2)
        assertTrue(TranslationQualityChecker.ISSUE_MISSING_CHAPTER_NAME in issues2)

        val falselyReviewed = validEntry(
            num = 3,
            lang = AppLanguage.ENGLISH,
            line1 = "Line one in English",
            line2 = "Line two in English",
            meaning = "Meaning in English.",
            explanation = "Explanation in English.",
            chapterName = "Chapter One",
            needsReview = false,
            provenance = AI_TRANSLATION_PROVENANCE
        )
        assertTrue(
            TranslationQualityChecker.ISSUE_AI_MARKED_REVIEWED in
                TranslationQualityChecker.validateEntry(falselyReviewed, AppLanguage.ENGLISH, tamilSource(3))
        )

        val report = TranslationQualityChecker.validateDataset(
            entries = listOf(falselyReviewed, falselyReviewed),
            language = AppLanguage.ENGLISH,
            collectionId = KuralCollection.THIRUVALLUVAR.id,
            sourceKurals = (1..5).map { tamilSource(it) },
            expectedIds = 1..5
        )
        assertEquals(listOf(3), report.duplicateIds)
        assertEquals(listOf(1, 2, 4, 5), report.missingIds)
        assertFalse(report.isCompleteAndValid)
    }

    @Test
    fun detectTruncatedJson_identifiesIncompleteAndValidPayloads() {
        assertTrue(TranslationQualityChecker.detectTruncatedJson(""))
        assertTrue(TranslationQualityChecker.detectTruncatedJson("{\"translations\":[{\"kuralNumber\":1"))
        assertTrue(TranslationQualityChecker.detectTruncatedJson("{\"translations\":[{\"kuralNumber\":1,},]}"))
        assertFalse(TranslationQualityChecker.detectTruncatedJson("{\"translations\":[{\"kuralNumber\":1,\"line1\":\"ok\"}]}"))
    }

    @Test
    fun isQuotaError_distinguishesQuotaFromAuthErrors() {
        assertTrue(KuralAiTranslator.isQuotaError(RuntimeException("HTTP 429 Too Many Requests")))
        assertTrue(KuralAiTranslator.isQuotaError(RuntimeException("RESOURCE_EXHAUSTED: quota exceeded")))
        assertFalse(KuralAiTranslator.isQuotaError(RuntimeException("App Check token invalid 403")))
        assertFalse(KuralAiTranslator.isQuotaError(RuntimeException("HTTP 401 Unauthorized")))
    }

    @Test
    fun batchManager_enforcesAuthConfirmationResumeNoOverwriteAndBackoff() = runBlocking {
        var nowMs = 1_700_000_000_000L
        val store = TranslationGenerationStore(context, stateDirOverride = storeDir, clock = { nowMs })
        val sources = (1..10).map { tamilSource(it) }

        // Pre-seed valid Kural #1 so we prove manager NEVER overwrites it.
        val originalEntry1 = validEntry(
            num = 1,
            lang = AppLanguage.ENGLISH,
            line1 = "Original preserved line 1",
            line2 = "Original preserved line 2",
            meaning = "Original preserved meaning",
            explanation = "Original preserved explanation",
            chapterName = "Praise of God"
        )
        repo.saveTranslation(originalEntry1, sources.first())

        val delays = mutableListOf<Long>()
        val requestedIds = mutableListOf<List<Int>>()
        var attemptCount = 0

        val manager = TranslationBatchManager(
            translationRepository = repo,
            generationStore = store,
            sourceLoader = { sources },
            batchExecutor = { lang, batch ->
                requestedIds.add(batch.map { it.kuralNumber })
                attemptCount++
                if (attemptCount == 1) {
                    // Transient error triggers exponential retry backoff (2000ms)
                    KuralBatchTranslationResult.Failure(
                        reason = TranslationFailureReason.TIMEOUT,
                        detail = "Simulated transient timeout"
                    )
                } else {
                    KuralBatchTranslationResult.Success(
                        entries = batch.map { k ->
                            validEntry(
                                num = k.kuralNumber,
                                lang = lang,
                                line1 = "Translated line one for ${k.kuralNumber}",
                                line2 = "Translated line two for ${k.kuralNumber}",
                                meaning = "Translated meaning for ${k.kuralNumber}",
                                explanation = "Detailed explanation for ${k.kuralNumber}",
                                chapterName = "In Praise of God"
                            )
                        },
                        skippedCount = 0
                    )
                }
            },
            isOwnerAuthorized = { false },
            delayFn = { ms -> delays.add(ms) }
        )

        // 1. Unauthorized blocked
        assertFalse(manager.startRun(AppLanguage.ENGLISH, KuralCollection.THIRUVALLUVAR, userConfirmed = true))

        // 2. Authorized but unconfirmed blocked
        val authorizedManager = TranslationBatchManager(
            translationRepository = repo,
            generationStore = store,
            sourceLoader = { sources },
            batchExecutor = { _, _ -> KuralBatchTranslationResult.Success(emptyList(), 0) },
            isOwnerAuthorized = { true },
            delayFn = { ms -> delays.add(ms) }
        )
        assertFalse(authorizedManager.startRun(AppLanguage.ENGLISH, KuralCollection.THIRUVALLUVAR, userConfirmed = false))

        // 3. Confirmed 5-verse pilot skips #1 and translates #2..#6 with retry backoff
        val pilotManager = TranslationBatchManager(
            translationRepository = repo,
            generationStore = store,
            sourceLoader = { sources },
            batchExecutor = { lang, batch ->
                requestedIds.add(batch.map { it.kuralNumber })
                attemptCount++
                if (attemptCount == 1) {
                    KuralBatchTranslationResult.Failure(TranslationFailureReason.TIMEOUT, "transient")
                } else {
                    KuralBatchTranslationResult.Success(
                        entries = batch.map { k ->
                            validEntry(
                                num = k.kuralNumber,
                                lang = lang,
                                line1 = "English line one verse ${k.kuralNumber}",
                                line2 = "English line two verse ${k.kuralNumber}",
                                meaning = "English meaning verse ${k.kuralNumber}",
                                explanation = "English explanation verse ${k.kuralNumber}",
                                chapterName = "In Praise of God"
                            )
                        },
                        skippedCount = 0
                    )
                }
            },
            isOwnerAuthorized = { true },
            delayFn = { ms -> delays.add(ms) }
        )
        pilotManager.updateBudgetConfig(maxVersesPerRun = 5, dailyLimit = 50, pacingDelayMs = 4_000L)
        pilotManager.executeRunSuspend(AppLanguage.ENGLISH, KuralCollection.THIRUVALLUVAR)

        assertEquals(listOf(2, 3, 4, 5, 6), requestedIds.first())
        assertTrue("Expected exponential retry backoff 2000ms", delays.contains(2_000L))

        val afterEntries = repo.getAllEntries(AppLanguage.ENGLISH, KuralCollection.THIRUVALLUVAR.id)
        assertEquals("Original preserved line 1", afterEntries[1]?.line1)
        assertEquals(256, afterEntries.size)

        // Independent store survives fresh restart and resumes at cursor #7
        val reloadedStore = TranslationGenerationStore(context, stateDirOverride = storeDir, clock = { nowMs })
        val persisted = reloadedStore.loadState()
        val job = persisted.jobs[reloadedStore.jobKey("en", KuralCollection.THIRUVALLUVAR.id)]!!
        assertEquals(7, job.nextCursorId)
        assertEquals(5, persisted.versesGeneratedToday)
        assertEquals(6, job.reviewRequiredCount)
    }

    @Test
    fun batchManager_autoStopsOnRepeatedQuotaErrors() = runBlocking {
        val store = TranslationGenerationStore(context, stateDirOverride = storeDir)
        val sources = (1..15).map { tamilSource(it) }
        var callCount = 0

        val manager = TranslationBatchManager(
            translationRepository = repo,
            generationStore = store,
            sourceLoader = { sources },
            batchExecutor = { _, _ ->
                callCount++
                KuralBatchTranslationResult.Failure(
                    reason = TranslationFailureReason.QUOTA_EXCEEDED,
                    detail = "HTTP 429 quota exceeded"
                )
            },
            isOwnerAuthorized = { true },
            delayFn = {}
        )
        manager.updateBudgetConfig(maxVersesPerRun = 15, dailyLimit = 50, pacingDelayMs = 0L)
        manager.executeRunSuspend(AppLanguage.HINDI, KuralCollection.THIRUVALLUVAR)

        assertEquals("Must stop after 2 consecutive quota errors", 2, callCount)
        assertEquals(
            TranslationJobStatus.STOPPED_QUOTA,
            manager.uiState.value.targetFor(AppLanguage.HINDI, KuralCollection.THIRUVALLUVAR)?.status
        )
    }

    @Test
    fun exportAll16Files_writesExactSchemaAndPreservesNeedsReviewAndProvenance() {
        val store = TranslationGenerationStore(context, stateDirOverride = storeDir)
        repo.saveTranslation(
            validEntry(
                num = 1,
                lang = AppLanguage.ENGLISH,
                line1 = "As A is first of letters",
                line2 = "The Eternal is first in the world",
                meaning = "All letters start with A.",
                explanation = "Detailed explanation in English.",
                chapterName = "Praise of God",
                needsReview = true,
                provenance = AI_TRANSLATION_PROVENANCE
            ),
            tamilSource(1)
        )

        val result = store.exportAll16Files(exportDir, repo)
        assertEquals(16, result.files.size)
        assertEquals(1252, result.totalRecords)
        assertEquals(1, result.reviewRequiredRecords)

        for (code in TranslationQualityChecker.TARGET_LANGUAGE_CODES) {
            assertTrue(File(exportDir, "translations/$code/thirukkural_1330.json").isFile)
            assertTrue(File(exportDir, "translations/$code/original_kaadhal_1330.json").isFile)
        }

        val enFile = File(exportDir, "translations/en/thirukkural_1330.json")
        val json = JSONObject(enFile.readText(Charsets.UTF_8))
        assertEquals("en", json.getString("languageCode"))
        assertEquals(1330, json.getInt("expectedCount"))
        assertEquals(251, json.getInt("recordCount"))
        assertTrue(json.getBoolean("needsReview"))
        val item = json.getJSONArray("translations").getJSONObject(0)
        assertEquals("Praise of God", item.getString("chapterName"))
        assertEquals(AI_TRANSLATION_PROVENANCE, item.getString("provenance"))
        assertTrue(item.getBoolean("needsReview"))
    }

    @Test
    fun adminTranslationManagerScreen_requiresExplicitConfirmationBeforeStart() {
        var confirmedPair: Pair<AppLanguage, KuralCollection>? = null
        val uiState = TranslationManagerUiState(
            selectedLanguage = AppLanguage.ENGLISH,
            selectedCollection = KuralCollection.THIRUVALLUVAR,
            budgetConfig = TranslationBudgetConfig(maxVersesPerRun = 5, dailyLimit = 50),
            versesGeneratedToday = 0,
            targets = listOf(
                TargetProgressUi(
                    language = AppLanguage.ENGLISH,
                    collection = KuralCollection.THIRUVALLUVAR,
                    completedCount = 0,
                    pendingCount = 1330,
                    failedCount = 0,
                    reviewRequiredCount = 0,
                    nextCursorId = 1,
                    status = TranslationJobStatus.IDLE
                )
            )
        )

        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.ENGLISH) {
                KaadhalOlaichuvadiTheme {
                    AdminTranslationManagerScreen(
                        uiState = uiState,
                        onBack = {},
                        onSelectCollection = {},
                        onSync = {},
                        onUpdateBudget = { _, _ -> },
                        onConfirmStart = { lang, col -> confirmedPair = lang to col },
                        onPause = {},
                        onResume = {},
                        onCancel = {},
                        onClearFailures = { _, _ -> },
                        onExportZip = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("translation_manager_list")
            .performScrollToNode(hasTestTag("translation_card_en_thiruvalluvar"))
        composeRule.onNodeWithTag("translation_start_en_thiruvalluvar").performClick()
        composeRule.onNodeWithTag("translation_confirm_dialog").assertIsDisplayed()
        assertEquals(null, confirmedPair)

        composeRule.onNodeWithTag("translation_confirm_start_button").performClick()
        assertEquals(AppLanguage.ENGLISH to KuralCollection.THIRUVALLUVAR, confirmedPair)
    }
}
