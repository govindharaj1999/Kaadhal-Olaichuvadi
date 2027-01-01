package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.TranslationStatus
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.collectionLocalizedTitle
import com.example.ui.i18n.sansFontFamilyFor
import com.example.ui.i18n.sectionLocalizedTitle
import com.example.ui.i18n.serifFontFamilyFor
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily
import kotlin.math.roundToInt

fun sectionIcon(section: KuralSection): ImageVector = when (section) {
    KuralSection.ORIG_KAADHAL -> Icons.Filled.Favorite
    KuralSection.ORIG_KAADHAL_THOLVI -> Icons.Filled.HeartBroken
    KuralSection.ORIG_PIRIVU -> Icons.Filled.Air
    KuralSection.ORIG_YEKKAM -> Icons.Filled.Visibility
    KuralSection.ORIG_NINAIVUGAL -> Icons.Filled.AutoStories
    KuralSection.ORIG_UNARVUGAL -> Icons.Filled.Spa
    KuralSection.ORIG_MANAVUNARVU -> Icons.Filled.Psychology
    KuralSection.ORIG_PAASAM -> Icons.Filled.VolunteerActivism
    KuralSection.ORIG_URAVUGAL -> Icons.Filled.Diversity3
    KuralSection.ORIG_VAAZHKKAI -> Icons.Filled.WbSunny
    KuralSection.TV_ARATHUPPAL -> Icons.Filled.Balance
    KuralSection.TV_PORUTPAL -> Icons.AutoMirrored.Filled.MenuBook
    KuralSection.TV_KAMATHUPPAL -> Icons.Filled.Mood
}

@Composable
fun Modifier.palmLeafScrollGrain(): Modifier {
    val olaColors = LocalOlaichuvadiColors.current
    val bg = MaterialTheme.colorScheme.background
    return this
        .background(bg)
        .drawWithCache {
            val step = 18.dp.toPx()
            val strokeWidth = 1.dp.toPx()
            val grainColor = olaColors.grainLine
            onDrawBehind {
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = grainColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = strokeWidth
                    )
                    y += step
                }
            }
        }
}

internal const val PORTRAIT_BACKDROP_ALPHA: Float = 0.44f

/**
 * Light parchment backgrounds use [BlendMode.Multiply] so the white/cream paper edge
 * dissolves seamlessly into the page (preserving exact White/Light theme appearance).
 * Dark, medium-black, and pure-black backgrounds must use [BlendMode.SrcOver] so the
 * original colorful pencil-sketch portrait is not crushed toward black by multiplication.
 */
internal fun portraitBackdropBlendMode(backgroundColor: Color): BlendMode =
    if (backgroundColor.luminance() < 0.5f) {
        BlendMode.SrcOver
    } else {
        BlendMode.Multiply
    }

@Composable
fun CollectionPortraitBackdrop(
    collection: KuralCollection,
    modifier: Modifier = Modifier,
    isAdmin: Boolean = false
) {
    val portraitRes = when (collection) {
        KuralCollection.ORIGINAL_KAADHAL -> {
            if (isAdmin) {
                R.drawable.kural_bg_color
            } else {
                R.drawable.kural_bg_sketch
            }
        }
        KuralCollection.THIRUVALLUVAR -> R.drawable.img_thiruvalluvar_portrait
    }
    
    val portraitBitmap = ImageBitmap.imageResource(id = portraitRes)
    val bgColor = MaterialTheme.colorScheme.background
    val olaColors = LocalOlaichuvadiColors.current
    val blendMode = portraitBackdropBlendMode(bgColor)

    androidx.compose.foundation.layout.Spacer(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawWithCache {
                val step = 18.dp.toPx()
                val strokeWidth = 1.dp.toPx()
                val grainColor = olaColors.grainLine
                val imgW = portraitBitmap.width.toFloat().coerceAtLeast(1f)
                val imgH = portraitBitmap.height.toFloat().coerceAtLeast(1f)
                val targetHeight = (size.height * 0.64f).coerceAtLeast(size.width * 0.90f)
                val scale = maxOf(size.width / imgW, targetHeight / imgH)
                val drawW = (imgW * scale).roundToInt()
                val drawH = (imgH * scale).roundToInt()
                val offsetX = ((size.width - drawW) / 2f).roundToInt()
                val offsetY = (size.height * 0.05f).roundToInt()
                val vignetteBrush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.56f to bgColor.copy(alpha = 0.14f),
                    0.78f to bgColor.copy(alpha = 0.68f),
                    1.0f to bgColor.copy(alpha = 0.92f)
                )

                onDrawBehind {
                    var y = step
                    while (y < size.height) {
                        drawLine(
                            color = grainColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = strokeWidth
                        )
                        y += step
                    }

                    drawImage(
                        image = portraitBitmap,
                        dstOffset = IntOffset(offsetX, offsetY),
                        dstSize = IntSize(drawW, drawH),
                        alpha = PORTRAIT_BACKDROP_ALPHA,
                        blendMode = blendMode
                    )

                    drawRect(brush = vignetteBrush)
                }
            }
    )
}

