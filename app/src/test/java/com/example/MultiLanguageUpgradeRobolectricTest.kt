package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
import com.example.data.KuralTranslationEntry
import com.example.data.KuralTranslationRepository
import com.example.data.PreferencesRepository
import com.example.data.TranslationSource
import com.example.data.TranslationStatus
import com.example.share.KuralImageSharer
import com.example.share.KuralShareTemplate
import com.example.ui.AdminDashboardUiState
import com.example.ui.SearchUiState
import com.example.ui.i18n.ProvideAppLanguage
import com.example.ui.i18n.collectionLocalizedBadge
import com.example.ui.i18n.collectionLocalizedTitle
import com.example.ui.i18n.sectionLocalizedChapterSummary
import com.example.ui.i18n.sectionLocalizedSubtitle
import com.example.ui.i18n.sectionLocalizedTitle
import com.example.ui.i18n.uiStringsFor
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KuralReaderScreen
import com.example.ui.screens.OFFICIAL_WEBSITE_URL
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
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
@Config(sdk = [36])
class MultiLanguageUpgradeRobolectricTest {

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

    private fun englishKaadhalEntry(number: Int = 1) = KuralTranslationEntry(
        kuralNumber = number,
        languageCode = AppLanguage.ENGLISH.code,
        line1 = "A gentle glance that bloomed within the eyes",
        line2 = "Sowed a living love deep inside the heart.",
        meaning = "A tender look awakens genuine affection.",
        explanation = "Pure love beginning silently in the heart.",
        sectionTitle = "Custom Love Section",
        sectionDescription = "Custom section description in English",
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        provenance = "verified_test",
        needsReview = false,
        sourceType = TranslationSource.ON_DEVICE_CACHE
    )

    private fun hindiKaadhalEntry(number: Int = 1) = KuralTranslationEntry(
        kuralNumber = number,
        languageCode = AppLanguage.HINDI.code,
        line1 = "नयनों में खिली कोमल सी दृष्टि",
        line2 = "हृदय में बो गई प्राणों सा प्रेम।",
        meaning = "एक कोमल दृष्टि मन में सच्चे प्रेम को जन्म देती है।",
        explanation = "हृदय में उत्पन्न होने वाली शुद्ध प्रेम की अनुभूति।",
        sectionTitle = "विशेष प्रेम विभाग",
        sectionDescription = "हिन्दी विभाग विवरण",
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        provenance = "verified_test",
        needsReview = false,
        sourceType = TranslationSource.ON_DEVICE_CACHE
    )

    @Test
    fun appLanguage_defaultsToTamilAndIncludesEnglishAndHindiWithUniqueCodes() {
        assertEquals(AppLanguage.TAMIL, AppLanguage.default)
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromCode("xx-unknown"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("EN"))
        assertEquals(AppLanguage.HINDI, AppLanguage.fromCode("hi"))
        assertEquals(AppLanguage.TANGLISH, AppLanguage.fromCode("tg"))
        assertEquals(24, AppLanguage.entries.size)
        assertEquals(24, AppLanguage.entries.map { it.code }.toSet().size)
        assertEquals("English", AppLanguage.ENGLISH.displayLabel)
        assertEquals("Tanglish", AppLanguage.TANGLISH.displayLabel)
        assertTrue(AppLanguage.URDU.isRtl)
        assertTrue(AppLanguage.KASHMIRI.isRtl)
        assertFalse(AppLanguage.ENGLISH.isRtl)
        assertFalse(AppLanguage.HINDI.isRtl)
        assertFalse(AppLanguage.TAMIL.isRtl)
        assertFalse(AppLanguage.TANGLISH.isRtl)
    }

    @Test
    fun uiStrings_preserveCreatorAttributionAcrossAll23Languages() {
        AppLanguage.entries.forEach { lang ->
            val strings = uiStringsFor(lang)
            assertEquals("சு. கோவிந்தராஜன் (Govindharaj)", strings.creatorName)
            assertEquals("தர்மபுரி, தமிழ்நாடு, இந்தியா", strings.creatorLocation)
            assertEquals(OFFICIAL_WEBSITE_URL, strings.officialWebsiteSubtitle)
            assertTrue(strings.dailyKuralLabel.isNotBlank())
            assertTrue(strings.translationUnavailableShort.isNotBlank())
        }

        val en = uiStringsFor(AppLanguage.ENGLISH)
        assertEquals("Daily Kural", en.dailyKuralLabel)
        assertEquals("Settings", en.settingsTitle)
        assertEquals("Previous", en.actionPreviousKural)
        assertEquals("Next", en.actionNextKural)

        val hi = uiStringsFor(AppLanguage.HINDI)
        assertEquals("आज का कुड़ल", hi.dailyKuralLabel)
        assertEquals("सेटिंग्स", hi.settingsTitle)
        assertEquals("पिछला कुड़ल", hi.actionPreviousKural)
        assertEquals("अगला कुड़ल", hi.actionNextKural)

        val ta = uiStringsFor(AppLanguage.TAMIL)
        assertEquals("இன்றைய குறள்", ta.dailyKuralLabel)
        assertEquals("அமைப்புகள்", ta.settingsTitle)
    }

