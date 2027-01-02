package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.TranslationStatus
import com.example.ui.components.AuthenticSealPill
import com.example.ui.components.CollectionSelectorBar
import com.example.ui.components.palmLeafScrollGrain
import com.example.ui.components.sectionIcon
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.collectionLocalizedBadge
import com.example.ui.i18n.collectionLocalizedTitle
import com.example.ui.i18n.sansFontFamilyFor
import com.example.ui.i18n.sectionLocalizedSubtitle
import com.example.ui.i18n.sectionLocalizedTitle
import com.example.ui.i18n.serifFontFamilyFor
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
    onOpenSettings: () -> Unit = {},
    onOpenWebsite: () -> Unit = {},
    onOpenAiChat: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenKidsStories: () -> Unit = {},
    
    selectedLanguage: AppLanguage = AppLanguage.TAMIL,
    dailyTranslationStatus: TranslationStatus = TranslationStatus.OriginalTamil
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        olaColors.screenGradientTop,
                        olaColors.screenGradientMid,
                        olaColors.screenGradientBottom
                    )
                )
            )
            .palmLeafScrollGrain()
    ) {
        val columns = if (maxWidth >= 680.dp) 4 else 2
        val activeSections = remember(activeCollection) {
            KuralSection.sectionsFor(activeCollection)
        }
        val rows = remember(activeSections, columns) {
            activeSections.chunked(columns)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "hero", contentType = "hero") {
                ModernEditorialHeroHeader(
                    activeCollection = activeCollection,
                    onOpenSettings = onOpenSettings,
                    onOpenAiChat = onOpenAiChat
                )
            }

            // Two Completely Separate Collections Switcher (Original Love Collection vs Thiruvalluvar Classical)
            item(key = "collections", contentType = "collections") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrnamentalSectionHeading(
                        title = uiStrings.collectionsHeading,
                        accentStart = olaColors.magenta,
                        accentEnd = olaColors.goldLeaf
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
                        onShareImage = { onShareDailyImage(dailyKural) },
                        selectedLanguage = selectedLanguage,
                        translationStatus = dailyTranslationStatus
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
                            color = olaColors.magenta,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = uiStrings.searchLoading,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Prominent Official Website WebView entry on Home Screen (no login required)
            item(key = "read_online_website", contentType = "read_online_website") {
                ReadOnlineWebsiteCard(
                    onOpenWebsite = onOpenWebsite,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }

            // Warm Ask AI Companion entry point on Home Screen (plus top-right hero AI pill above the fold)
            item(key = "ask_ai_chat", contentType = "ask_ai_chat") {
                AskAiBannerCard(
                    onOpenAiChat = onOpenAiChat,
                    selectedLanguage = selectedLanguage,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
item(key = "kids_stories_entry", contentType = "kids_stories_entry") {
    Button(
        onClick = onOpenKidsStories,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF4A2545),
            contentColor = Color(0xFFF3D982)
        ),
        border = BorderStroke(1.dp, Color(0xFFD4AF37))
    ) {
        Text(
            text = "📚 சிறுவர் நீதிக் கதைகள் (1-5 ஆம் வகுப்பு)",
            fontFamily = TamilSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.padding(vertical = 6.dp)
        )
    }
}

            // Tamil Daily Calendar & Birthday Wishes entry point
            item(key = "tamil_calendar_entry", contentType = "tamil_calendar_entry") {
                TamilCalendarBannerCard(
                    onOpenCalendar = onOpenCalendar,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }

            item(key = "sections_header", contentType = "sections_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OrnamentalSectionHeading(
                        title = if (activeCollection == KuralCollection.ORIGINAL_KAADHAL) {
                            uiStrings.sectionsTitleOriginal
                        } else {
                            uiStrings.sectionsTitleClassic
                        },
                        accentStart = if (activeCollection == KuralCollection.ORIGINAL_KAADHAL) {
                            olaColors.magenta
                        } else {
                            olaColors.royalBlue
                        },
                        accentEnd = olaColors.emerald
                    )
                    Text(
                        text = if (activeCollection == KuralCollection.ORIGINAL_KAADHAL) {
                            uiStrings.sectionsSubtitleOriginal
                        } else {
                            uiStrings.sectionsSubtitleClassic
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowSections.forEachIndexed { colIndex, section ->
                        val colorIndex = rowIndex * columns + colIndex
                        OpenSectionEntry(
                            section = section,
                            kuralCount = sectionCounts[section.id] ?: 0,
                            paletteIndex = colorIndex,
                            onClick = { onOpenSection(section) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowSections.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun OrnamentalSectionHeading(
    title: String,
    accentStart: Color,
    accentEnd: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(accentStart, accentEnd)))
        )
        Text(
            text = title,
            fontFamily = TamilSerifFontFamily,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Canvas(modifier = Modifier.size(12.dp)) {
            drawCircle(color = accentEnd.copy(alpha = 0.85f), radius = size.minDimension * 0.28f)
            drawCircle(color = accentStart.copy(alpha = 0.45f), radius = size.minDimension * 0.46f)
        }
    }
}

@Composable
private fun ModernEditorialHeroHeader(
    activeCollection: KuralCollection,
    onOpenSettings: () -> Unit,
    onOpenAiChat: () -> Unit
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    val appLanguage = LocalAppLanguage.current
    val heroShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    val badgeGradient = if (activeCollection == KuralCollection.ORIGINAL_KAADHAL) {
        Brush.horizontalGradient(listOf(Color(0xFFC2185B), Color(0xFF7B1FA2), Color(0xFFEC407A)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF1A36A8), Color(0xFF0A8754)))
    }

    Surface(
        shape = heroShape,
        shadowElevation = 10.dp,
        color = Color(0xFF1A0933),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    olaColors.goldBright.copy(alpha = 0.25f),
                    olaColors.goldBright.copy(alpha = 0.75f),
                    olaColors.rosePink.copy(alpha = 0.55f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(206.dp)
            .testTag("home_hero_card")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_colorful_hero_palm_1798122377871),
                contentDescription = uiStrings.cdHeroBanner,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x44190838),
                            0.42f to Color(0x552E0D57),
                            0.74f to Color(0xB8200B42),
                            1.0f to Color(0xEA16072D)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0x991E0B42),
                            0.55f to Color(0x336A1B9A),
                            1.0f to Color.Transparent
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = onOpenAiChat,
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC280E4D),
                    border = BorderStroke(1.dp, olaColors.goldBright.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_hero_ai_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = aiChatStringsFor(appLanguage).title,
                            tint = Color(0xFFFFE082),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AI",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFF3CC)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0x99280E4D),
                        border = BorderStroke(1.dp, olaColors.goldBright.copy(alpha = 0.75f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = uiStrings.settingsTitle,
                            tint = Color(0xFFFFF3CC),
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color(0x99F7C948)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(badgeGradient)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFFE082),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = collectionLocalizedTitle(activeCollection, uiStrings),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = uiStrings.appName,
                    style = TextStyle(
                        fontFamily = serifFontFamilyFor(appLanguage),
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        lineHeight = 34.sp,
                        color = Color(0xFFFFF8EC),
                        shadow = Shadow(
                            color = Color(0xB8F7C948),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 14f
                        )
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = uiStrings.appSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFF3DCF8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OpenDailyKuralSection(
    kural: KuralEntity,
    onOpenKural: () -> Unit,
    onToggleFavourite: () -> Unit,
    onShareImage: () -> Unit,
    selectedLanguage: AppLanguage = AppLanguage.TAMIL,
    translationStatus: TranslationStatus = TranslationStatus.OriginalTamil
) {
    val section = KuralSection.fromId(kural.sectionId)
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
    val meaningLabel = uiStrings.meaningLabel
    val sealText = collectionLocalizedBadge(kural.collection, uiStrings)
    val palmGradient = Brush.verticalGradient(
        colors = listOf(
            olaColors.dailyPalmTop,
            olaColors.dailyPalmMid,
            olaColors.dailyPalmBottom
        )
    )
    val actionGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFF2541B2), Color(0xFF6A1B9A), Color(0xFFC2185B))
    )

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        shadowElevation = 9.dp,
        border = BorderStroke(
            width = 1.8.dp,
            brush = Brush.linearGradient(
                listOf(
                    olaColors.goldBright,
                    Color(0xFFD4A017),
                    olaColors.magenta.copy(alpha = 0.72f),
                    olaColors.goldBright
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palmGradient)
            .clickable(onClick = onOpenKural)
            .testTag("daily_kural_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle golden palm-leaf lines & ornamental floral corner dots
            Canvas(modifier = Modifier.matchParentSize()) {
                val fiberColor = if (olaColors.isDark) Color(0x1CF7C948) else Color(0x1FB8860B)
                val step = 20.dp.toPx()
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = fiberColor,
                        start = Offset(12.dp.toPx(), y),
                        end = Offset(size.width - 12.dp.toPx(), y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += step
                }
                val dotColor = olaColors.goldLeaf.copy(alpha = 0.65f)
                val roseDot = olaColors.magenta.copy(alpha = 0.48f)
                val inset = 10.dp.toPx()
                val corners = listOf(
                    Offset(inset, inset),
                    Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset)
                )
                corners.forEach { c ->
                    drawCircle(color = dotColor, radius = 3.2.dp.toPx(), center = c)
                    drawCircle(color = roseDot, radius = 1.5.dp.toPx(), center = c)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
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
                            color = Color(0x38D4A017),
                            border = BorderStroke(1.dp, olaColors.goldLeaf.copy(alpha = 0.7f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = if (olaColors.isDark) olaColors.goldBright else Color(0xFF9C6804),
                                modifier = Modifier
                                    .padding(5.dp)
                                    .size(15.dp)
                            )
                        }
                        Text(
                            text = uiStrings.dailyKuralLabel,
                            fontFamily = serifFontFamilyFor(selectedLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            color = olaColors.dailyPalmInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    AuthenticSealPill(text = sealText)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${uiStrings.kuralNumberPrefix}: ${kural.kuralNumber}  •  ${sectionLocalizedTitle(section, selectedLanguage, availableEntry)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (olaColors.isDark) olaColors.rosePink else Color(0xFF8C1D50)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Golden ornamental divider bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    olaColors.goldLeaf.copy(alpha = 0.85f),
                                    olaColors.magenta.copy(alpha = 0.55f),
                                    olaColors.goldLeaf.copy(alpha = 0.85f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (translationStatus is TranslationStatus.NotAvailable) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .testTag("daily_translation_unavailable_badge")
                    ) {
                        Text(
                            text = "${translationStatus.language.englishName}: ${uiStrings.translationUnavailableShort}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = "$displayLine1\n$displayLine2",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = verseFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.5.sp,
                        lineHeight = 28.sp,
                        color = olaColors.dailyPalmInk,
                        textDirection = textDirection
                    ),
                    textAlign = textAlign,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_kural_verse")
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "$meaningLabel: $displayMeaning",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = bodyFont,
                        textDirection = textDirection
                    ),
                    textAlign = textAlign,
                    color = olaColors.dailyPalmSubInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_kural_meaning")
                )

                Spacer(modifier = Modifier.height(10.dp))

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
                                contentDescription = uiStrings.actionAddFavourite,
                                tint = if (kural.isFavourite) {
                                    Color(0xFFD81B60)
                                } else {
                                    olaColors.dailyPalmSubInk
                                },
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        IconButton(
                            onClick = onShareImage,
                            modifier = Modifier.testTag("daily_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = uiStrings.actionShareImage,
                                tint = olaColors.dailyPalmSubInk,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onOpenKural,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.testTag("daily_read_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(actionGradient)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = uiStrings.actionReadFull,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class SectionPalette(
    val accent: Color,
    val lightBg: Color,
    val darkBg: Color
)

@Composable
private fun OpenSectionEntry(
    section: KuralSection,
    kuralCount: Int,
    paletteIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    val appLanguage = LocalAppLanguage.current
    val palettes = listOf(
        SectionPalette(Color(0xFFC2185B), Color(0xFFFCE4EC), Color(0xFF3C1232)), // Magenta / Rose
        SectionPalette(Color(0xFF2541B2), Color(0xFFE3ECFF), Color(0xFF13224A)), // Royal Blue
        SectionPalette(Color(0xFF0A8754), Color(0xFFD7F5E8), Color(0xFF0D352B)), // Emerald Green
        SectionPalette(Color(0xFF6A1B9A), Color(0xFFF1E3FA), Color(0xFF2E124A)), // Deep Purple
        SectionPalette(Color(0xFFB87907), Color(0xFFFFF3D1), Color(0xFF3D2A0D)), // Burnished Gold
        SectionPalette(Color(0xFFD81B60), Color(0xFFFDE3EE), Color(0xFF421231))  // Pink
    )
    val palette = palettes[paletteIndex % palettes.size]
    val cardBg = if (olaColors.isDark) {
        Brush.linearGradient(listOf(palette.darkBg, Color(0xFF201038)))
    } else {
        Brush.linearGradient(listOf(palette.lightBg, Color.White))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        shadowElevation = if (olaColors.isDark) 4.dp else 2.dp,
        border = BorderStroke(
            width = 1.1.dp,
            color = palette.accent.copy(alpha = if (olaColors.isDark) 0.55f else 0.30f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .clickable(onClick = onClick)
            .testTag("section_card_${section.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.accent.copy(alpha = if (olaColors.isDark) 0.28f else 0.14f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = sectionIcon(section),
                        contentDescription = null,
                        tint = if (olaColors.isDark) Color(0xFFFFF3E0) else palette.accent,
                        modifier = Modifier
                            .padding(9.dp)
                            .size(20.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.accent.copy(alpha = if (olaColors.isDark) 0.35f else 0.12f)
                ) {
                    Text(
                        text = String.format(uiStrings.kuralCountShortFormat, kuralCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (olaColors.isDark) Color(0xFFFFF3CC) else palette.accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = sectionLocalizedTitle(section, appLanguage),
                fontFamily = serifFontFamilyFor(appLanguage),
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = sectionLocalizedSubtitle(section, appLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReadOnlineWebsiteCard(
    onOpenWebsite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    val appLanguage = LocalAppLanguage.current
    Surface(
        onClick = onOpenWebsite,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    olaColors.goldBright.copy(alpha = 0.85f),
                    olaColors.rosePink.copy(alpha = 0.65f),
                    olaColors.emerald.copy(alpha = 0.75f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF1E3A8A),
                        Color(0xFF4A148C),
                        Color(0xFF0A7D50)
                    )
                )
            )
            .testTag("home_read_online_card")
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
                color = Color(0x33FFFFFF),
                border = BorderStroke(1.dp, olaColors.goldBright.copy(alpha = 0.8f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = Color(0xFFFFE082),
                    modifier = Modifier
                        .padding(9.dp)
                        .size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = uiStrings.readOnlineTitle,
                    fontFamily = serifFontFamilyFor(appLanguage),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = uiStrings.readOnlineSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFE8DAF9),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = olaColors.goldBright
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = uiStrings.readOnlineCta,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF281203)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF281203),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AskAiBannerCard(
    onOpenAiChat: () -> Unit,
    selectedLanguage: AppLanguage,
    modifier: Modifier = Modifier
) {
    val olaColors = LocalOlaichuvadiColors.current
    val aiText = remember(selectedLanguage) { aiChatStringsFor(selectedLanguage) }
    Surface(
        onClick = onOpenAiChat,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    olaColors.goldBright.copy(alpha = 0.85f),
                    olaColors.magenta.copy(alpha = 0.7f),
                    olaColors.goldLeaf.copy(alpha = 0.75f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF7B1045),
                        Color(0xFF4A148C),
                        Color(0xFF8C5308)
                    )
                )
            )
            .testTag("home_ask_ai_card")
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
                color = Color(0x33FFFFFF),
                border = BorderStroke(1.dp, olaColors.goldBright.copy(alpha = 0.8f))
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFFFE082),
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
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = aiText.homeCardSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFF6E6F9),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = olaColors.goldBright
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = aiText.homeCardCta,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF281203)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF281203),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TamilCalendarBannerCard(
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpenCalendar,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.75f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF4A0E1B), Color(0xFF6B1829))
                )
            )
            .testTag("home_calendar_birthday_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFD4AF37).copy(alpha = 0.2f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = Color(0xFFF3D982),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_calendar_card_title),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color(0xFFF3D982),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.home_calendar_card_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFF5DF).copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color(0xFFF3D982),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
