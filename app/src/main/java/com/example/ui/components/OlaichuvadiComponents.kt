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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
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

@Composable
fun CollectionPortraitBackdrop(
    collection: KuralCollection,
    modifier: Modifier = Modifier
) {
    val portraitRes = when (collection) {
        KuralCollection.ORIGINAL_KAADHAL -> R.drawable.permanent_love_portrait
        KuralCollection.THIRUVALLUVAR -> R.drawable.img_thiruvalluvar_portrait
    }
    val portraitBitmap = ImageBitmap.imageResource(id = portraitRes)
    val bgColor = MaterialTheme.colorScheme.background
    val olaColors = LocalOlaichuvadiColors.current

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
                        alpha = 0.44f,
                        blendMode = BlendMode.Multiply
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KuralCollection.entries.forEach { collection ->
            val selected = activeCollection == collection
            val count = collectionCounts[collection.id] ?: 0
            val portraitRes = when (collection) {
                KuralCollection.ORIGINAL_KAADHAL -> R.drawable.permanent_love_portrait
                KuralCollection.THIRUVALLUVAR -> R.drawable.img_thiruvalluvar_portrait
            }
            val portraitDesc = when (collection) {
                KuralCollection.ORIGINAL_KAADHAL -> stringResource(R.string.cd_permanent_portrait)
                KuralCollection.THIRUVALLUVAR -> stringResource(R.string.cd_thiruvalluvar_portrait)
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectCollection(collection) }
                    .testTag("collection_tab_${collection.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = portraitRes),
                        contentDescription = portraitDesc,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = collection.tamilTitle,
                            fontFamily = TamilSerifFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.collection_count_badge, count),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                olaColors.authenticSealText
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.SemiBold
                        )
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
    modifier: Modifier = Modifier
) {
    val section = remember(kural.sectionId) { KuralSection.fromId(kural.sectionId) }
    val olaColors = LocalOlaichuvadiColors.current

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
                        text = "${stringResource(R.string.label_kural_number_prefix)} ${kural.kuralNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = section.tamilTitle,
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
                            stringResource(R.string.action_remove_favourite)
                        } else {
                            stringResource(R.string.action_add_favourite)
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
                        contentDescription = stringResource(R.string.action_share_image),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "${kural.line1}\n${kural.line2}",
            fontFamily = TamilSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            lineHeight = 27.sp,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = kural.meaning,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.label_chapter_prefix)}: ${kural.chapterName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.action_read_full),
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