    @Test
    fun localizedContentLabels_supportsTamilEnglishHindiAndFallsBackToTamil() {
        KuralSection.entries.forEach { section ->
            // Tamil returns exact original metadata
            assertEquals(section.tamilTitle, sectionLocalizedTitle(section, AppLanguage.TAMIL))
            assertEquals(section.poeticSubtitle, sectionLocalizedSubtitle(section, AppLanguage.TAMIL))
            assertEquals(section.chapterSummary, sectionLocalizedChapterSummary(section, AppLanguage.TAMIL))

            // English & Hindi provide localized metadata distinct from Tamil
            assertTrue(sectionLocalizedTitle(section, AppLanguage.ENGLISH).isNotBlank())
            assertTrue(sectionLocalizedSubtitle(section, AppLanguage.ENGLISH).isNotBlank())
            assertTrue(sectionLocalizedChapterSummary(section, AppLanguage.ENGLISH).isNotBlank())
            assertTrue(sectionLocalizedTitle(section, AppLanguage.HINDI).isNotBlank())
            assertTrue(sectionLocalizedSubtitle(section, AppLanguage.HINDI).isNotBlank())
            assertTrue(sectionLocalizedChapterSummary(section, AppLanguage.HINDI).isNotBlank())

            // Unlocalized language falls back cleanly to original Tamil
            assertEquals(section.tamilTitle, sectionLocalizedTitle(section, AppLanguage.ASSAMESE))
            assertEquals(section.poeticSubtitle, sectionLocalizedSubtitle(section, AppLanguage.ODIA))
            assertEquals(section.chapterSummary, sectionLocalizedChapterSummary(section, AppLanguage.ASSAMESE))
        }

        // Per-entry sectionTitle/sectionDescription override only for non-Tamil languages
        val entry = englishKaadhalEntry(1)
        assertEquals("Custom Love Section", sectionLocalizedTitle(KuralSection.ORIG_KAADHAL, AppLanguage.ENGLISH, entry))
        assertEquals("Custom section description in English", sectionLocalizedSubtitle(KuralSection.ORIG_KAADHAL, AppLanguage.ENGLISH, entry))
        assertEquals(KuralSection.ORIG_KAADHAL.tamilTitle, sectionLocalizedTitle(KuralSection.ORIG_KAADHAL, AppLanguage.TAMIL, entry))

        val enStrings = uiStringsFor(AppLanguage.ENGLISH)
        assertEquals("Our Love Thirukkural", collectionLocalizedTitle(KuralCollection.ORIGINAL_KAADHAL, enStrings))
        assertEquals("Thiruvalluvar Classic Thirukkural", collectionLocalizedBadge(KuralCollection.THIRUVALLUVAR, enStrings))
    }

    @Test
    fun translationRepository_persistsSectionMetadataSeparatesKeysAndRejectsInvalid() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = KuralTranslationRepository(context)
        repo1.clearLocalCache()

        val source = kaadhalSample(2)
        assertTrue(repo1.saveTranslation(englishKaadhalEntry(2), sourceKural = source))
        assertTrue(repo1.saveTranslation(hindiKaadhalEntry(2), sourceKural = source))

        // Reject copied Tamil & blank entries without inventing translations
        assertFalse(repo1.saveTranslation(englishKaadhalEntry(2).copy(line1 = source.line1), sourceKural = source))
        assertFalse(repo1.saveTranslation(hindiKaadhalEntry(2).copy(line1 = "", line2 = "", meaning = ""), sourceKural = source))

        // Simulate restart with fresh instance
        val repo2 = KuralTranslationRepository(context)
        val enStatus = repo2.getTranslationStatus(AppLanguage.ENGLISH, KuralCollection.ORIGINAL_KAADHAL.id, 2)
        assertTrue(enStatus is TranslationStatus.Available)
        val enSaved = (enStatus as TranslationStatus.Available).entry
        assertEquals("Custom Love Section", enSaved.sectionTitle)
        assertEquals("Custom section description in English", enSaved.sectionDescription)

