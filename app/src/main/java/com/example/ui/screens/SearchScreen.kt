package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.TranslationStatus
import com.example.ui.SearchUiState
import com.example.ui.components.CollectionSelectorBar
import com.example.ui.components.OpenKuralListItem
import com.example.ui.components.palmLeafScrollGrain
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.serifFontFamilyFor
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

private val ORIGINAL_QUICK_SEARCH_TERMS = listOf(
    "காதல்",
    "தோல்வி",
    "பிரிவு",
    "ஏக்கம்",
    "நினைவு",
    "பாசம்",
    "உறவு",
    "வாழ்க்கை"
)

private val THIRUVALLUVAR_QUICK_SEARCH_TERMS = listOf(
    "1",
    "1091",
    "1330",
    "அறம்",
    "அன்பு",
    "கண்ணே",
    "நட்பு",
    "ஊடல்"
)

private val AI_SEARCH_KEYWORDS = listOf(
    "ai", "காதல் ai", "துணை", "ask", "chat", "chatbot",
    "assistant", "bot", "உதவி", "வழிகாட்டி", "ஆலோசனை", "கேள்", "thunai"
)

internal fun isAiCompanionQuery(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return false
    return AI_SEARCH_KEYWORDS.any { it in q }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    activeCollection: KuralCollection,
    collectionCounts: Map<String, Int>,
    query: String,
    searchUiState: SearchUiState,
    onSelectCollection: (KuralCollection) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenKural: (KuralCollection, Int) -> Unit,
    onToggleFavourite: (KuralEntity) -> Unit,
    onShareImage: (KuralEntity) -> Unit,
    modifier: Modifier = Modifier,
    selectedLanguage: AppLanguage = AppLanguage.TAMIL,
    translationStatusFor: (KuralEntity) -> TranslationStatus = { TranslationStatus.OriginalTamil },
    onOpenAiChat: () -> Unit = {}
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    val quickTerms = if (activeCollection == KuralCollection.ORIGINAL_KAADHAL) {
        ORIGINAL_QUICK_SEARCH_TERMS
    } else {
        THIRUVALLUVAR_QUICK_SEARCH_TERMS
    }
    val resultsAlpha by animateFloatAsState(
        targetValue = if (searchUiState is SearchUiState.Loading) 0.72f else 1f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "search_results_opacity"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .palmLeafScrollGrain(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .padding(top = 12.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = uiStrings.navSearch,
                    fontFamily = serifFontFamilyFor(selectedLanguage),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))

                CollectionSelectorBar(
                    activeCollection = activeCollection,
                    collectionCounts = collectionCounts,
                    onSelectCollection = onSelectCollection
                )

                Spacer(modifier = Modifier.height(12.dp))

                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = uiStrings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = uiStrings.navSearch,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = uiStrings.actionClearSearch
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                        unfocusedIndicatorColor = olaColors.hairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input")
                )
            }

            if (searchUiState is SearchUiState.Loading) {
                LinearProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = olaColors.accentTint.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(3.dp)
                        .testTag("search_loading_bar")
                )
                Spacer(modifier = Modifier.height(11.dp))
            } else {
                Spacer(modifier = Modifier.height(14.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 200.dp)
                    .graphicsLayer { alpha = resultsAlpha }
            ) {
                when (searchUiState) {
                SearchUiState.Idle -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = olaColors.hairline.copy(alpha = 0.65f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = uiStrings.searchEmptyPrompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickTerms.forEach { term ->
                                AssistChip(
                                    onClick = { onQueryChange(term) },
                                    label = {
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = null,
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("search_chip_$term")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        SearchAiCompanionCard(
                            selectedLanguage = selectedLanguage,
                            onOpenAiChat = onOpenAiChat
                        )
                    }
                }

                is SearchUiState.Loading -> {
                    if (searchUiState.previousResults.isNotEmpty()) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = olaColors.hairline.copy(alpha = 0.55f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 20.dp)
                        ) {
                            items(
                                items = searchUiState.previousResults,
                                key = { it.uid },
                                contentType = { "kural_item" }
                            ) { kural ->
                                OpenKuralListItem(
                                    kural = kural,
                                    onReadClick = { onOpenKural(kural.collection, kural.kuralNumber) },
                                    onToggleFavourite = { onToggleFavourite(kural) },
                                    onShareImage = { onShareImage(kural) },
                                    selectedLanguage = selectedLanguage,
                                    translationStatus = translationStatusFor(kural)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp)
                                .testTag("search_loading_state"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = uiStrings.searchLoading,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                is SearchUiState.Empty -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp)
                            .testTag("search_empty_state"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = uiStrings.searchNoResults,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        SearchAiCompanionCard(
                            selectedLanguage = selectedLanguage,
                            onOpenAiChat = onOpenAiChat
                        )
                    }
                }

                is SearchUiState.Success -> {
                    val showAiResult = remember(query) { isAiCompanionQuery(query) }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = olaColors.hairline.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        if (showAiResult) {
                            item(key = "ai_companion_result") {
                                SearchAiCompanionCard(
                                    selectedLanguage = selectedLanguage,
                                    onOpenAiChat = onOpenAiChat,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                        items(
                            items = searchUiState.results,
                            key = { it.uid },
                            contentType = { "kural_item" }
                        ) { kural ->
                            OpenKuralListItem(
                                kural = kural,
                                onReadClick = { onOpenKural(kural.collection, kural.kuralNumber) },
                                onToggleFavourite = { onToggleFavourite(kural) },
                                onShareImage = { onShareImage(kural) },
                                selectedLanguage = selectedLanguage,
                                translationStatus = translationStatusFor(kural)
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun SearchAiCompanionCard(
    selectedLanguage: AppLanguage,
    onOpenAiChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val aiText = remember(selectedLanguage) { aiChatStringsFor(selectedLanguage) }
    Surface(
        onClick = onOpenAiChat,
        shape = RoundedCornerShape(18.dp),
        color = AiSlatePalette.BgMid,
        border = BorderStroke(1.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_ai_companion_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = AiSlatePalette.SkyContainer,
                border = BorderStroke(1.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = AiSlatePalette.SkyBright,
                    modifier = Modifier
                        .padding(9.dp)
                        .size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = aiText.homeCardTitle,
                    fontFamily = serifFontFamilyFor(selectedLanguage),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = AiSlatePalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = aiText.homeCardSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = AiSlatePalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = aiText.homeCardCta,
                tint = AiSlatePalette.SkyBright,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
