package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.KuralTranslationEntry
import com.example.data.KuralTranslationRepository
import com.example.data.PreferencesRepository
import com.example.data.TranslationFailureReason
import com.example.data.TranslationSource
import com.example.data.TranslationStatus
import com.example.share.KuralImageSharer
import com.example.share.KuralShareTemplate
import com.example.ui.KuralTranslationActionState
import com.example.ui.components.OpenKuralListItem
import com.example.ui.i18n.ProvideAppLanguage
import com.example.ui.screens.KuralReaderScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranslationSystemRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun kaadhalSample(number: Int = 1) = KuralEntity(
        uid = KuralEntity.makeUid(KuralCollection.ORIGINAL_KAADHAL.id, number),
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        kuralNumber = number,
        sectionId = KuralSection.ORIG_KAADHAL.id,
        chapterName = "முதல் பார்வை",
        line1 = "கண்களில் மலர்ந்த கனிவான பார்வை",
        line2 = "உள்ளத்தில் விதைத்தது உயிரான காதல்.",
        meaning = "ஒரு கனிவான பார்வை அன்பைத் தோற்றுவிக்கும்.",
        explanation = "உள்ளத்தில் எழும் தூய காதல் உணர்வு.",
        isFavourite = false
    )

    private fun thiruvalluvarSample(number: Int = 1) = KuralEntity(
        uid = KuralEntity.makeUid(KuralCollection.THIRUVALLUVAR.id, number),
        collectionId = KuralCollection.THIRUVALLUVAR.id,
        kuralNumber = number,
        sectionId = KuralSection.TV_ARATHUPPAL.id,
        paalName = "அறத்துப்பால்",
        chapterNumber = 1,
        chapterName = "கடவுள் வாழ்த்து",
        line1 = "அகர முதல எழுத்தெல்லாம் ஆதி",
        line2 = "பகவன் முதற்றே உலகு.",
        meaning = "எழுத்துகள் எல்லாம் அகரத்தை அடிப்படையாகக் கொண்டிருக்கின்றன.",
        explanation = "உலகம் இறைவனை அடிப்படையாகக் கொண்டிருக்கிறது.",
        isFavourite = false
    )

    private fun hindiKaadhalEntry(number: Int = 1) = KuralTranslationEntry(
        kuralNumber = number,
        languageCode = AppLanguage.HINDI.code,
        line1 = "नयनों में खिली कोमल सी दृष्टि",
        line2 = "हृदय में बो गई प्राणों सा प्रेम।",
        meaning = "एक कोमल दृष्टि मन में सच्चे प्रेम को जन्म देती है।",
        explanation = "हृदय में उत्पन्न होने वाली शुद्ध प्रेम की अनुभूति।",
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        provenance = "firebase_ai_gemini",
        needsReview = true,
        sourceType = TranslationSource.ON_DEVICE_CACHE
    )

    private fun urduKaadhalEntry(number: Int = 1) = KuralTranslationEntry(
        kuralNumber = number,
        languageCode = AppLanguage.URDU.code,
        line1 = "آنکھوں میں کھلنے والی نرم سی نگاہ",
        line2 = "دل میں بو گئی زندگی جیسی محبت۔",
        meaning = "ایک نرم نگاہ دل میں سچی محبت کو جنم دیتی ہے۔",
        explanation = "دل میں ابھرنے والا پاکیزہ محبت کا احساس۔",
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        provenance = "firebase_ai_gemini",
        needsReview = true,
        sourceType = TranslationSource.ON_DEVICE_CACHE
    )

    @Test
    fun repository_persistsTranslationsAcrossRestartAndSeparatesCollections() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = KuralTranslationRepository(context)
        repo1.clearLocalCache()

        val initialVersion = repo1.cacheVersion.value
        val source = kaadhalSample(1)
        val saved = repo1.saveTranslation(hindiKaadhalEntry(1), sourceKural = source)
        assertTrue(saved)
        assertTrue(repo1.cacheVersion.value > initialVersion)

        // Simulate process restart with a brand new repository instance
        val repo2 = KuralTranslationRepository(context)
        val kaadhalStatus = repo2.getTranslationStatus(
            AppLanguage.HINDI,
            KuralCollection.ORIGINAL_KAADHAL.id,
            1
        )
        assertTrue(kaadhalStatus is TranslationStatus.Available)
        assertEquals(
            "नयनों में खिली कोमल सी दृष्टि",
            (kaadhalStatus as TranslationStatus.Available).entry.line1
        )

        // Must NOT leak into Thiruvalluvar collection
        val tvStatus = repo2.getTranslationStatus(
            AppLanguage.HINDI,
            KuralCollection.THIRUVALLUVAR.id,
            1
        )
        assertTrue(tvStatus is TranslationStatus.NotAvailable)
        assertEquals(1, repo2.getAvailableTranslationCount(AppLanguage.HINDI, KuralCollection.ORIGINAL_KAADHAL.id))
        assertEquals(250, repo2.getAvailableTranslationCount(AppLanguage.HINDI, KuralCollection.THIRUVALLUVAR.id))

        repo2.clearLocalCache()
    }

    @Test
    fun repository_rejectsCopiedTamilBlankAndInvalidEntries() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = KuralTranslationRepository(context)
        repo.clearLocalCache()
        val source = kaadhalSample(1)

        // Copied Tamil text MUST be rejected for non-Tamil language
        val copiedTamil = hindiKaadhalEntry(1).copy(line1 = source.line1)
        assertFalse(repo.saveTranslation(copiedTamil, sourceKural = source))

        // Blank text MUST be rejected
        val blankEntry = hindiKaadhalEntry(1).copy(line1 = "", line2 = "", meaning = "")
        assertFalse(repo.saveTranslation(blankEntry, sourceKural = source))

        // Out-of-range ID MUST be rejected
        val badIdEntry = hindiKaadhalEntry(1331)
        assertFalse(repo.saveTranslation(badIdEntry, sourceKural = null))

        // Collection mismatch MUST be rejected
        val wrongCollection = hindiKaadhalEntry(1).copy(collectionId = KuralCollection.THIRUVALLUVAR.id)
        assertFalse(repo.saveTranslation(wrongCollection, sourceKural = source))

        assertEquals(0, repo.getAvailableTranslationCount(AppLanguage.HINDI, KuralCollection.ORIGINAL_KAADHAL.id))
    }

    @Test
    fun repository_searchFindsMatchesInsideTranslatedContent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = KuralTranslationRepository(context)
        repo.clearLocalCache()

        repo.saveTranslation(hindiKaadhalEntry(7), sourceKural = kaadhalSample(7))
        val matches = repo.searchMatchingKuralNumbers(
            language = AppLanguage.HINDI,
            collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
            query = "कोमल"
        )
        assertEquals(setOf(7), matches)

        val noMatches = repo.searchMatchingKuralNumbers(
            language = AppLanguage.HINDI,
            collectionId = KuralCollection.THIRUVALLUVAR.id,
            query = "कोमल"
        )
        assertTrue(7 !in noMatches)
        assertTrue(noMatches.all { it in 1081..1330 })

        repo.clearLocalCache()
    }

    @Test
    fun validator_detectsMissingDuplicatesEmptyAndCopiedTamil() {
        val source = listOf(kaadhalSample(1), kaadhalSample(2))
        val rawJson = """
            [
              {"kuralNumber":1,"languageCode":"hi","collectionId":"original_kaadhal","line1":"हिंदी पंक्ति १","meaning":"हिंदी अर्थ"},
              {"kuralNumber":1,"languageCode":"hi","collectionId":"original_kaadhal","line1":"दोहराया","meaning":"दोहराया अर्थ"},
              {"kuralNumber":2,"languageCode":"hi","collectionId":"original_kaadhal","line1":"${source[1].line1}","meaning":"copied"}
            ]
        """.trimIndent()
        val report = KuralTranslationRepository.validateRawJson(
            rawJson = rawJson,
            languageCode = "hi",
            collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
            sourceKurals = source
        )
        assertFalse(report.isCompleteAndValid)
        assertEquals(2, report.recordCount)
        assertEquals(1328, report.missingIds.size)
        assertEquals(listOf(1), report.duplicateIds)
        assertEquals(listOf(2), report.copiedTamilEntries)
    }

    @Test
    fun preferencesRepository_persistsLanguageAcrossNewInstance() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = PreferencesRepository(context)
        repo1.setAppLanguage(AppLanguage.URDU.code)

        val repo2 = PreferencesRepository(context)
        assertEquals(AppLanguage.URDU, repo2.appSettings.first().language)
        assertTrue(repo2.appSettings.first().language.isRtl)
    }

    @Test
    fun readerScreen_displaysTranslatedVerseAsPrimaryAndPreservesTamilOriginal() {
        val source = kaadhalSample(1)
        val entry = hindiKaadhalEntry(1)

        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.HINDI) {
                KaadhalOlaichuvadiTheme {
                    KuralReaderScreen(
                        collection = KuralCollection.ORIGINAL_KAADHAL,
                        kural = source,
                        previousKuralNumber = null,
                        nextKuralNumber = 2,
                        onBack = {},
                        onNavigateToKural = {},
                        onToggleFavourite = {},
                        onShareImage = {},
                        onCopyKural = {},
                        onDeepReflection = {},
                        selectedLanguage = AppLanguage.HINDI,
                        translationStatus = TranslationStatus.Available(entry)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("translated_kural_line_1")
            .assertIsDisplayed()
            .assertTextContains(entry.line1)
        composeRule.onNodeWithTag("translated_kural_line_2")
            .assertIsDisplayed()
            .assertTextContains(entry.line2)
        composeRule.onNodeWithTag("translated_kural_meaning_section")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("kural_translation_provenance_badge")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("original_tamil_reference_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("kural_line_1")
            .assertTextContains(source.line1)
    }

    @Test
    fun readerScreen_showsTranslateActionAndErrorRetryWhenUnavailable() {
        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.HINDI) {
                KaadhalOlaichuvadiTheme {
                    KuralReaderScreen(
                        collection = KuralCollection.ORIGINAL_KAADHAL,
                        kural = kaadhalSample(1),
                        previousKuralNumber = null,
                        nextKuralNumber = 2,
                        onBack = {},
                        onNavigateToKural = {},
                        onToggleFavourite = {},
                        onShareImage = {},
                        onCopyKural = {},
                        onDeepReflection = {},
                        selectedLanguage = AppLanguage.HINDI,
                        translationStatus = TranslationStatus.NotAvailable(AppLanguage.HINDI),
                        translationActionState = KuralTranslationActionState.Error(TranslationFailureReason.OFFLINE),
                        onTranslateKural = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("kural_translation_unavailable_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("translate_kural_error").assertIsDisplayed()
        composeRule.onNodeWithTag("translate_kural_button").assertIsDisplayed()
    }

    @Test
    fun listItem_showsTranslatedTextWhenAvailableAndHonestChipWhenMissing() {
        val source = kaadhalSample(5)
        val entry = urduKaadhalEntry(5)

        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.URDU) {
                KaadhalOlaichuvadiTheme {
                    OpenKuralListItem(
                        kural = source,
                        onReadClick = {},
                        onToggleFavourite = {},
                        onShareImage = {},
                        selectedLanguage = AppLanguage.URDU,
                        translationStatus = TranslationStatus.Available(entry)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("card_verse_original_kaadhal_5", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextContains(entry.line1, substring = true)
        composeRule.onNodeWithTag("card_meaning_original_kaadhal_5", useUnmergedTree = true)
            .assertTextContains(entry.meaning, substring = true)
    }

    @Test
    fun listItem_showsHonestUnavailableChipWhenTranslationMissing() {
        val source = kaadhalSample(6)

        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.URDU) {
                KaadhalOlaichuvadiTheme {
                    OpenKuralListItem(
                        kural = source,
                        onReadClick = {},
                        onToggleFavourite = {},
                        onShareImage = {},
                        selectedLanguage = AppLanguage.URDU,
                        translationStatus = TranslationStatus.NotAvailable(AppLanguage.URDU)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("card_translation_unavailable_original_kaadhal_6", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("card_verse_original_kaadhal_6", useUnmergedTree = true)
            .assertTextContains(source.line1, substring = true)
    }

    @Test
    fun shareTemplateAndImageSharer_useTranslatedTextAndHonestFallback() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val kural = thiruvalluvarSample(1)
        val hindiEntry = hindiKaadhalEntry(1).copy(collectionId = KuralCollection.THIRUVALLUVAR.id)

        val translatedShare = KuralShareTemplate.buildShareText(
            context = context,
            kural = kural,
            language = AppLanguage.HINDI,
            translation = hindiEntry
        )
        assertTrue(translatedShare.contains(hindiEntry.line1))
        assertTrue(translatedShare.contains(hindiEntry.meaning))
        assertTrue(translatedShare.contains(kural.line1))
        assertTrue(translatedShare.contains(KuralShareTemplate.OFFICIAL_WEBSITE_URL))
        assertTrue(translatedShare.contains(KuralShareTemplate.CREATOR_EN))

        val missingShare = KuralShareTemplate.buildShareText(
            context = context,
            kural = kural,
            language = AppLanguage.HINDI,
            translation = null
        )
        assertTrue(missingShare.contains("अनुवाद उपलब्ध नहीं है"))
        assertTrue(missingShare.contains(kural.line1))

        val hindiBitmap = KuralImageSharer.renderKuralScrollBitmap(
            context = context,
            kural = kural,
            language = AppLanguage.HINDI,
            translation = hindiEntry
        )
        assertNotNull(hindiBitmap)
        assertEquals(1080, hindiBitmap.width)
        assertEquals(1350, hindiBitmap.height)
        hindiBitmap.recycle()

        val urduBitmap = KuralImageSharer.renderKuralScrollBitmap(
            context = context,
            kural = kaadhalSample(1),
            language = AppLanguage.URDU,
            translation = urduKaadhalEntry(1)
        )
        assertNotNull(urduBitmap)
        assertEquals(1080, urduBitmap.width)
        urduBitmap.recycle()
    }
}
