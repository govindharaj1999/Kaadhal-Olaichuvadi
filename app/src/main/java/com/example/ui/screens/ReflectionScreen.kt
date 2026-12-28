package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ReflectionUiState
import com.example.ui.components.palmLeafScrollGrain
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.serifFontFamilyFor
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

private val SAMPLE_PROMPTS = listOf(
    "பிரிவின் வலியை ஆற்றும் வள்ளுவத்தின் பார்வை என்ன?",
    "ஊடல் ஏன் காதலை இன்னும் இனிமையாக்குகிறது?",
    "ஒருதலைக் காதலில் மனம் அமைதி பெற என்ன வழி?",
    "நினைவுகளால் நெஞ்சம் வாடும் மாலைப் பொழுதில் ஆறுதல் தரும் விளக்கம்"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReflectionScreen(
    promptText: String,
    uiState: ReflectionUiState,
    onPromptChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = onSubmit,
    onOpenAiChat: () -> Unit = {}
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    val appLanguage = LocalAppLanguage.current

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val aiText = androidx.compose.runtime.remember(appLanguage) {
                aiChatStringsFor(appLanguage)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = uiStrings.reflectionTitle,
                    fontFamily = serifFontFamilyFor(appLanguage),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = onOpenAiChat,
                    shape = RoundedCornerShape(50),
                    color = AiSlatePalette.BgMid,
                    border = BorderStroke(1.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.8f)),
                    modifier = Modifier.testTag("reflection_open_ai_chat_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = AiSlatePalette.SkyBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = aiText.homeCardTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AiSlatePalette.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = uiStrings.reflectionSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextField(
                value = promptText,
                onValueChange = onPromptChange,
                placeholder = {
                    Text(
                        text = uiStrings.reflectionInputHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = olaColors.hairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reflection_input")
            )

            Button(
                onClick = onSubmit,
                enabled = promptText.isNotBlank() && uiState !is ReflectionUiState.Loading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reflection_submit_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = uiStrings.reflectionSubmit,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = olaColors.hairline.copy(alpha = 0.65f)
            )

            when (uiState) {
                is ReflectionUiState.Idle -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = uiStrings.reflectionOfflineNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SAMPLE_PROMPTS.forEachIndexed { index, sample ->
                                AssistChip(
                                    onClick = { onPromptChange(sample) },
                                    label = {
                                        Text(
                                            text = sample,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    border = null,
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("reflection_sample_$index")
                                )
                            }
                        }
                    }
                }

                is ReflectionUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = uiStrings.reflectionLoading,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                is ReflectionUiState.Streaming -> {
                    OpenReflectionResultSection(text = uiState.text)
                }

                is ReflectionUiState.Success -> {
                    OpenReflectionResultSection(text = uiState.text)
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = onClear,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reflection_clear_button")
                    ) {
                        Text(
                            text = uiStrings.actionClearReflection,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                is ReflectionUiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (uiState.canRetry) {
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("reflection_retry_button")
                            ) {
                                Text(
                                    text = uiStrings.reflectionRetry,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        TextButton(
                            onClick = onClear,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("reflection_retry_clear_button")
                        ) {
                            Text(
                                text = uiStrings.actionClearReflection,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun OpenReflectionResultSection(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reflection_result_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = LocalAppUiStrings.current.reflectionBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
