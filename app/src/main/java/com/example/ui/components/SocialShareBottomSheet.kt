package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralTranslationEntry
import com.example.share.KuralShareTemplate
import com.example.share.ShareOutcome
import com.example.share.ShareSignatureStore
import com.example.share.SocialShareEngine
import com.example.ui.i18n.collectionLocalizedTitle
import com.example.ui.i18n.uiStringsFor
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily
import kotlinx.coroutines.launch

/**
 * Reusable Material 3 social sharing sheet for either a Kural (both collections)
 * or the Official Website URL. Delegates every action to [SocialShareEngine].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialShareBottomSheet(
    kural: KuralEntity?,
    websiteUrl: String = KuralShareTemplate.OFFICIAL_WEBSITE_URL,
    language: AppLanguage = AppLanguage.TAMIL,
    translation: KuralTranslationEntry? = null,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    onKuralShareInitiated: ((KuralEntity) -> Unit)? = null,
    onKuralCopied: ((KuralEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val olaColors = LocalOlaichuvadiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uiStrings = uiStringsFor(language)

    fun handleOutcome(outcome: ShareOutcome, copySuccessMsg: String? = null) {
        when (outcome) {
            is ShareOutcome.OpenedApp -> {
                if (outcome.captionCopied) {
                    onFeedback(context.getString(R.string.social_msg_instagram_caption_copied))
                }
            }
            is ShareOutcome.OpenedChooser -> Unit
            is ShareOutcome.OpenedBrowserFallback -> {
                // Only mention fallback when user tapped an app-first target that went to browser
            }
            is ShareOutcome.SavedImage -> {
                val msg = if (outcome.usedFallback && outcome.captionCopied) {
                    context.getString(R.string.social_msg_instagram_fallback)
                } else {
                    context.getString(R.string.social_msg_image_saved)
                }
                onFeedback(msg)
            }
            is ShareOutcome.Copied -> {
                onFeedback(copySuccessMsg ?: context.getString(R.string.msg_copied_kural))
            }
            is ShareOutcome.Unavailable -> {
                onFeedback(context.getString(R.string.social_msg_unavailable))
            }
            is ShareOutcome.Failed -> {
                onFeedback(context.getString(R.string.msg_share_error))
            }
        }
    }

    val signatureRevision by ShareSignatureStore.revision.collectAsStateWithLifecycle()
    val shareText = remember(kural, language, translation, websiteUrl, signatureRevision) {
        if (kural != null) {
            KuralShareTemplate.buildShareText(context, kural, language, translation)
        } else {
            SocialShareEngine.buildWebsiteShareText(context, websiteUrl)
        }
    }
    val targetUrl = if (kural != null) KuralShareTemplate.buildKuralUrl(kural) else websiteUrl
    val shortXText = if (kural != null) {
        SocialShareEngine.buildShortXText(kural, collectionLocalizedTitle(kural.collection, uiStrings))
    } else {
        "${KuralShareTemplate.PROJECT_TITLE} — ${KuralShareTemplate.CREATOR_DISPLAY}"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("social_share_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (kural != null) {
                    "${stringResource(R.string.social_sheet_title)} • #${kural.kuralNumber}"
                } else {
                    stringResource(R.string.social_sheet_website_title)
                },
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (kural != null) {
                        "${kural.line1}\n${kural.line2}"
                    } else {
                        websiteUrl
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // WhatsApp
            SocialActionButton(
                icon = Icons.Filled.Chat,
                label = stringResource(R.string.social_whatsapp_text),
                testTag = "social_whatsapp_text_button",
                onClick = {
                    val outcome = SocialShareEngine.shareToWhatsAppText(context, shareText)
                    if (kural != null) onKuralShareInitiated?.invoke(kural)
                    handleOutcome(outcome)
                    onDismiss()
                }
            )

            if (kural != null) {
                SocialActionButton(
                    icon = Icons.Filled.Image,
                    label = stringResource(R.string.social_whatsapp_image),
                    testTag = "social_whatsapp_image_button",
                    onClick = {
                        scope.launch {
                            val outcome = SocialShareEngine.shareToWhatsAppImage(context, kural, language, translation)
                            onKuralShareInitiated?.invoke(kural)
                            handleOutcome(outcome)
                            onDismiss()
                        }
                    }
                )

                SocialActionButton(
                    icon = Icons.Filled.PhotoCamera,
                    label = stringResource(R.string.social_instagram_image),
                    testTag = "social_instagram_image_button",
                    onClick = {
                        scope.launch {
                            val outcome = SocialShareEngine.shareToInstagram(context, kural, language, translation)
                            onKuralShareInitiated?.invoke(kural)
                            handleOutcome(outcome)
                            onDismiss()
                        }
                    }
                )

                SocialActionButton(
                    icon = Icons.Filled.PhotoCamera,
                    label = stringResource(R.string.social_instagram_story),
                    testTag = "social_instagram_story_button",
                    onClick = {
                        scope.launch {
                            val outcome = SocialShareEngine.shareToInstagramStory(context, kural, language, translation)
                            onKuralShareInitiated?.invoke(kural)
                            handleOutcome(outcome)
                            onDismiss()
                        }
                    }
                )
            }

            // Facebook
            SocialActionButton(
                icon = Icons.Filled.Public,
                label = stringResource(R.string.social_facebook_share),
                testTag = "social_facebook_button",
                onClick = {
                    scope.launch {
                        val outcome = SocialShareEngine.shareToFacebook(
                            context = context,
                            shareUrl = targetUrl,
                            quote = shareText,
                            kural = kural,
                            language = language,
                            translation = translation,
                            preferImage = kural != null
                        )
                        if (kural != null) onKuralShareInitiated?.invoke(kural)
                        handleOutcome(outcome)
                        onDismiss()
                    }
                }
            )

            // X / Twitter
            SocialActionButton(
                icon = Icons.Filled.Share,
                label = stringResource(R.string.social_x_share),
                testTag = "social_x_button",
                onClick = {
                    val outcome = SocialShareEngine.shareToXText(context, shortXText, targetUrl)
                    if (kural != null) onKuralShareInitiated?.invoke(kural)
                    handleOutcome(outcome)
                    onDismiss()
                }
            )

            HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.7f))

            if (kural != null) {
                SocialActionButton(
                    icon = Icons.Filled.Image,
                    label = stringResource(R.string.social_native_image),
                    testTag = "social_native_image_button",
                    onClick = {
                        scope.launch {
                            val outcome = SocialShareEngine.shareImageNative(context, kural, language, translation)
                            onKuralShareInitiated?.invoke(kural)
                            handleOutcome(outcome)
                            onDismiss()
                        }
                    }
                )

                SocialActionButton(
                    icon = Icons.Filled.Share,
                    label = stringResource(R.string.social_native_text),
                    testTag = "social_native_text_button",
                    onClick = {
                        val outcome = SocialShareEngine.shareTextNative(context, shareText)
                        onKuralShareInitiated?.invoke(kural)
                        handleOutcome(outcome)
                        onDismiss()
                    }
                )

                SocialActionButton(
                    icon = Icons.Filled.Download,
                    label = stringResource(R.string.social_download_image),
                    testTag = "social_download_image_button",
                    onClick = {
                        scope.launch {
                            val outcome = SocialShareEngine.saveKuralImageToGallery(context, kural, language, translation)
                            handleOutcome(outcome)
                            onDismiss()
                        }
                    }
                )

                SocialActionButton(
                    icon = Icons.Filled.ContentCopy,
                    label = stringResource(R.string.social_copy_kural),
                    testTag = "social_copy_kural_button",
                    onClick = {
                        val outcome = SocialShareEngine.copyText(context, shareText, "Kural")
                        onKuralCopied?.invoke(kural)
                        handleOutcome(outcome, context.getString(R.string.msg_copied_kural))
                        onDismiss()
                    }
                )

                SocialActionButton(
                    icon = Icons.Filled.ContentCopy,
                    label = stringResource(R.string.social_copy_meaning),
                    testTag = "social_copy_meaning_button",
                    onClick = {
                        val meaningOnly = SocialShareEngine.buildMeaningOnlyText(context, kural, language, translation)
                        val outcome = SocialShareEngine.copyText(context, meaningOnly, "Meaning")
                        handleOutcome(outcome, context.getString(R.string.social_msg_meaning_copied))
                        onDismiss()
                    }
                )
            } else {
                SocialActionButton(
                    icon = Icons.Filled.Share,
                    label = stringResource(R.string.social_native_text),
                    testTag = "social_native_text_button",
                    onClick = {
                        val outcome = SocialShareEngine.shareTextNative(context, shareText)
                        handleOutcome(outcome)
                        onDismiss()
                    }
                )

                SocialActionButton(
                    icon = Icons.Filled.Language,
                    label = stringResource(R.string.social_share_collection_original),
                    testTag = "social_share_original_collection_button",
                    onClick = {
                        val text = SocialShareEngine.buildCollectionShareText(
                            context,
                            KuralCollection.ORIGINAL_KAADHAL,
                            language
                        )
                        handleOutcome(SocialShareEngine.shareToWhatsAppText(context, text))
                        onDismiss()
                    }
                )

                SocialActionButton(
                    icon = Icons.Filled.Language,
                    label = stringResource(R.string.social_share_collection_classical),
                    testTag = "social_share_classical_collection_button",
                    onClick = {
                        val text = SocialShareEngine.buildCollectionShareText(
                            context,
                            KuralCollection.THIRUVALLUVAR,
                            language
                        )
                        handleOutcome(SocialShareEngine.shareToWhatsAppText(context, text))
                        onDismiss()
                    }
                )
            }

            SocialActionButton(
                icon = Icons.Filled.Link,
                label = stringResource(R.string.social_copy_link),
                testTag = "social_copy_link_button",
                onClick = {
                    val outcome = SocialShareEngine.copyText(context, targetUrl, "Link")
                    handleOutcome(outcome, context.getString(R.string.website_link_copied))
                    onDismiss()
                }
            )

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.social_sheet_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("social_sheet_close_button")
            ) {
                Text(text = stringResource(R.string.social_close))
            }
        }
    }
}

@Composable
private fun SocialActionButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
