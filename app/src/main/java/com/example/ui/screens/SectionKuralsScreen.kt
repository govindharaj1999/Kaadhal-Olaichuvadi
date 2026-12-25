package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.TranslationFailureReason
import com.example.data.TranslationStatus
import com.example.ui.BatchTranslationState
import com.example.ui.components.OpenKuralListItem
import com.example.ui.components.palmLeafScrollGrain
import com.example.ui.components.sectionIcon
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.sectionLocalizedChapterSummary
import com.example.ui.i18n.sectionLocalizedSubtitle
import com.example.ui.i18n.sectionLocalizedTitle
import com.example.ui.i18n.serifFontFamilyFor
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionKuralsScreen(
    section: KuralSection,
    kurals: List<KuralEntity>,
    onBack: () -> Unit,
    onOpenKural: (Int) -> Unit,
    onToggleFavourite: (KuralEntity) -> Unit,
    onShareImage: (KuralEntity) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    selectedLanguage: AppLanguage = AppLanguage.TAMIL,
    translationStatusFor: (KuralEntity) -> TranslationStatus = { TranslationStatus.OriginalTamil },
    batchTranslationState: BatchTranslationState = BatchTranslationState.Idle,
    onTranslateBatch: ((List<KuralEntity>) -> Unit)? = null
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .palmLeafScrollGrain(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = sectionLocalizedTitle(section, selectedLanguage),
                        fontFamily = serifFontFamilyFor(selectedLanguage),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("section_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = uiStrings.actionBack
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            item(key = "section_header", contentType = "section_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Icon(
                                imageVector = sectionIcon(section),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = sectionLocalizedTitle(section, selectedLanguage),
                                fontFamily = serifFontFamilyFor(selectedLanguage),
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = sectionLocalizedSubtitle(section, selectedLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${uiStrings.chapterLabel}: ${sectionLocalizedChapterSummary(section, selectedLanguage)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (selectedLanguage != AppLanguage.TAMIL && kurals.isNotEmpty() && onTranslateBatch != null) {
                        val missingCount = kurals.count { translationStatusFor(it) is TranslationStatus.NotAvailable }
                        if (missingCount > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            when (batchTranslationState) {
                                is BatchTranslationState.Translating -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = uiStrings.translatingLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                is BatchTranslationState.Error -> {
                                    val msg = when (batchTranslationState.reason) {
                                        TranslationFailureReason.OFFLINE -> uiStrings.translationErrorOffline
                                        TranslationFailureReason.TIMEOUT -> uiStrings.translationErrorTimeout
                                        else -> uiStrings.translationErrorGeneric
                                    }
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(
                                        onClick = { onTranslateBatch(kurals) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("section_translate_batch_button")
                                    ) {
                                        Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = uiStrings.translationRetryAction)
                                    }
                                }
                                else -> {
                                    val batchSize = missingCount.coerceAtMost(5)
                                    Button(
                                        onClick = { onTranslateBatch(kurals) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("section_translate_batch_button")
                                    ) {
                                        Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = String.format(uiStrings.translateNextBatchAction, batchSize))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(thickness = 1.dp, color = olaColors.hairline)
                }
            }

            if (isLoading && kurals.isEmpty()) {
                item(key = "section_loading", contentType = "loading") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp)
                            .testTag("section_loading_state"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = uiStrings.searchLoading,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (kurals.isEmpty()) {
                item(key = "section_empty", contentType = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp)
                            .testTag("section_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiStrings.searchNoResults,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(
                    items = kurals,
                    key = { it.uid },
                    contentType = { "kural_item" }
                ) { kural ->
                    OpenKuralListItem(
                        kural = kural,
                        onReadClick = { onOpenKural(kural.kuralNumber) },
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
