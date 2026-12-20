package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.ui.components.AuthenticSealPill
import com.example.ui.components.CollectionSelectorBar
import com.example.ui.components.palmLeafScrollGrain
import com.example.ui.components.sectionIcon
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

@Composable
fun HomeScreen(
    activeCollection: KuralCollection,
    collectionCounts: Map<String, Int>,
    dailyKural: KuralEntity?,
    sectionCounts: Map<String, Int>,
    onSelectCollection: (KuralCollection) -> Unit,
    onOpenSection: (KuralSection) -> Unit,
    onOpenKural: (KuralCollection, Int) -> Unit,
    onToggleFavourite: (KuralEntity) -> Unit,
    onShareDailyImage: (KuralEntity) -> Unit,
    modifier: Modifier = Modifier,
    isLoadingDaily: Boolean = false,
    onOpenSettings: () -> Unit = {}
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .palmLeafScrollGrain()
    ) {
        val columns = if (maxWidth >= 680.dp) 4 else 2
        val olaColors = LocalOlaichuvadiColors.current
        val activeSections = remember(activeCollection) {
            KuralSection.sectionsFor(activeCollection)
        }
        val rows = remember(activeSections, columns) {
            activeSections.chunked(columns)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "hero", contentType = "hero") {
                ModernEditorialHeroHeader(
                    activeCollection = activeCollection,
                    onOpenSettings = onOpenSettings
                )
            }

            // Two Completely Separate Collections Switcher (Original Love Collection vs Thiruvalluvar Classical)
            item(key = "collections", contentType = "collections") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_collections_heading),
                        fontFamily = TamilSerifFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    CollectionSelectorBar(
                        activeCollection = activeCollection,
                        collectionCounts = collectionCounts,
                        onSelectCollection = onSelectCollection
                    )
                }
            }

            if (dailyKural != null) {
                item(key = "daily_kural", contentType = "daily_kural") {
                    OpenDailyKuralSection(
                        kural = dailyKural,
                        onOpenKural = { onOpenKural(dailyKural.collection, dailyKural.kuralNumber) },
                        onToggleFavourite = { onToggleFavourite(dailyKural) },
                        onShareImage = { onShareDailyImage(dailyKural) }
                    )
                }
            } else if (isLoadingDaily) {
                item(key = "daily_kural_loading", contentType = "daily_kural_loading") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                            .testTag("home_daily_loading"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.search_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "sections_header", contentType = "sections_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = if (activeCollection == KuralCollection.ORIGINAL_KAADHAL) {
                            stringResource(R.string.label_sections_title)
                        } else {
                            stringResource(R.string.label_classic_sections_title)
                        },
                        fontFamily = TamilSerifFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (activeCollection == KuralCollection.ORIGINAL_KAADHAL) {
                            stringResource(R.string.label_sections_subtitle)
                        } else {
                            stringResource(R.string.label_classic_sections_subtitle)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(
                count = rows.size,
                key = { rowIndex -> "section_row_${activeCollection.id}_${rows[rowIndex].first().id}" },
                contentType = { "section_row" }
            ) { rowIndex ->
                val rowSections = rows[rowIndex]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        rowSections.forEach { section ->
                            OpenSectionEntry(
                                section = section,
                                kuralCount = sectionCounts[section.id] ?: 0,
                                onClick = { onOpenSection(section) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowSections.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = olaColors.hairline.copy(alpha = 0.55f)
                    )
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ModernEditorialHeroHeader(
    activeCollection: KuralCollection,
    onOpenSettings: () -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(226.dp)
            .testTag("home_hero_card")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_palm_hero),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x55221208),
                        0.55f to Color(0x9926140A),
                        0.88f to bgColor.copy(alpha = 0.92f),
                        1.0f to bgColor
                    )
                )
        )

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 12.dp)
                .testTag("home_settings_button")
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0x8826140A)
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.nav_settings),
                    tint = Color.White,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = activeCollection.tamilTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OpenDailyKuralSection(
    kural: KuralEntity,
    onOpenKural: () -> Unit,
    onToggleFavourite: () -> Unit,
    onShareImage: () -> Unit
) {
    val section = KuralSection.fromId(kural.sectionId)
    val olaColors = LocalOlaichuvadiColors.current
    val sealText = if (kural.collection == KuralCollection.ORIGINAL_KAADHAL) {
        stringResource(R.string.collection_original_badge)
    } else {
        stringResource(R.string.collection_thiruvalluvar_badge)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenKural)
            .padding(horizontal = 20.dp)
            .testTag("daily_kural_card")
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
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.label_daily_kural),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            AuthenticSealPill(text = sealText)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "${stringResource(R.string.label_kural_number_prefix)}: ${kural.kuralNumber}  •  ${section.tamilTitle}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(modifier = Modifier.height(10.dp))

        HorizontalDivider(thickness = 1.dp, color = olaColors.hairline)

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "${kural.line1}\n${kural.line2}",
            fontFamily = TamilSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 30.sp,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "${stringResource(R.string.label_meaning_heading)}: ${kural.meaning}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFavourite,
                    modifier = Modifier.testTag("daily_fav_button")
                ) {
                    Icon(
                        imageVector = if (kural.isFavourite) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Filled.FavoriteBorder
                        },
                        contentDescription = stringResource(R.string.action_add_favourite),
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
                    modifier = Modifier.testTag("daily_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.action_share_image),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Button(
                onClick = onOpenKural,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("daily_read_button")
            ) {
                Text(
                    text = stringResource(R.string.action_read_full),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(thickness = 1.dp, color = olaColors.hairline)
    }
}

@Composable
private fun OpenSectionEntry(
    section: KuralSection,
    kuralCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag("section_card_${section.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = sectionIcon(section),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(9.dp)
                        .size(20.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = "$kuralCount குறள்",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = section.tamilTitle,
            fontFamily = TamilSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = section.poeticSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
