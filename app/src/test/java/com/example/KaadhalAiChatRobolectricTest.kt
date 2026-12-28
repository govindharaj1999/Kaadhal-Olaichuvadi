package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiAttachedImage
import com.example.data.AiChatRole
import com.example.data.AiChatTurn
import com.example.data.AppLanguage
import com.example.data.KaadhalAiChatRepository
import com.example.data.KaadhalAiPrompts
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralGroundingRetriever
import com.example.share.AiKuralCardGenerator
import com.example.ui.KaadhalAiMessage
import com.example.ui.KaadhalAiUiState
import com.example.ui.KaadhalAiViewModel
import com.example.ui.ReflectionErrorKind
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KaadhalAiScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KaadhalAiChatRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeAiChatRepository(
        private val handler: suspend (
            userMessage: String,
            history: List<AiChatTurn>,
            language: AppLanguage,
            onChunk: (String) -> Unit
        ) -> String
    ) : KaadhalAiChatRepository {
        var callCount = 0
        var lastLanguage: AppLanguage? = null
        var lastHistory: List<AiChatTurn> = emptyList()
        var lastGroundingContext: String = ""
        var lastAttachedImage: AiAttachedImage? = null

        override suspend fun sendMessageStream(
            userMessage: String,
            history: List<AiChatTurn>,
            language: AppLanguage,
            groundingContext: String,
            attachedImage: AiAttachedImage?,
            onChunk: (String) -> Unit
        ): String {
            callCount++
            lastLanguage = language
            lastHistory = history
            lastGroundingContext = groundingContext
            lastAttachedImage = attachedImage
            return handler(userMessage, history, language, onChunk)
        }
    }

    @Test
    fun systemInstruction_locksToSelectedLanguageAndCoversAllRequiredTopics() {
        val taPrompt = KaadhalAiPrompts.buildSystemInstruction(AppLanguage.TAMIL)
        assertTrue(taPrompt.contains("நவீன தமிழில் மட்டும்"))
        assertTrue(taPrompt.contains("1081–1330"))
        assertTrue(taPrompt.contains("1,330"))
        assertTrue(taPrompt.contains("original_kaadhal_1330.json"))
        assertTrue(taPrompt.contains("thirukkural_1330.json"))
        assertTrue(taPrompt.contains("relationship"))

        val tgPrompt = KaadhalAiPrompts.buildSystemInstruction(AppLanguage.TANGLISH)
        assertTrue(tgPrompt.contains("Tanglish"))
        assertTrue(tgPrompt.contains("1081–1330"))

        listOf(
            AppLanguage.ENGLISH,
            AppLanguage.HINDI,
            AppLanguage.TELUGU,
            AppLanguage.MALAYALAM,
            AppLanguage.KANNADA
        ).forEach { lang ->
            val prompt = KaadhalAiPrompts.buildSystemInstruction(lang)
            assertTrue("${lang.code} missing englishName", prompt.contains(lang.englishName))
            assertTrue("${lang.code} missing nativeName", prompt.contains(lang.nativeName))
            assertTrue("${lang.code} missing code", prompt.contains("code=${lang.code}"))
            assertTrue("${lang.code} missing 1081-1330 scope", prompt.contains("1081–1330"))
            assertTrue("${lang.code} missing 1330 scope", prompt.contains("1,330"))
        }
    }

    @Test
    fun viewModel_whenOffline_showsFriendlyErrorWithoutCallingRepository() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeAiChatRepository { _, _, _, _ -> "should not run" }
        val vm = KaadhalAiViewModel(app, fakeRepo).apply {
            networkChecker = { false }
        }

        vm.updateInput("குறள் 1081 விளக்கம்")
        vm.sendCurrentInput(AppLanguage.TAMIL)
        advanceUntilIdle()

        assertEquals(0, fakeRepo.callCount)
        assertEquals(1, vm.uiState.value.messages.size)
        assertEquals(AiChatRole.USER, vm.uiState.value.messages.first().role)
        assertEquals(ReflectionErrorKind.OFFLINE, vm.uiState.value.errorKind)
        assertTrue(vm.uiState.value.canRetry)
        assertNotNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun viewModel_streamsReplyAndPreservesMultiTurnHistory() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeAiChatRepository { msg, history, _, onChunk ->
            val reply = if (history.isEmpty()) "First reply for: $msg" else "Follow-up reply for: $msg"
            onChunk(reply.take(10))
            onChunk(reply)
            reply
        }
        val vm = KaadhalAiViewModel(
            app,
            fakeRepo,
            KuralGroundingRetriever(context = app, ioDispatcher = testDispatcher)
        ).apply {
            networkChecker = { true }
        }

        vm.updateInput("Explain Kural 1081")
        vm.sendCurrentInput(AppLanguage.ENGLISH)
        advanceUntilIdle()

        assertEquals(AppLanguage.ENGLISH, fakeRepo.lastLanguage)
        assertTrue(fakeRepo.lastGroundingContext.contains("VERIFIED LOCAL KURALS"))
        assertTrue(fakeRepo.lastHistory.isEmpty())
        assertEquals(2, vm.uiState.value.messages.size)
        assertEquals("First reply for: Explain Kural 1081", vm.uiState.value.messages[1].text)
        assertFalse(vm.uiState.value.messages[1].isStreaming)
        assertFalse(vm.uiState.value.isSending)

        vm.sendSuggestedPrompt("Tell me more about oodal", AppLanguage.ENGLISH)
        advanceUntilIdle()

        assertEquals(2, fakeRepo.lastHistory.size)
        assertEquals(AiChatRole.USER, fakeRepo.lastHistory[0].role)
        assertEquals(AiChatRole.ASSISTANT, fakeRepo.lastHistory[1].role)
        assertEquals(4, vm.uiState.value.messages.size)
        assertEquals("Follow-up reply for: Tell me more about oodal", vm.uiState.value.messages[3].text)
    }

    @Test
    fun viewModel_errorAndRetry_recoversWithoutDuplicateUserBubble() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        var failNext = true
        val fakeRepo = FakeAiChatRepository { _, _, _, onChunk ->
            if (failNext) {
                throw IOException("Network dropped")
            }
            onChunk("Recovered answer")
            "Recovered answer"
        }
        val vm = KaadhalAiViewModel(
            app,
            fakeRepo,
            KuralGroundingRetriever(context = app, ioDispatcher = testDispatcher)
        ).apply {
            networkChecker = { true }
        }

        vm.updateInput("How to heal heartbreak?")
        vm.sendCurrentInput(AppLanguage.ENGLISH)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.messages.size)
        assertEquals(ReflectionErrorKind.NETWORK, vm.uiState.value.errorKind)
        assertTrue(vm.uiState.value.canRetry)

        failNext = false
        vm.retryLastMessage(AppLanguage.ENGLISH)
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.messages.size)
        assertEquals(AiChatRole.USER, vm.uiState.value.messages[0].role)
        assertEquals("Recovered answer", vm.uiState.value.messages[1].text)
        assertNull(vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.canRetry)
    }

    @Test
    fun kaadhalAiScreen_displaysWelcomeChipsLanguageBadgeAndInput() {
        var sentClicked = false
        var selectedChip: String? = null
        var backClicked = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                KaadhalAiScreen(
                    uiState = KaadhalAiUiState(inputText = "குறள் 1081"),
                    selectedLanguage = AppLanguage.MALAYALAM,
                    onBack = { backClicked = true },
                    onInputChange = {},
                    onSend = { sentClicked = true },
                    onSendSuggestion = { selectedChip = it },
                    onRetry = {},
                    onClearChat = {}
                )
            }
        }

        composeRule.onNodeWithTag("ai_chat_language_badge").assertIsDisplayed()
        composeRule.onNodeWithText("മറുപടി: മലയാളം").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("ai_chat_chip_0"))
        composeRule.onNodeWithTag("ai_chat_chip_0").assertIsDisplayed().performClick()
        assertNotNull(selectedChip)
        composeRule.onNodeWithTag("ai_chat_send_button").assertIsEnabled().performClick()
        assertTrue(sentClicked)
        composeRule.onNodeWithTag("ai_chat_back_button").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun kaadhalAiScreen_rendersConversationAndErrorBanner() {
        var retried = false
        var cleared = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                KaadhalAiScreen(
                    uiState = KaadhalAiUiState(
                        messages = listOf(
                            KaadhalAiMessage(role = AiChatRole.USER, text = "Vanakkam"),
                            KaadhalAiMessage(role = AiChatRole.ASSISTANT, text = "Vanakkam! Epdi help pannatum?")
                        ),
                        errorMessage = "Internet connection needed.",
                        canRetry = true
                    ),
                    selectedLanguage = AppLanguage.TANGLISH,
                    onBack = {},
                    onInputChange = {},
                    onSend = {},
                    onSendSuggestion = {},
                    onRetry = { retried = true },
                    onClearChat = { cleared = true }
                )
            }
        }

        composeRule.onNodeWithTag("ai_chat_user_bubble").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_chat_assistant_bubble").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_chat_error_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_chat_retry_button").performClick()
        assertTrue(retried)
        composeRule.onNodeWithTag("ai_chat_clear_button").performClick()
        assertTrue(cleared)
    }

    @Test
    fun homeScreen_displaysAskAiCardAndInvokesCallback() {
        var openedAi = false
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                HomeScreen(
                    activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                    collectionCounts = mapOf(
                        KuralCollection.ORIGINAL_KAADHAL.id to 1330,
                        KuralCollection.THIRUVALLUVAR.id to 1330
                    ),
                    dailyKural = null,
                    sectionCounts = emptyMap(),
                    onSelectCollection = {},
                    onOpenSection = {},
                    onOpenKural = { _, _ -> },
                    onToggleFavourite = {},
                    onShareDailyImage = {},
                    onOpenAiChat = { openedAi = true }
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("home_ask_ai_card"))
        composeRule.onNodeWithTag("home_ask_ai_card").assertIsDisplayed().performClick()
        assertTrue(openedAi)
    }

    @Test
    fun groundingRetriever_indexesBothCollectionsAndMatchesNumbersAndEmotions() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val retriever = KuralGroundingRetriever(context = app)

        val kaadhalRes = retriever.retrieveRelevant("காதல் திருக்குறள் குறள் 1 விளக்கம்")
        assertTrue(kaadhalRes.matches.isNotEmpty())
        assertEquals(KuralCollection.ORIGINAL_KAADHAL, kaadhalRes.primaryKural?.collection)
        assertEquals(1, kaadhalRes.primaryKural?.kuralNumber)
        assertTrue(kaadhalRes.formattedContext.contains("கண்களில் மலர்ந்த கனிவான பார்வை"))

        val tvRes = retriever.retrieveRelevant("திருவள்ளுவர் குறள் 1081 விளக்கம்")
        assertTrue(tvRes.matches.isNotEmpty())
        assertEquals(KuralCollection.THIRUVALLUVAR, tvRes.primaryKural?.collection)
        assertEquals(1081, tvRes.primaryKural?.kuralNumber)

        val emotionRes = retriever.retrieveRelevant("பிரிவின் வலி மற்றும் மன அமைதிக்கு ஆலோசனை தாருங்கள்")
        assertTrue(emotionRes.matches.isNotEmpty())
        assertTrue(emotionRes.formattedContext.contains("VERIFIED LOCAL KURALS"))
    }

    @Test
    fun aiKuralCardGenerator_rendersDarkSlateCardWithAttributionAndTriggersDetection() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertTrue(AiKuralCardGenerator.wantsGeneratedCard("இந்தக் குறளை படமாக உருவாக்கு"))
        assertTrue(AiKuralCardGenerator.wantsGeneratedCard("Generate image card please"))
        assertFalse(AiKuralCardGenerator.wantsGeneratedCard("குறள் 1081 பொருள் என்ன?"))

        val sampleKural = KuralEntity(
            uid = "original_kaadhal_1",
            collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
            kuralNumber = 1,
            sectionId = "orig_kaadhal",
            chapterName = "முதல் பார்வை",
            line1 = "கண்களில் மலர்ந்த கனிவான பார்வை",
            line2 = "உள்ளத்தில் விதைத்தது உயிரான காதல்.",
            meaning = "ஒரு கனிவான பார்வை இதயத்தில் உண்மையான காதலைத் தொடங்குகிறது.",
            explanation = "முதல் பார்வை இரு உள்ளங்களையும் இணைக்கும்."
        )
        val result = AiKuralCardGenerator.generateAndCacheCard(
            context = app,
            messageId = "test_card_1",
            kural = sampleKural,
            aiReply = "அன்பு அமைதியாக இதயத்தில் மலரும்; பொறுமையும் புரிதலும் உறவை வலிமையாக்கும்.",
            language = AppLanguage.TAMIL
        )
        assertTrue("Expected card generation success", result.isSuccess)
        val file = result.getOrThrow()
        assertTrue(file.exists() && file.length() > 1000L)
        assertTrue(
            AiKuralCardGenerator.buildShareCaption(sampleKural, "அன்பு அமைதியாக மலரும்")
                .contains("19/12/2026")
        )
        file.delete()
    }

    @Test
    fun kaadhalAiScreen_showsPhotoPickerGenerateCardAndSaveShareActions() {
        var generateClickedId: String? = null
        var savedId: String? = null
        var sharedId: String? = null
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dummyCardFile = File(app.cacheDir, "dummy_card.png").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        try {
            val sampleKural = KuralEntity(
                uid = "thiruvalluvar_1081",
                collectionId = KuralCollection.THIRUVALLUVAR.id,
                kuralNumber = 1081,
                sectionId = "tv_kamathuppal",
                chapterName = "தகையணங்குறுத்தல்",
                line1 = "அணங்குகொல் ஆய்மயில் கொல்லோ",
                line2 = "கனங்குழை மாதர்கொல் மாலுமென் நெஞ்சு.",
                meaning = "இவள் தெய்வமா, மயிலா, மனுஷியா என மனம் மயங்குகிறது.",
                explanation = "முதல் பார்வையின் வியப்பு."
            )
            composeRule.setContent {
                KaadhalOlaichuvadiTheme {
                    KaadhalAiScreen(
                        uiState = KaadhalAiUiState(
                            messages = listOf(
                                KaadhalAiMessage(
                                    id = "m1",
                                    role = AiChatRole.ASSISTANT,
                                    text = "அழகான முதல் பார்வை பற்றிய குறள்.",
                                    groundedKural = sampleKural
                                ),
                                KaadhalAiMessage(
                                    id = "m2",
                                    role = AiChatRole.ASSISTANT,
                                    text = "படமாக உருவாக்கப்பட்டது.",
                                    groundedKural = sampleKural,
                                    generatedCardPath = dummyCardFile.absolutePath
                                )
                            )
                        ),
                        selectedLanguage = AppLanguage.TAMIL,
                        onBack = {},
                        onInputChange = {},
                        onSend = {},
                        onSendSuggestion = {},
                        onRetry = {},
                        onClearChat = {},
                        onGenerateCard = { generateClickedId = it },
                        onSaveCard = { savedId = it },
                        onShareCard = { sharedId = it }
                    )
                }
            }

            composeRule.onNodeWithTag("ai_chat_attach_photo_button").assertIsDisplayed().assertIsEnabled()
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("ai_chat_generate_card_button"))
            composeRule.onNodeWithTag("ai_chat_generate_card_button").assertIsDisplayed().performClick()
            assertEquals("m1", generateClickedId)

            composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("ai_chat_save_card_button"))
            composeRule.onNodeWithTag("ai_chat_save_card_button").assertIsDisplayed().performClick()
            assertEquals("m2", savedId)
            composeRule.onNodeWithTag("ai_chat_share_card_button").assertIsDisplayed().performClick()
            assertEquals("m2", sharedId)
        } finally {
            dummyCardFile.delete()
        }
    }
}
