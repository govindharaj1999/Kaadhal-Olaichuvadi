package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.isFirebaseInitialized
import com.example.ui.KaadhalAiUiState
import com.example.ui.i18n.sansFontFamilyFor
import com.example.ui.i18n.serifFontFamilyFor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KaadhalAiScreen(
    uiState: KaadhalAiUiState,
    selectedLanguage: AppLanguage,
    onBack: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onSendSuggestion: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onAttachImage: (Uri) -> Unit = {},
    onRemoveAttachedImage: () -> Unit = {},
    onGenerateCard: (String) -> Unit = {},
    onSaveCard: (String) -> Unit = {},
    onShareCard: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isFirebaseReady = remember(context) { isFirebaseInitialized(context) }
    val strings = remember(selectedLanguage) { aiChatStringsFor(selectedLanguage) }
    val listState = rememberLazyListState()

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachImage(uri)
        }
    }

    val lastMessage = uiState.messages.lastOrNull()
    val scrollKey = "${uiState.messages.size}_${lastMessage?.text?.length ?: 0}_${lastMessage?.generatedCardPath.orEmpty()}"
    LaunchedEffect(scrollKey) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        AiSlatePalette.BgTop,
                        AiSlatePalette.BgMid,
                        AiSlatePalette.BgBottom
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Dark slate & sky-blue header
            Surface(
                color = AiSlatePalette.SurfaceHeader,
                shadowElevation = 4.dp,
                border = BorderStroke(0.5.dp, AiSlatePalette.BorderSubtle.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ai_chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backCd,
                            tint = AiSlatePalette.TextPrimary
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(AiSlatePalette.SkyDeep, AiSlatePalette.SkyAccent, AiSlatePalette.SkyBright)
                                )
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = AiSlatePalette.BgTop,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.title,
                            fontFamily = serifFontFamilyFor(selectedLanguage),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = AiSlatePalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${strings.replyLangBadgePrefix} ${selectedLanguage.nativeName}",
                            fontFamily = sansFontFamilyFor(selectedLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = AiSlatePalette.SkyBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("ai_chat_language_badge")
                        )
                    }

                    if (uiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("ai_chat_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = strings.clearChatCd,
                                tint = AiSlatePalette.TextSecondary
                            )
                        }
                    }
                }
            }

            if (!isFirebaseReady) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AiSlatePalette.ErrorBg,
                    border = BorderStroke(0.9.dp, AiSlatePalette.ErrorBorder.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("ai_chat_firebase_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = AiSlatePalette.ErrorText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.reflection_error_not_configured),
                            style = MaterialTheme.typography.bodySmall,
                            color = AiSlatePalette.ErrorText
                        )
                    }
                }
            }

            // Messages or welcome state
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.messages.isEmpty()) {
                    item(key = "welcome_state") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AiSlatePalette.SkyContainer,
                                border = BorderStroke(1.3.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.7f)),
                                modifier = Modifier.size(68.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = AiSlatePalette.SkyBright,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Text(
                                text = strings.welcomeTitle,
                                fontFamily = serifFontFamilyFor(selectedLanguage),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = AiSlatePalette.TextPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = strings.welcomeBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AiSlatePalette.TextSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            // Capability pills
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                strings.featureBadges.forEach { badge ->
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = AiSlatePalette.SkyContainer,
                                        border = BorderStroke(0.9.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AiSlatePalette.SkyBright,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AiSlatePalette.Surface.copy(alpha = 0.85f),
                                border = BorderStroke(0.8.dp, AiSlatePalette.BorderMuted)
                            ) {
                                Text(
                                    text = strings.offlineNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AiSlatePalette.TextMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                strings.suggestedPrompts.forEachIndexed { index, prompt ->
                                    AssistChip(
                                        onClick = { onSendSuggestion(prompt) },
                                        enabled = !uiState.isSending,
                                        label = {
                                            Text(
                                                text = prompt,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(0.9.dp, AiSlatePalette.BorderSubtle),
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = AiSlatePalette.Surface,
                                            labelColor = AiSlatePalette.TextPrimary
                                        ),
                                        modifier = Modifier.testTag("ai_chat_chip_$index")
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.messages,
                        key = { it.id }
                    ) { message ->
                        AiChatBubble(
                            message = message,
                            selectedLanguage = selectedLanguage,
                            strings = strings,
                            onGenerateCard = onGenerateCard,
                            onSaveCard = onSaveCard,
                            onShareCard = onShareCard
                        )
                    }
                }

                if (!uiState.errorMessage.isNullOrBlank()) {
                    item(key = "error_banner") {
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AiSlatePalette.ErrorBg,
                                border = BorderStroke(1.dp, AiSlatePalette.ErrorBorder.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_chat_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = AiSlatePalette.ErrorText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = uiState.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AiSlatePalette.ErrorText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (uiState.canRetry) {
                                        TextButton(
                                            onClick = onRetry,
                                            modifier = Modifier.testTag("ai_chat_retry_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Refresh,
                                                contentDescription = null,
                                                tint = AiSlatePalette.SkyBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.retryLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AiSlatePalette.SkyBright
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom composer bar with Photo Picker + Preview + Input + Send
            Surface(
                color = AiSlatePalette.Surface,
                shadowElevation = 10.dp,
                border = BorderStroke(0.75.dp, AiSlatePalette.BorderSubtle.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!uiState.attachedImageUri.isNullOrBlank()) {
                        AttachedImagePreviewBar(
                            uriString = uiState.attachedImageUri,
                            label = strings.attachedPhotoLabel,
                            removeCd = strings.removePhotoCd,
                            onRemove = onRemoveAttachedImage
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !uiState.isSending && !uiState.isProcessingImage,
                            shape = CircleShape,
                            color = AiSlatePalette.SkyContainer,
                            border = BorderStroke(0.9.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ai_chat_attach_photo_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (uiState.isProcessingImage) {
                                    CircularProgressIndicator(
                                        color = AiSlatePalette.SkyAccent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = strings.attachPhotoCd,
                                        tint = AiSlatePalette.SkyBright,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        val canSend = (uiState.inputText.isNotBlank() || uiState.attachedImage != null) && !uiState.isSending

                        OutlinedTextField(
                            value = uiState.inputText,
                            onValueChange = onInputChange,
                            placeholder = {
                                Text(
                                    text = strings.inputPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AiSlatePalette.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = AiSlatePalette.TextPrimary,
                                unfocusedTextColor = AiSlatePalette.TextPrimary,
                                cursorColor = AiSlatePalette.SkyAccent,
                                focusedBorderColor = AiSlatePalette.SkyAccent,
                                unfocusedBorderColor = AiSlatePalette.BorderMuted,
                                focusedContainerColor = AiSlatePalette.BgMid,
                                unfocusedContainerColor = AiSlatePalette.BgTop.copy(alpha = 0.8f)
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (canSend) {
                                        onSend()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_chat_input")
                        )

                        Surface(
                            onClick = onSend,
                            enabled = canSend,
                            shape = CircleShape,
                            color = if (canSend) AiSlatePalette.SkyAccent else AiSlatePalette.SurfaceElevated,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ai_chat_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (uiState.isSending) {
                                    CircularProgressIndicator(
                                        color = AiSlatePalette.SkyBright,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = strings.sendCd,
                                        tint = if (canSend) AiSlatePalette.BgTop else AiSlatePalette.TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
