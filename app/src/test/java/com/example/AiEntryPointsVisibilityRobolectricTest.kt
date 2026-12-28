package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.ui.KaadhalAiUiState
import com.example.ui.ReflectionUiState
import com.example.ui.SearchUiState
import com.example.ui.screens.KaadhalAiScreen
import com.example.ui.screens.ReflectionScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.isAiCompanionQuery
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiEntryPointsVisibilityRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun isAiCompanionQuery_matchesTamilTanglishAndEnglishKeywords() {
        assertTrue(isAiCompanionQuery("காதல் AI"))
        assertTrue(isAiCompanionQuery("ai"))
        assertTrue(isAiCompanionQuery("துணை"))
        assertTrue(isAiCompanionQuery("ask"))
        assertTrue(isAiCompanionQuery("chatbot"))
        assertTrue(isAiCompanionQuery("உதவி"))
        assertFalse(isAiCompanionQuery(""))
        assertFalse(isAiCompanionQuery("1081"))
    }

    @Test
    fun searchScreen_emptyAiSearch_showsClickableAiCompanionCard() {
        var openedAi = 0
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                SearchScreen(
                    activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                    collectionCounts = emptyMap(),
                    query = "காதல் AI",
                    searchUiState = SearchUiState.Empty("காதல் AI"),
                    onSelectCollection = {},
                    onQueryChange = {},
                    onOpenKural = { _, _ -> },
                    onToggleFavourite = {},
                    onShareImage = {},
                    selectedLanguage = AppLanguage.TAMIL,
                    onOpenAiChat = { openedAi++ }
                )
            }
        }

        composeRule.onNodeWithTag("search_ai_companion_card").assertIsDisplayed().performClick()
        assertEquals(1, openedAi)
    }

    @Test
    fun reflectionScreen_showsAskKaadhalAiShortcutCard() {
        var openedAi = 0
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                ReflectionScreen(
                    promptText = "",
                    uiState = ReflectionUiState.Idle,
                    onPromptChange = {},
                    onSubmit = {},
                    onClear = {},
                    onOpenAiChat = { openedAi++ }
                )
            }
        }

        composeRule.onNodeWithTag("reflection_open_ai_chat_card").assertIsDisplayed().performClick()
        assertEquals(1, openedAi)
    }

    @Test
    fun kaadhalAiScreen_withoutFirebase_rendersWelcomeComposerAndNoticeBanner() {
        FirebaseApp.clearInstancesForTest()
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                KaadhalAiScreen(
                    uiState = KaadhalAiUiState(),
                    selectedLanguage = AppLanguage.TAMIL,
                    onBack = {},
                    onInputChange = {},
                    onSend = {},
                    onSendSuggestion = {},
                    onRetry = {},
                    onClearChat = {}
                )
            }
        }

        composeRule.onNodeWithTag("ai_chat_firebase_notice").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_chat_input").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_chat_attach_photo_button").assertIsDisplayed()
    }
}
