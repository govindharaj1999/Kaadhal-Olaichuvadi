package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.analytics.AdminAccessState
import com.example.data.AppFontScale
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.KuralTranslationRepository
import com.example.data.TranslationStatus
import com.example.share.KuralImageSharer
import com.example.share.KuralShareTemplate
import com.example.ui.ReflectionViewModel
import com.example.ui.i18n.ProvideAppLanguage
import com.example.ui.i18n.sectionLocalizedChapterSummary
import com.example.ui.i18n.sectionLocalizedSubtitle
import com.example.ui.i18n.sectionLocalizedTitle
import com.example.ui.i18n.uiStringsFor
import com.example.ui.screens.OFFICIAL_WEBSITE_URL
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NineLanguageAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val nineLanguages = listOf(
        AppLanguage.TAMIL,
        AppLanguage.ENGLISH,
        AppLanguage.HINDI,
        AppLanguage.TELUGU,
        AppLanguage.KANNADA,
        AppLanguage.MALAYALAM,
        AppLanguage.MARATHI,
        AppLanguage.GUJARATI,
        AppLanguage.BENGALI
    )

    private fun sampleKaadhal(number: Int = 1) = KuralEntity(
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

    @Test
    fun bothOriginalDatasets_haveExact1330UniqueVersesAndCompleteFields() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        listOf(
            "thirukkural_1330.json" to true,
            "original_kaadhal_1330.json" to false
        ).forEach { (assetName, isClassical) ->
            val raw = context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONArray(raw)
            assertEquals("$assetName must have 1330 records", 1330, arr.length())

            val seenIds = mutableSetOf<Int>()
            val chapters = mutableSetOf<Int>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val num = obj.getInt("kuralNumber")
                assertTrue("$assetName duplicate id $num", seenIds.add(num))
                assertTrue("$assetName empty line1 at $num", obj.optString("line1").isNotBlank())
                assertTrue("$assetName empty line2 at $num", obj.optString("line2").isNotBlank())
                assertTrue("$assetName empty meaning at $num", obj.optString("meaning").isNotBlank())
                assertTrue("$assetName empty explanation at $num", obj.optString("explanation").isNotBlank())
                assertTrue("$assetName empty chapterName at $num", obj.optString("chapterName").isNotBlank())
                chapters.add(obj.optInt("chapterNumber", -1))
            }
            assertEquals((1..1330).toSet(), seenIds)
            if (isClassical) {
                assertEquals((1..133).toSet(), chapters)
            }
        }
    }

    @Test
    fun allNineLanguages_haveNativeUiStringsWithoutEnglishOrCrossLanguageLeakage() {
        val enStrings = uiStringsFor(AppLanguage.ENGLISH)
        val hiStrings = uiStringsFor(AppLanguage.HINDI)

        nineLanguages.forEach { lang ->
            val s = uiStringsFor(lang)
            assertTrue("${lang.code} picker must show (23)", s.languagePickerTitle.contains("(23)"))
            assertEquals("சு. கோவிந்தராஜன் (Govindharaj)", s.creatorName)
            assertEquals("தர்மபுரி, தமிழ்நாடு, இந்தியா", s.creatorLocation)
            assertEquals(OFFICIAL_WEBSITE_URL, s.officialWebsiteSubtitle)
            assertTrue(s.dailyKuralLabel.isNotBlank())
            assertTrue(s.searchPlaceholder.isNotBlank())
            assertTrue(s.favouritesEmptyTitle.isNotBlank())
            assertTrue(s.actionPreviousKural.isNotBlank())
            assertTrue(s.actionNextKural.isNotBlank())
            assertTrue(s.reflectionTitle.isNotBlank())
            assertTrue(s.shareProjectTitle.isNotBlank())
            assertTrue(s.translationUnavailableShort.isNotBlank())

            if (lang != AppLanguage.ENGLISH) {
                assertNotEquals("${lang.code} leaked English dailyKuralLabel", enStrings.dailyKuralLabel, s.dailyKuralLabel)
                assertNotEquals("${lang.code} leaked English searchPlaceholder", enStrings.searchPlaceholder, s.searchPlaceholder)
                assertNotEquals("${lang.code} leaked English actionPreviousKural", enStrings.actionPreviousKural, s.actionPreviousKural)
                assertNotEquals("${lang.code} leaked English actionNextKural", enStrings.actionNextKural, s.actionNextKural)
                assertNotEquals("${lang.code} leaked English shareProjectTitle", enStrings.shareProjectTitle, s.shareProjectTitle)
                assertNotEquals("${lang.code} leaked English reflectionTitle", enStrings.reflectionTitle, s.reflectionTitle)
            }
            if (lang != AppLanguage.HINDI && lang != AppLanguage.ENGLISH) {
                assertNotEquals("${lang.code} leaked Hindi dailyKuralLabel", hiStrings.dailyKuralLabel, s.dailyKuralLabel)
                assertNotEquals("${lang.code} leaked Hindi searchPlaceholder", hiStrings.searchPlaceholder, s.searchPlaceholder)
                assertNotEquals("${lang.code} leaked Hindi favouritesEmptyTitle", hiStrings.favouritesEmptyTitle, s.favouritesEmptyTitle)
                assertNotEquals("${lang.code} leaked Hindi reflectionTitle", hiStrings.reflectionTitle, s.reflectionTitle)
            }
        }
    }

    @Test
    fun allNineLanguages_haveNativeSectionTitlesSubtitlesAndSummariesForAll13Sections() {
        val enTitles = KuralSection.entries.associateWith { sectionLocalizedTitle(it, AppLanguage.ENGLISH) }
        val hiTitles = KuralSection.entries.associateWith { sectionLocalizedTitle(it, AppLanguage.HINDI) }

        nineLanguages.forEach { lang ->
            KuralSection.entries.forEach { section ->
                val title = sectionLocalizedTitle(section, lang)
                val subtitle = sectionLocalizedSubtitle(section, lang)
                val summary = sectionLocalizedChapterSummary(section, lang)

                assertTrue("${lang.code}/${section.id} blank title", title.isNotBlank())
                assertTrue("${lang.code}/${section.id} blank subtitle", subtitle.isNotBlank())
                assertTrue("${lang.code}/${section.id} blank summary", summary.isNotBlank())

                if (lang != AppLanguage.ENGLISH) {
                    assertNotEquals(
                        "${lang.code}/${section.id} leaked English title",
                        enTitles[section],
                        title
                    )
                }
                if (lang != AppLanguage.HINDI && lang != AppLanguage.ENGLISH && lang != AppLanguage.MARATHI) {
                    assertNotEquals(
                        "${lang.code}/${section.id} leaked Hindi title",
                        hiTitles[section],
                        title
                    )
                }
            }
        }
    }

    @Test
    fun translationCoverage_isHonestForAllNineLanguages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = KuralTranslationRepository(context)
        repo.clearLocalCache()

        val taCoverage = repo.getTranslationCoverage(AppLanguage.TAMIL)
        assertEquals(1330, taCoverage.originalKaadhalTotal)
        assertEquals(1330, taCoverage.thiruvalluvarTotal)
        assertEquals(
            TranslationStatus.OriginalTamil,
            repo.getTranslationStatus(AppLanguage.TAMIL, KuralCollection.ORIGINAL_KAADHAL.id, 1)
        )

        nineLanguages.filter { it != AppLanguage.TAMIL }.forEach { lang ->
            val cov = repo.getTranslationCoverage(lang)
            val expectedBundledTv = when (lang) {
                AppLanguage.ENGLISH,
                AppLanguage.HINDI,
                AppLanguage.TELUGU,
                AppLanguage.MALAYALAM,
                AppLanguage.KANNADA -> 250
                else -> 0
            }
            val expectedBundledKaadhal = if (lang == AppLanguage.ENGLISH) 1 else 0
            assertEquals("${lang.code} unexpected bundled Kaadhal count", expectedBundledKaadhal, cov.originalKaadhalBundled)
            assertEquals("${lang.code} unexpected bundled TV count", expectedBundledTv, cov.thiruvalluvarBundled)
            if (lang == AppLanguage.ENGLISH) {
                assertTrue(
                    "en Original Kaadhal Kural 1 should be Available from bundled asset",
                    repo.getTranslationStatus(lang, KuralCollection.ORIGINAL_KAADHAL.id, 1) is TranslationStatus.Available
                )
                assertTrue(
                    "en Original Kaadhal Kural 2 must report NotAvailable without fabricated text",
                    repo.getTranslationStatus(lang, KuralCollection.ORIGINAL_KAADHAL.id, 2) is TranslationStatus.NotAvailable
                )
            } else {
                assertTrue(
                    "${lang.code} must report NotAvailable without fabricated text",
                    repo.getTranslationStatus(lang, KuralCollection.ORIGINAL_KAADHAL.id, 1) is TranslationStatus.NotAvailable
                )
            }
            assertTrue(
                "${lang.code} must report NotAvailable without fabricated text",
                repo.getTranslationStatus(lang, KuralCollection.THIRUVALLUVAR.id, 1) is TranslationStatus.NotAvailable
            )
        }
    }

    @Test
    fun reflectionPrompts_targetEachOfNineLanguagesWithoutEnglishFallback() {
        val kural = sampleKaadhal(1)

        val taPrompt = ReflectionViewModel.buildSystemPromptText(AppLanguage.TAMIL)
        assertTrue(taPrompt.contains("தூய நவீன தமிழில் மட்டும்"))
        val taQuestion = ReflectionViewModel.buildKuralReflectionQuestion(kural, AppLanguage.TAMIL)
        assertTrue(taQuestion.contains("எளிய தூய தமிழில்"))

        nineLanguages.filter { it != AppLanguage.TAMIL }.forEach { lang ->
            val sys = ReflectionViewModel.buildSystemPromptText(lang)
            assertTrue("${lang.code} sys missing language name", sys.contains(lang.englishName))
            assertTrue("${lang.code} sys missing native name", sys.contains(lang.nativeName))
            assertTrue("${lang.code} sys must forbid fallback", sys.contains("Never fall back to English"))

            val q = ReflectionViewModel.buildKuralReflectionQuestion(kural, lang)
            assertTrue("${lang.code} question missing language name", q.contains(lang.englishName))
            assertTrue("${lang.code} question missing original Tamil line", q.contains(kural.line1))
        }
    }

    @Test
    fun shareTemplateAndImageSharer_renderCleanlyForAllNineLanguages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val kural = sampleKaadhal(1)

        nineLanguages.forEach { lang ->
            val text = KuralShareTemplate.buildShareText(context, kural, lang, translation = null)
            assertTrue("${lang.code} share missing original Tamil line", text.contains(kural.line1))
            assertTrue("${lang.code} share missing website URL", text.contains(KuralShareTemplate.OFFICIAL_WEBSITE_URL))
            assertTrue("${lang.code} share missing creator attribution", text.contains(KuralShareTemplate.CREATOR_EN))
            if (lang != AppLanguage.TAMIL) {
                assertTrue(
                    "${lang.code} missing translation must show honest localized notice",
                    text.contains(uiStringsFor(lang).translationUnavailableShort)
                )
            }

            val bitmap = KuralImageSharer.renderKuralScrollBitmap(
                context = context,
                kural = kural,
                language = lang,
                translation = null
            )
            assertNotNull(bitmap)
            assertEquals(1080, bitmap.width)
            assertEquals(1350, bitmap.height)
            bitmap.recycle()
        }
    }

    @Test
    fun settingsPicker_displaysAndSelectsPrimaryNineLanguagesWithoutScrollSearch() {
        var selected: AppLanguage? = null
        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.TAMIL) {
                KaadhalOlaichuvadiTheme {
                    SettingsScreen(
                        adminAccessState = AdminAccessState.SignedOut,
                        onBack = {},
                        onOpenAbout = {},
                        onOpenAdminDashboard = {},
                        onOpenPrivacyPolicy = {},
                        onOpenWebsite = {},
                        selectedLanguage = AppLanguage.TAMIL,
                        kaadhalTranslationAvailableCount = 1330,
                        onSelectLanguage = { selected = it },
                        selectedFontScale = AppFontScale.NORMAL,
                        onSelectFontScale = {},
                        selectedThemeMode = AppThemeMode.SYSTEM,
                        onSelectThemeMode = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("settings_language_item").performClick()
        listOf("ta", "en", "hi", "te", "kn", "ml", "mr", "gu", "bn").forEach { code ->
            composeRule.onNodeWithTag("language_picker_list").performScrollToNode(hasTestTag("language_option_$code"))
            composeRule.onNodeWithTag("language_option_$code").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("language_picker_list").performScrollToNode(hasTestTag("language_option_te"))
        composeRule.onNodeWithTag("language_option_te").assertIsDisplayed().performClick()
        assertEquals(AppLanguage.TELUGU, selected)
        assertFalse(AppLanguage.TELUGU.isRtl)
    }
}