@Composable
fun CollectionSelectorBar(
    activeCollection: KuralCollection,
    collectionCounts: Map<String, Int>,
    onSelectCollection: (KuralCollection) -> Unit,
    modifier: Modifier = Modifier
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KuralCollection.entries.forEach { collection ->
            val selected = activeCollection == collection
            val count = collectionCounts[collection.id] ?: 0
            val portraitRes = when (collection) {
                KuralCollection.ORIGINAL_KAADHAL -> R.drawable.permanent_love_portrait
                KuralCollection.THIRUVALLUVAR -> R.drawable.img_thiruvalluvar_portrait
            }
            val portraitDesc = when (collection) {
                KuralCollection.ORIGINAL_KAADHAL -> uiStrings.cdPermanentPortrait
                KuralCollection.THIRUVALLUVAR -> uiStrings.cdThiruvalluvarPortrait
            }
            val cardGradient = when (collection) {
                KuralCollection.ORIGINAL_KAADHAL -> Brush.linearGradient(
                    colors = if (selected) {
                        listOf(Color(0xFFC2185B), Color(0xFF6A1B9A), Color(0xFFEC407A))
                    } else if (olaColors.isDark) {
                        listOf(Color(0xFF3A1244), Color(0xFF28103D))
                    } else {
                        listOf(Color(0xFFFCE4EC), Color(0xFFF3E5F5))
                    }
                )
                KuralCollection.THIRUVALLUVAR -> Brush.linearGradient(
                    colors = if (selected) {
                        listOf(Color(0xFF1A36A8), Color(0xFF0A8754), Color(0xFF283593))
                    } else if (olaColors.isDark) {
                        listOf(Color(0xFF12274A), Color(0xFF0D332B))
                    } else {
                        listOf(Color(0xFFE3ECFF), Color(0xFFD5F5E7))
                    }
                )
            }
            val borderColor = when {
                selected -> olaColors.goldBright
                collection == KuralCollection.ORIGINAL_KAADHAL -> olaColors.magenta.copy(alpha = 0.38f)
                else -> olaColors.emerald.copy(alpha = 0.42f)
            }
            val titleColor = when {
                selected -> Color.White
                olaColors.isDark -> Color(0xFFFFF5EE)
                collection == KuralCollection.ORIGINAL_KAADHAL -> Color(0xFF5D0B3C)
                else -> Color(0xFF0B2C52)
            }
            val badgeBg = when {
                selected -> Color(0x3DFFFFFF)
                collection == KuralCollection.ORIGINAL_KAADHAL -> olaColors.magenta.copy(alpha = 0.14f)
                else -> olaColors.emerald.copy(alpha = 0.16f)
            }
            val badgeText = when {
                selected -> Color(0xFFFFF3CC)
                olaColors.isDark -> olaColors.goldBright
                collection == KuralCollection.ORIGINAL_KAADHAL -> Color(0xFF9C114A)
                else -> Color(0xFF06633D)
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                shadowElevation = if (selected) 8.dp else 2.dp,
                border = androidx.compose.foundation.BorderStroke(
                    width = if (selected) 1.8.dp else 1.1.dp,
                    color = borderColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 66.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardGradient)
                    .clickable { onSelectCollection(collection) }
                    .testTag("collection_tab_${collection.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (selected) olaColors.goldBright else borderColor.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Image(
                            painter = painterResource(id = portraitRes),
                            contentDescription = portraitDesc,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .padding(2.dp)
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = collectionLocalizedTitle(collection, uiStrings),
                            fontFamily = serifFontFamilyFor(LocalAppLanguage.current),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = titleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg
                        ) {
                            Text(
                                text = String.format(uiStrings.collectionCountFormat, count),
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeText,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuthenticSealPill(
    text: String,
    modifier: Modifier = Modifier
) {
    val olaColors = LocalOlaichuvadiColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = olaColors.authenticSealBg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = olaColors.authenticSealText,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OpenKuralListItem(
    kural: KuralEntity,
    onReadClick: () -> Unit,
    onToggleFavourite: () -> Unit,
    onShareImage: () -> Unit,
    modifier: Modifier = Modifier,
    selectedLanguage: AppLanguage = AppLanguage.TAMIL,
    translationStatus: TranslationStatus = TranslationStatus.OriginalTamil
) {
    val section = remember(kural.sectionId) { KuralSection.fromId(kural.sectionId) }
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    val availableEntry = (translationStatus as? TranslationStatus.Available)?.entry
    val displayLine1 = availableEntry?.line1?.takeIf { it.isNotBlank() } ?: kural.line1
    val displayLine2 = availableEntry?.line2?.takeIf { it.isNotBlank() } ?: kural.line2
    val displayMeaning = availableEntry?.meaning?.takeIf { it.isNotBlank() } ?: kural.meaning
    val isTranslated = availableEntry != null
    val verseFont = if (isTranslated) serifFontFamilyFor(selectedLanguage) else TamilSerifFontFamily
    val bodyFont = if (isTranslated) sansFontFamilyFor(selectedLanguage) else TamilSerifFontFamily
    val textDirection = if (isTranslated && selectedLanguage.isRtl) TextDirection.ContentOrRtl else TextDirection.Ltr
    val textAlign = if (isTranslated && selectedLanguage.isRtl) TextAlign.End else TextAlign.Start

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onReadClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("kural_card_${kural.collectionId}_${kural.kuralNumber}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${uiStrings.kuralNumberPrefix} ${kural.kuralNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = sectionLocalizedTitle(section, selectedLanguage, availableEntry),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFavourite,
                    modifier = Modifier.testTag("card_fav_${kural.collectionId}_${kural.kuralNumber}")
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
                        tint = if (kural.isFavourite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onShareImage,
                    modifier = Modifier.testTag("card_share_${kural.collectionId}_${kural.kuralNumber}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = uiStrings.actionShareImage,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (translationStatus is TranslationStatus.NotAvailable) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .testTag("card_translation_unavailable_${kural.collectionId}_${kural.kuralNumber}")
            ) {
                Text(
                    text = "${translationStatus.language.englishName}: ${uiStrings.translationUnavailableShort}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Text(
            text = "$displayLine1\n$displayLine2",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = verseFont,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 27.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textDirection = textDirection
            ),
            textAlign = textAlign,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_verse_${kural.collectionId}_${kural.kuralNumber}")
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = displayMeaning,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = bodyFont,
                textDirection = textDirection
            ),
            textAlign = textAlign,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_meaning_${kural.collectionId}_${kural.kuralNumber}")
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val cardChapterName = if (selectedLanguage != AppLanguage.TAMIL) {
                availableEntry?.chapterName?.takeIf { it.isNotBlank() } ?: kural.chapterName
            } else {
                kural.chapterName
            }
            Text(
                text = "${uiStrings.chapterLabel}: $cardChapterName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = uiStrings.actionReadFull,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        HorizontalDivider(
            thickness = 1.dp,
            color = olaColors.hairline.copy(alpha = 0.65f)
        )
    }
}
