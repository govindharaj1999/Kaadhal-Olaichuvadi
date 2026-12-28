package com.example

import android.content.Context
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.analytics.AdminAccessState
import com.example.data.AppFontScale
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.KuralTranslationRepository
import com.example.data.PreferencesRepository
import com.example.data.TranslationSource
import com.example.data.TranslationStatus
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.ProvideAppLanguage
import com.example.ui.i18n.uiStringsFor
import com.example.ui.screens.KuralReaderScreen
import com.example.ui.screens.OFFICIAL_WEBSITE_URL
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsFullFeatureRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleKural() = KuralEntity(
        uid = KuralEntity.makeUid(KuralCollection.ORIGINAL_KAADHAL.id, 1),
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        kuralNumber = 1,
        sectionId = KuralSection.ORIG_KAADHAL.id,
        chapterName = "முதல் பார்வை",
        line1 = "கண்களில் மலர்ந்த கனிவான பார்வை",
        line2 = "உள்ளத்தில் விதைத்தது உயிரான காதல்.",
        meaning = "ஒரு கனிவான பார்வை அன்பைத் தோற்றுவிக்கும்.",
        explanation = "உள்ளத்தில் எழும் தூய காதல் உணர்வு.",
        isFavourite = false
    )

    @Test
    fun appLanguage_containsEnglishAndExact22EighthScheduleLanguages() {
        val expectedEnglishNames = listOf(
            "Assamese", "Bengali", "Bodo", "Dogri", "English", "Gujarati",
            "Hindi", "Kannada", "Kashmiri", "Konkani", "Maithili",
            "Malayalam", "Manipuri", "Marathi", "Nepali", "Odia",
            "Punjabi", "Sanskrit", "Santali", "Sindhi", "Tamil", "Tanglish",
            "Telugu", "Urdu"
        )
        val actualNames = AppLanguage.entries.map { it.englishName }
        assertEquals(24, AppLanguage.entries.size)
        assertEquals(expectedEnglishNames, actualNames)
        assertEquals(24, AppLanguage.entries.map { it.code }.toSet().size)
        assertTrue(AppLanguage.URDU.isRtl)
        assertTrue(AppLanguage.KASHMIRI.isRtl)
        assertEquals(AppLanguage.TAMIL, AppLanguage.default)
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromCode("unknown"))
    }

    @Test
    fun uiStrings_applyReactivelyForAll23LanguagesAndRtlForUrduAndKashmiri() {
        AppLanguage.entries.forEach { lang ->
            val strings = uiStringsFor(lang)
            assertTrue("Missing settingsTitle for ${lang.englishName}", strings.settingsTitle.isNotBlank())
            assertTrue("Missing translationUnavailableShort for ${lang.englishName}", strings.translationUnavailableShort.isNotBlank())
            assertEquals("சு. கோவிந்தராஜன் (Govindharaj)", strings.creatorName)
            assertEquals("தர்மபுரி, தமிழ்நாடு, இந்தியா", strings.creatorLocation)
            assertEquals(OFFICIAL_WEBSITE_URL, strings.officialWebsiteSubtitle)
        }

        var capturedTitle = ""
        var capturedDir: LayoutDirection? = null
        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.URDU) {
                capturedTitle = LocalAppUiStrings.current.settingsTitle
                capturedDir = LocalLayoutDirection.current
            }
        }
        composeRule.waitForIdle()
        assertEquals("ترتیبات", capturedTitle)
        assertEquals(LayoutDirection.Rtl, capturedDir)
    }

    @Test
    fun preferencesRepository_persistsLanguageFontScaleAndThemeMode() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        repo.setAppLanguage(AppLanguage.HINDI.code)
        repo.setFontScale(AppFontScale.LARGE.id)
        repo.setThemeMode(AppThemeMode.DARK.id)

        val saved = repo.appSettings.first()
        assertEquals(AppLanguage.HINDI, saved.language)
        assertEquals(AppFontScale.LARGE, saved.fontScale)
        assertEquals(AppThemeMode.DARK, saved.themeMode)
    }

    @Test
    fun translationRepository_reportsOriginalForTamilAndNotAvailableWithoutFabrication() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = KuralTranslationRepository(context)

        assertEquals(
            TranslationStatus.OriginalTamil,
            repo.getTranslationStatus(AppLanguage.TAMIL, KuralCollection.ORIGINAL_KAADHAL.id, 1)
        )
        assertEquals(
            1330,
            repo.getAvailableTranslationCount(AppLanguage.TAMIL, KuralCollection.ORIGINAL_KAADHAL.id)
        )

        AppLanguage.entries.filter { it != AppLanguage.TAMIL }.forEach { lang ->
            if (lang == AppLanguage.ENGLISH) {
                val status1 = repo.getTranslationStatus(lang, KuralCollection.ORIGINAL_KAADHAL.id, 1)
                assertTrue("Expected Available for bundled English Original Kaadhal Kural 1", status1 is TranslationStatus.Available)
                assertEquals(TranslationSource.BUNDLED, (status1 as TranslationStatus.Available).entry.sourceType)
                val status2 = repo.getTranslationStatus(lang, KuralCollection.ORIGINAL_KAADHAL.id, 2)
                assertTrue("Expected NotAvailable for English Original Kaadhal Kural 2", status2 is TranslationStatus.NotAvailable)
                assertEquals(1, repo.getAvailableTranslationCount(lang, KuralCollection.ORIGINAL_KAADHAL.id))
            } else {
                val status = repo.getTranslationStatus(lang, KuralCollection.ORIGINAL_KAADHAL.id, 1)
                assertTrue("Expected NotAvailable for ${lang.englishName}", status is TranslationStatus.NotAvailable)
                assertEquals(0, repo.getAvailableTranslationCount(lang, KuralCollection.ORIGINAL_KAADHAL.id))
            }
        }

        val parsed = KuralTranslationRepository.parseTranslationJson(
            """[{"kuralNumber":1,"line1":"Sample L1","line2":"Sample L2","meaning":"Sample Meaning"}]""",
            languageCode = "hi"
        )
        assertEquals(1, parsed.size)
        assertEquals("Sample L1", parsed[1]?.line1)

        // Bundled flat Kamathuppal datasets (1081..1330) load for THIRUVALLUVAR only;
        // Original Kaadhal English Kural 1 loads from translations/en/original_kaadhal_1330.json
        assertEquals(250, repo.getAvailableTranslationCount(AppLanguage.ENGLISH, KuralCollection.THIRUVALLUVAR.id))
        assertEquals(250, repo.getAvailableTranslationCount(AppLanguage.TANGLISH, KuralCollection.THIRUVALLUVAR.id))
        assertEquals(1, repo.getAvailableTranslationCount(AppLanguage.ENGLISH, KuralCollection.ORIGINAL_KAADHAL.id))
        assertEquals(0, repo.getAvailableTranslationCount(AppLanguage.TANGLISH, KuralCollection.ORIGINAL_KAADHAL.id))

        val en1081 = repo.getTranslationStatus(AppLanguage.ENGLISH, KuralCollection.THIRUVALLUVAR.id, 1081)
        assertTrue(en1081 is TranslationStatus.Available)
        val enEntry = (en1081 as TranslationStatus.Available).entry
        assertEquals("Anangu kol aai mayil kolo kanam kulai", enEntry.line1)
        assertEquals("Madhar kol maalum en nenju.", enEntry.line2)
        assertEquals("Recognition of Beauty (Thagaiyanangurutthal)", enEntry.chapterName)
        assertEquals(TranslationSource.BUNDLED, enEntry.sourceType)

        val tg1081 = repo.getTranslationStatus(AppLanguage.TANGLISH, KuralCollection.THIRUVALLUVAR.id, 1081)
        assertTrue(tg1081 is TranslationStatus.Available)
        val tgEntry = (tg1081 as TranslationStatus.Available).entry
        assertEquals("Thagaiyanangurutthal", tgEntry.chapterName)
        assertEquals(
            "Ival oru devathaiya, illa azhagiya mayila, illa kanamaana kammal potta sadhaarana penna? En manasu romba kuzhambi pogudhu.",
            tgEntry.meaning
        )

        val tg1330 = repo.getTranslationStatus(AppLanguage.TANGLISH, KuralCollection.THIRUVALLUVAR.id, 1330)
        assertTrue(tg1330 is TranslationStatus.Available)
        assertTrue(repo.getTranslationStatus(AppLanguage.ENGLISH, KuralCollection.THIRUVALLUVAR.id, 1) is TranslationStatus.NotAvailable)

        // All 24 AppLanguage entries have a schema-compliant flat JSON file in assets/translations/
        AppLanguage.entries.forEach { lang ->
            val raw = context.assets.open("translations/${lang.code}.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(raw)
            assertEquals("language_code mismatch for ${lang.code}", lang.code, json.getString("language_code"))
            val declaredName = json.getString("language_name")
            assertTrue(
                "language_name mismatch for ${lang.code}: $declaredName",
                declaredName == lang.englishName || declaredName == lang.nativeName
            )
            assertTrue("Missing kurals array for ${lang.code}", json.has("kurals"))
        }
        assertEquals(250, repo.getAvailableTranslationCount(AppLanguage.HINDI, KuralCollection.THIRUVALLUVAR.id))
        assertEquals(250, repo.getAvailableTranslationCount(AppLanguage.TELUGU, KuralCollection.THIRUVALLUVAR.id))
        assertEquals(250, repo.getAvailableTranslationCount(AppLanguage.MALAYALAM, KuralCollection.THIRUVALLUVAR.id))
        assertEquals(250, repo.getAvailableTranslationCount(AppLanguage.KANNADA, KuralCollection.THIRUVALLUVAR.id))
        assertEquals(0, repo.getAvailableTranslationCount(AppLanguage.HINDI, KuralCollection.ORIGINAL_KAADHAL.id))
        assertEquals(0, repo.getAvailableTranslationCount(AppLanguage.TELUGU, KuralCollection.ORIGINAL_KAADHAL.id))
        assertEquals(0, repo.getAvailableTranslationCount(AppLanguage.MALAYALAM, KuralCollection.ORIGINAL_KAADHAL.id))
        assertEquals(0, repo.getAvailableTranslationCount(AppLanguage.KANNADA, KuralCollection.ORIGINAL_KAADHAL.id))
        assertTrue(repo.getTranslationStatus(AppLanguage.HINDI, KuralCollection.THIRUVALLUVAR.id, 1) is TranslationStatus.NotAvailable)
        assertTrue(repo.getTranslationStatus(AppLanguage.TELUGU, KuralCollection.THIRUVALLUVAR.id, 1) is TranslationStatus.NotAvailable)
        assertTrue(repo.getTranslationStatus(AppLanguage.MALAYALAM, KuralCollection.THIRUVALLUVAR.id, 1) is TranslationStatus.NotAvailable)
        assertTrue(repo.getTranslationStatus(AppLanguage.KANNADA, KuralCollection.THIRUVALLUVAR.id, 1) is TranslationStatus.NotAvailable)
    }

    @Test
    fun settingsScreen_languagePickerFiltersAndSelectsFrom22Languages() {
        var chosenLanguage: AppLanguage? = null
        var chosenFontScale: AppFontScale? = null
        var chosenThemeMode: AppThemeMode? = null
        var openedPrivacy = false
        var openedWebsite = false
        var openedAbout = false

        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.TAMIL) {
                KaadhalOlaichuvadiTheme {
                    SettingsScreen(
                        adminAccessState = AdminAccessState.SignedOut,
                        onBack = {},
                        onOpenAbout = { openedAbout = true },
                        onOpenAdminDashboard = {},
                        onOpenPrivacyPolicy = { openedPrivacy = true },
                        onOpenWebsite = { openedWebsite = true },
                        selectedLanguage = AppLanguage.TAMIL,
                        kaadhalTranslationAvailableCount = 1330,
                        onSelectLanguage = { chosenLanguage = it },
                        selectedFontScale = AppFontScale.NORMAL,
                        onSelectFontScale = { chosenFontScale = it },
                        selectedThemeMode = AppThemeMode.SYSTEM,
                        onSelectThemeMode = { chosenThemeMode = it }
                    )
                }
            }
        }

        // Open language picker and select Malayalam
        composeRule.onNodeWithTag("settings_language_item").performClick()
        composeRule.onNodeWithTag("language_search_input").performTextInput("Malayalam")
        composeRule.onNodeWithTag("language_option_ml").assertIsDisplayed().performClick()
        assertEquals(AppLanguage.MALAYALAM, chosenLanguage)

        // Select Font Scale Large
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_font_scale_large"))
        composeRule.onNodeWithTag("settings_font_scale_large").performClick()
        assertEquals(AppFontScale.LARGE, chosenFontScale)

        // Select Theme Dark
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_theme_dark"))
        composeRule.onNodeWithTag("settings_theme_dark").performClick()
        assertEquals(AppThemeMode.DARK, chosenThemeMode)

        // Verify Creator card
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_creator_card"))
        composeRule.onNodeWithText("சு. கோவிந்தராஜன் (Govindharaj)").assertIsDisplayed()
        composeRule.onNodeWithText("தர்மபுரி, தமிழ்நாடு, இந்தியா").assertIsDisplayed()

        // Navigate About, Privacy Policy, Official Website
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_about_item"))
        composeRule.onNodeWithTag("settings_about_item").performClick()
        assertTrue(openedAbout)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_privacy_policy_item"))
        composeRule.onNodeWithTag("settings_privacy_policy_item").performClick()
        assertTrue(openedPrivacy)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_official_website_item"))
        composeRule.onNodeWithTag("settings_official_website_item").performClick()
        assertTrue(openedWebsite)
    }

    @Test
    fun kuralReaderScreen_showsHonestUnavailableBannerForMissingTranslationAndPreservesTamil() {
        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.HINDI) {
                KaadhalOlaichuvadiTheme {
                    KuralReaderScreen(
                        collection = KuralCollection.ORIGINAL_KAADHAL,
                        kural = sampleKural(),
                        previousKuralNumber = null,
                        nextKuralNumber = 2,
                        onBack = {},
                        onNavigateToKural = {},
                        onToggleFavourite = {},
                        onShareImage = {},
                        onCopyKural = {},
                        onDeepReflection = {},
                        selectedLanguage = AppLanguage.HINDI,
                        translationStatus = TranslationStatus.NotAvailable(AppLanguage.HINDI)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("kural_translation_unavailable_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("kural_line_1").assertIsDisplayed()
        composeRule.onNodeWithTag("kural_line_2").assertIsDisplayed()
    }

    @Test
    fun privacyPolicyScreen_displaysCreatorAndOfficialWebsiteLink() {
        var openedWebsite = false
        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.TAMIL) {
                KaadhalOlaichuvadiTheme {
                    PrivacyPolicyScreen(
                        onBack = {},
                        onOpenWebsite = { openedWebsite = true }
                    )
                }
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("privacy_website_link"))
        composeRule.onNodeWithText(OFFICIAL_WEBSITE_URL).assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_website_link").performClick()
        assertTrue(openedWebsite)
    }
}