        val hiStatus = repo2.getTranslationStatus(AppLanguage.HINDI, KuralCollection.ORIGINAL_KAADHAL.id, 2)
        assertTrue(hiStatus is TranslationStatus.Available)
        assertEquals("विशेष प्रेम विभाग", (hiStatus as TranslationStatus.Available).entry.sectionTitle)

        // Must NOT leak into Thiruvalluvar collection or other languages
        assertTrue(repo2.getTranslationStatus(AppLanguage.ENGLISH, KuralCollection.THIRUVALLUVAR.id, 2) is TranslationStatus.NotAvailable)
        assertTrue(repo2.getTranslationStatus(AppLanguage.BENGALI, KuralCollection.ORIGINAL_KAADHAL.id, 2) is TranslationStatus.NotAvailable)

        repo2.clearLocalCache()
    }

    @Test
    fun preferencesRepository_persistsEnglishAndHindiAcrossInstances() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = PreferencesRepository(context)

        repo1.setAppLanguage(AppLanguage.ENGLISH.code)
        assertEquals(AppLanguage.ENGLISH, PreferencesRepository(context).appSettings.first().language)

        repo1.setAppLanguage(AppLanguage.HINDI.code)
        assertEquals(AppLanguage.HINDI, PreferencesRepository(context).appSettings.first().language)

        // Reset back to Tamil default
        repo1.setAppLanguage(AppLanguage.TAMIL.code)
        assertEquals(AppLanguage.TAMIL, PreferencesRepository(context).appSettings.first().language)
    }

    @Test
    fun homeScreen_localizesInEnglishAndHindiAndHidesCreatorNames() {
        val counts = mapOf(
            KuralCollection.ORIGINAL_KAADHAL.id to 1330,
            KuralCollection.THIRUVALLUVAR.id to 1330
        )
        val sectionCounts = KuralSection.entries.associate { it.id to 133 }

        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.ENGLISH) {
                KaadhalOlaichuvadiTheme {
                    HomeScreen(
                        activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                        collectionCounts = counts,
                        dailyKural = kaadhalSample(1),
                        sectionCounts = sectionCounts,
                        onSelectCollection = {},
                        onOpenSection = {},
                        onOpenKural = { _, _ -> },
                        onToggleFavourite = {},
                        onShareDailyImage = {},
                        selectedLanguage = AppLanguage.ENGLISH,
                        dailyTranslationStatus = TranslationStatus.NotAvailable(AppLanguage.ENGLISH)
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Daily Kural", substring = true).assertExists()
        assertTrue(composeRule.onAllNodesWithText("Govindharaj", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("சு. கோவிந்தராஜன்", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("கோவிந்தராஜ்", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("தர்மபுரி", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun settingsScreen_pickerShowsTamilEnglishHindiFirstAndSelectsThem() {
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
        composeRule.onNodeWithTag("language_option_ta").assertIsDisplayed()
        composeRule.onNodeWithTag("language_option_en").assertIsDisplayed()
        composeRule.onNodeWithTag("language_option_hi").assertIsDisplayed().performClick()
        assertEquals(AppLanguage.HINDI, selected)

        composeRule.onNodeWithTag("settings_language_item").performClick()
        composeRule.onNodeWithTag("language_option_en").assertIsDisplayed().performClick()
        assertEquals(AppLanguage.ENGLISH, selected)
    }

    @Test
    fun searchScreen_localizesPlaceholderInEnglish() {
        val counts = mapOf(
            KuralCollection.ORIGINAL_KAADHAL.id to 1330,
            KuralCollection.THIRUVALLUVAR.id to 1330
        )

        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.ENGLISH) {
                KaadhalOlaichuvadiTheme {
                    SearchScreen(
                        activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                        collectionCounts = counts,
                        query = "",
                        searchUiState = SearchUiState.Idle,
                        onSelectCollection = {},
                        onQueryChange = {},
                        onOpenKural = { _, _ -> },
                        onToggleFavourite = {},
                        onShareImage = {},
                        selectedLanguage = AppLanguage.ENGLISH
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Search verse number, word, or meaning…", substring = true).assertExists()
    }

    @Test
    fun kuralReaderScreen_localizesPreviousNextButtonsInEnglish() {
        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.ENGLISH) {
                KaadhalOlaichuvadiTheme {
                    KuralReaderScreen(
                        collection = KuralCollection.ORIGINAL_KAADHAL,
                        kural = kaadhalSample(2),
                        previousKuralNumber = 1,
                        nextKuralNumber = 3,
                        onBack = {},
                        onNavigateToKural = {},
                        onToggleFavourite = {},
                        onShareImage = {},
                        onCopyKural = {},
                        onDeepReflection = {},
                        selectedLanguage = AppLanguage.ENGLISH,
                        translationStatus = TranslationStatus.NotAvailable(AppLanguage.ENGLISH)
                    )
                }
            }
        }
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("previous_kural_button"))
        composeRule.onNodeWithText("Previous").assertIsDisplayed()
        composeRule.onNodeWithText("Next").assertIsDisplayed()
    }

    @Test
    fun favouritesScreen_localizesEmptyStateInHindi() {
        val counts = mapOf(
            KuralCollection.ORIGINAL_KAADHAL.id to 1330,
            KuralCollection.THIRUVALLUVAR.id to 1330
        )

        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.HINDI) {
                KaadhalOlaichuvadiTheme {
                    FavouritesScreen(
                        activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                        collectionCounts = counts,
                        favourites = emptyList(),
                        onSelectCollection = {},
                        onOpenKural = { _, _ -> },
                        onToggleFavourite = {},
                        onShareImage = {},
                        selectedLanguage = AppLanguage.HINDI
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(uiStringsFor(AppLanguage.HINDI).favouritesEmptyTitle, substring = true).assertExists()
    }

    @Test
    fun aboutScreen_localizesLabelsInEnglish() {
        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.ENGLISH) {
                KaadhalOlaichuvadiTheme {
                    AboutScreen(onBack = {})
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("About App").assertExists()
        composeRule.onNodeWithText("Creator").assertExists()
    }

    @Test
    fun adminDashboardNonAdminInfo_localizesInEnglish() {
        composeRule.setContent {
            ProvideAppLanguage(language = AppLanguage.ENGLISH) {
                KaadhalOlaichuvadiTheme {
                    AdminDashboardScreen(
                        uiState = AdminDashboardUiState(
                            accessState = AdminAccessState.Unauthorized(
                                email = "reader@example.com",
                                emailVerified = true
                            )
                        ),
                        onBack = {},
                        onGoogleSignIn = {},
                        onSignOut = {},
                        onRefresh = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Purpose of the App", substring = true).assertExists()
    }

    @Test
    fun shareTemplateAndImageSharer_localizeEnglishAndHindiAndFallbackHonestly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val kural = kaadhalSample(1)
        val enEntry = englishKaadhalEntry(1)
        val hiEntry = hindiKaadhalEntry(1)

        val enTranslated = KuralShareTemplate.buildShareText(context, kural, AppLanguage.ENGLISH, enEntry)
        assertTrue(enTranslated.contains("Kaadhal Thirukkural"))
        assertTrue(enTranslated.contains(enEntry.line1))
        assertTrue(enTranslated.contains(kural.line1))
        assertTrue(enTranslated.contains(KuralShareTemplate.CREATOR_EN))
        assertTrue(enTranslated.contains(KuralShareTemplate.OFFICIAL_WEBSITE_URL))

        val enMissing = KuralShareTemplate.buildShareText(context, kural, AppLanguage.ENGLISH, null)
        assertTrue(enMissing.contains(uiStringsFor(AppLanguage.ENGLISH).translationUnavailableShort))
        assertTrue(enMissing.contains(kural.line1))

        val hiMissing = KuralShareTemplate.buildShareText(context, kural, AppLanguage.HINDI, null)
        assertTrue(hiMissing.contains("अनुवाद उपलब्ध नहीं है"))
        assertTrue(hiMissing.contains(kural.line1))

        val tv = thiruvalluvarSample(1)
        listOf(
            Triple(AppLanguage.TAMIL, tv, null),
            Triple(AppLanguage.ENGLISH, kural, enEntry),
            Triple(AppLanguage.HINDI, kural, hiEntry)
        ).forEach { (lang, entity, entry) ->
            val bitmap = KuralImageSharer.renderKuralScrollBitmap(
                context = context,
                kural = entity,
                language = lang,
                translation = entry
            )
            assertNotNull(bitmap)
            assertEquals(1080, bitmap.width)
            assertEquals(1350, bitmap.height)
            bitmap.recycle()
        }
    }
}
