package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import androidx.compose.ui.platform.LocalContext
import com.example.KuralSpeaker


import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.TranslationFailureReason
import com.example.data.TranslationSource
import com.example.data.TranslationStatus
import com.example.ui.KuralTranslationActionState
import com.example.ui.components.AuthenticSealPill
import com.example.ui.components.CollectionPortraitBackdrop
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.collectionLocalizedTitle
import com.example.ui.i18n.sansFontFamilyFor
import com.example.ui.i18n.sectionLocalizedTitle
import com.example.ui.i18n.serifFontFamilyFor
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KuralReaderScreen(
    collection: KuralCollection,
    kural: KuralEntity?,
    previousKuralNumber: Int?,
    nextKuralNumber: Int?,
    onBack: () -> Unit,
    onNavigateToKural: (Int) -> Unit,
    onToggleFavourite: (KuralEntity) -> Unit,
    onShareImage: (KuralEntity) -> Unit,
    onCopyKural: (KuralEntity) -> Unit,
    onDeepReflection: (KuralEntity) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    selectedLanguage: AppLanguage = AppLanguage.TAMIL,
    translationStatus: TranslationStatus = TranslationStatus.OriginalTamil,
    translationActionState: KuralTranslationActionState = KuralTranslationActionState.Idle,
    onTranslateKural: (() -> Unit)? = null
) {
    val section = remember(kural?.sectionId) {
        kural?.let { KuralSection.fromId(it.sectionId) }
    }
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    val haloColor = MaterialTheme.colorScheme.background
    val isDarkBackdrop = haloColor.luminance() < 0.5f
    val readabilityHalo = remember(haloColor) {
        Shadow(
            color = haloColor.copy(alpha = 0.88f),
            blurRadius = 14f
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Collection-specific portrait:
        // Original Kaadhal -> permanent_love_portrait.png (untouched)
        // Thiruvalluvar -> img_thiruvalluvar_portrait.jpg
        CollectionPortraitBackdrop(
            collection = kural?.collection ?: collection,
            modifier = Modifier.testTag("collection_portrait_background_${collection.id}")
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        val availableEntry = (translationStatus as? TranslationStatus.Available)?.entry
                        Text(
                            text = section?.let { sectionLocalizedTitle(it, selectedLanguage, availableEntry) }
                                ?: collectionLocalizedTitle(collection, uiStrings),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = serifFontFamilyFor(selectedLanguage),
                                fontWeight = FontWeight.Bold,
                                shadow = if (isDarkBackdrop) readabilityHalo else null
                            )
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("reader_back_button")
                        ) {
                            if (isDarkBackdrop) {
                                Surface(
                                    shape = CircleShape,
                                    color = haloColor.copy(alpha = 0.60f)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = uiStrings.actionBack,
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = uiStrings.actionBack
                                )
                            }
                        }
                    },
                    actions = {
                        if (kural != null) {
                            IconButton(
                                onClick = { onToggleFavourite(kural) },
                                modifier = Modifier.testTag("reader_favourite_button")
                            ) {
                                val favIconTint = if (kural.isFavourite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                if (isDarkBackdrop) {
                                    Surface(
                                        shape = CircleShape,
                                        color = haloColor.copy(alpha = 0.60f)
                                    ) {
                                        Icon(
                                            imageVector = if (kural.isFavourite) {
                                                Icons.Filled.Favorite
                                            } else {
                                                Icons.Filled.FavoriteBorder
                                            },
                                            contentDescription = if (kural.isFavourite) {
                                                uiStrings.actionRemoveFavourite
                                            } else {
                                                uiStrings.actionAddFavourite
                                            },
                                            tint = favIconTint,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (kural.isFavourite) {
                                            Icons.Filled.Favorite
                                        } else {
                                            Icons.Filled.FavoriteBorder
                                        },
                                        contentDescription = if (kural.isFavourite) {
                                            uiStrings.actionRemoveFavourite
                                        } else {
                                            uiStrings.actionAddFavourite
                                        },
                                        tint = favIconTint
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { innerPadding ->
            if (kural == null) {
                if (isLoading) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .testTag("reader_loading_state"),
                        verticalArrangement = Arrangement.Center,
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
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .testTag("reader_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiStrings.searchNoResults,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                return@Scaffold
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kural_reader_scroll"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = collectionLocalizedTitle(kural.collection, uiStrings),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = serifFontFamilyFor(selectedLanguage),
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = MaterialTheme.colorScheme.primary,
                                shadow = if (isDarkBackdrop) readabilityHalo else null
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${uiStrings.kuralNumberPrefix}: ${kural.kuralNumber}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                            AuthenticSealPill(
                                text = if (kural.collection == KuralCollection.ORIGINAL_KAADHAL) {
                                    uiStrings.originalCollectionBadge
                                } else {
                                    uiStrings.authenticBadge
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val readerEntry = (translationStatus as? TranslationStatus.Available)?.entry
                        val displayChapterName = if (selectedLanguage != AppLanguage.TAMIL) {
                            readerEntry?.chapterName?.takeIf { it.isNotBlank() } ?: kural.chapterName
                        } else {
                            kural.chapterName
                        }
                        val displayPaalOrSection = if (selectedLanguage != AppLanguage.TAMIL) {
                            sectionLocalizedTitle(
                                section = KuralSection.fromId(kural.sectionId),
                                language = selectedLanguage,
                                translationEntry = readerEntry
                            )
                        } else {
                            kural.paalName
                        }
                        Text(
                            text = if (displayPaalOrSection.isNotBlank()) {
                                "$displayPaalOrSection  •  ${uiStrings.chapterLabel}: $displayChapterName"
                            } else {
                                "${uiStrings.chapterLabel}: $displayChapterName"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                                shadow = if (isDarkBackdrop) readabilityHalo else null
                            ),
                            textAlign = TextAlign.Center
                        )
                    }

                    HorizontalDivider(
                        thickness = 1.2.dp,
                        color = olaColors.hairline
                    )

                    val targetSerif = serifFontFamilyFor(selectedLanguage)
                    val targetSans = sansFontFamilyFor(selectedLanguage)
                    val targetDirection = if (selectedLanguage.isRtl) TextDirection.ContentOrRtl else TextDirection.Ltr
                    val targetAlign = if (selectedLanguage.isRtl) TextAlign.End else TextAlign.Start

                    when (translationStatus) {
                        is TranslationStatus.Available -> {
                            val tr = translationStatus.entry
                            // 1. Primary Translated Verse View
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kural_translation_available_card"),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = String.format(
                                                uiStrings.translationAvailableLabel,
                                                selectedLanguage.displayLabel
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = targetSans,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    val provenanceText = when {
                                        tr.needsReview -> uiStrings.translationNeedsReviewBadge
                                        tr.sourceType == TranslationSource.ON_DEVICE_CACHE -> uiStrings.translationCachedBadge
                                        else -> uiStrings.translationBundledBadge
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = provenanceText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = targetSans,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                .testTag("kural_translation_provenance_badge")
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (tr.line1.isNotBlank()) {
                                        Text(
                                            text = tr.line1,
                                            style = TextStyle(
                                                fontFamily = targetSerif,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 20.sp,
                                                lineHeight = 34.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shadow = readabilityHalo,
                                                textDirection = targetDirection
                                            ),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                .testTag("translated_kural_line_1")
                                        )
                                    }
                                    if (tr.line2.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = tr.line2,
                                            style = TextStyle(
                                                fontFamily = targetSerif,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 20.sp,
                                                lineHeight = 34.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shadow = readabilityHalo,
                                                textDirection = targetDirection
                                            ),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                .testTag("translated_kural_line_2")
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = olaColors.hairline.copy(alpha = 0.7f)
                                )

                                if (tr.meaning.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("translated_kural_meaning_section"),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = uiStrings.meaningLabel,
                                            fontFamily = targetSerif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = targetAlign,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = tr.meaning,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = targetSans,
                                                shadow = readabilityHalo,
                                                textDirection = targetDirection
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = targetAlign,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                if (tr.explanation.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("translated_kural_explanation_section"),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = uiStrings.explanationLabel,
                                            fontFamily = targetSerif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = targetAlign,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = tr.explanation,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = targetSans,
                                                shadow = readabilityHalo,
                                                textDirection = targetDirection
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = targetAlign,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                if (tr.realLifeExample.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = uiStrings.exampleLabel,
                                            fontFamily = targetSerif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = targetAlign,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = tr.realLifeExample,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = targetSans,
                                                shadow = readabilityHalo,
                                                textDirection = targetDirection
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = targetAlign,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                if (tr.lifeLesson.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = uiStrings.lessonLabel,
                                            fontFamily = targetSerif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = targetAlign,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = tr.lifeLesson,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = targetSans,
                                                shadow = readabilityHalo,
                                                textDirection = targetDirection
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = targetAlign,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            // 2. Preserved Original Tamil Reference Card
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("original_tamil_reference_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = uiStrings.originalTamilHeading,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = kural.line1,
                                        style = TextStyle(
                                            fontFamily = TamilSerifFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            lineHeight = 26.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textDirection = TextDirection.Ltr
                                        ),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("kural_line_1")
                                    )
                                    Text(
                                        text = kural.line2,
                                        style = TextStyle(
                                            fontFamily = TamilSerifFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            lineHeight = 26.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textDirection = TextDirection.Ltr
                                        ),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("kural_line_2")
                                    )
                                    Text(
                                        text = kural.meaning,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = TamilSerifFontFamily,
                                            textDirection = TextDirection.Ltr
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        is TranslationStatus.NotAvailable -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.90f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kural_translation_unavailable_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = String.format(
                                            uiStrings.translationUnavailableBannerTitle,
                                            translationStatus.language.displayLabel
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = String.format(
                                            uiStrings.translationUnavailableBannerBody,
                                            translationStatus.language.displayLabel
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    when (translationActionState) {
                                        KuralTranslationActionState.Translating -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .testTag("translate_kural_loading")
                                            ) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = uiStrings.translatingLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        is KuralTranslationActionState.Error -> {
                                            val errMsg = when (translationActionState.reason) {
                                                TranslationFailureReason.OFFLINE -> uiStrings.translationErrorOffline
                                                TranslationFailureReason.TIMEOUT -> uiStrings.translationErrorTimeout
                                                else -> uiStrings.translationErrorGeneric
                                            }
                                            Text(
                                                text = errMsg,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.testTag("translate_kural_error")
                                            )
                                            if (onTranslateKural != null) {
                                                OutlinedButton(
                                                    onClick = onTranslateKural,
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("translate_kural_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Translate,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(text = uiStrings.translationRetryAction)
                                                }
                                            }
                                        }
                                        KuralTranslationActionState.Idle -> {
                                            if (onTranslateKural != null) {
                                                Button(
                                                    onClick = onTranslateKural,
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("translate_kural_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Translate,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(text = uiStrings.translateNowAction)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Preserved Original Tamil Kural & Commentary
                            OriginalTamilVerseSection(
                                kural = kural,
                                readabilityHalo = readabilityHalo,
                                hairlineColor = olaColors.hairline
                            )
                        }

                        TranslationStatus.OriginalTamil -> {
                            OriginalTamilVerseSection(
                                kural = kural,
                                readabilityHalo = readabilityHalo,
                                hairlineColor = olaColors.hairline
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = olaColors.hairline.copy(alpha = 0.7f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { onShareImage(kural) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = uiStrings.actionShareImage,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Button(
                            onClick = { onCopyKural(kural) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_kural_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = uiStrings.actionCopyKural,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
val context = LocalContext.current
val kuralSpeaker = remember { KuralSpeaker(context) }
DisposableEffect(kuralSpeaker) {
    onDispose { kuralSpeaker.shutdown() }
}

Button(
    onClick = {
        kuralSpeaker.speak("${kural.line1} ${kural.line2}")
        
    },
    shape = RoundedCornerShape(50),
    modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
) {
    Text(text = "🔊 குறளைக் கேட்க")
}

                    TextButton(
                        onClick = { onDeepReflection(kural) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("deep_reflection_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiStrings.actionDeepReflection,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    if (previousKuralNumber != null || nextKuralNumber != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = { previousKuralNumber?.let(onNavigateToKural) },
                                enabled = previousKuralNumber != null,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("previous_kural_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = uiStrings.actionPreviousKural,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            TextButton(
                                onClick = { nextKuralNumber?.let(onNavigateToKural) },
                                enabled = nextKuralNumber != null,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("next_kural_button")
                            ) {
                                Text(
                                    text = uiStrings.actionNextKural,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun OriginalTamilVerseSection(
    kural: KuralEntity,
    readabilityHalo: Shadow,
    hairlineColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = kural.line1,
            style = TextStyle(
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 34.sp,
                color = MaterialTheme.colorScheme.onSurface,
                shadow = readabilityHalo,
                textDirection = TextDirection.Ltr
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("kural_line_1")
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = kural.line2,
            style = TextStyle(
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 34.sp,
                color = MaterialTheme.colorScheme.onSurface,
                shadow = readabilityHalo,
                textDirection = TextDirection.Ltr
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("kural_line_2")
        )
    }

    HorizontalDivider(
        thickness = 1.2.dp,
        color = hairlineColor
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = stringResource(R.string.label_commentary_badge),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("kural_meaning_section"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.label_meaning_heading),
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = kural.meaning,
                style = MaterialTheme.typography.bodyLarge.copy(
                    shadow = readabilityHalo,
                    textDirection = TextDirection.Ltr
                ),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("kural_explanation_section"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.label_explanation_heading),
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = kural.explanation,
                style = MaterialTheme.typography.bodyLarge.copy(
                    shadow = readabilityHalo,
                    textDirection = TextDirection.Ltr
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (kural.realLifeExample.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("kural_example_section"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_example_heading),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = kural.realLifeExample,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        shadow = readabilityHalo,
                        textDirection = TextDirection.Ltr
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (kural.lifeLesson.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("kural_lesson_section"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_lesson_heading),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = kural.lifeLesson,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        shadow = readabilityHalo,
                        textDirection = TextDirection.Ltr
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
