package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.KuralAiTranslator
import com.example.data.KuralCollection
import com.example.data.TargetProgressUi
import com.example.data.TranslationJobStatus
import com.example.data.TranslationManagerUiState
import com.example.ui.components.palmLeafScrollGrain
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.serifFontFamilyFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTranslationManagerScreen(
    uiState: TranslationManagerUiState,
    onBack: () -> Unit,
    onSelectCollection: (KuralCollection) -> Unit,
    onSync: () -> Unit,
    onUpdateBudget: (maxVersesPerRun: Int, dailyLimit: Int) -> Unit,
    onConfirmStart: (AppLanguage, KuralCollection) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onClearFailures: (AppLanguage, KuralCollection) -> Unit,
    onExportZip: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val appLanguage = LocalAppLanguage.current
    var pendingConfirmationTarget by remember { mutableStateOf<TargetProgressUi?>(null) }
    var maxPerRunText by remember(uiState.budgetConfig.maxVersesPerRun) {
        mutableStateOf(uiState.budgetConfig.maxVersesPerRun.toString())
    }
    var dailyLimitText by remember(uiState.budgetConfig.dailyLimit) {
        mutableStateOf(uiState.budgetConfig.dailyLimit.toString())
    }
    val filteredTargets = remember(uiState.targets, uiState.selectedCollection) {
        uiState.targets.filter { it.collection == uiState.selectedCollection }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .palmLeafScrollGrain()
            .testTag("admin_translation_manager_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Translation Manager",
                            fontFamily = serifFontFamilyFor(appLanguage),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Firebase AI Logic · Owner Only",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("translation_manager_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSync,
                        modifier = Modifier.testTag("translation_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh translation counts",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 760.dp)
                .testTag("translation_manager_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "honesty_banner") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Uses existing Firebase AI Logic (no GEMINI_API_KEY). " +
                                "Batches run only after explicit confirmation, in ${KuralAiTranslator.MAX_BATCH_SIZE}-verse chunks. " +
                                "All AI-generated entries are kept flagged needsReview = true.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            item(key = "overview_card") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Overall Progress (8 Languages)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${uiState.totalCompletedAllTargets} / ${uiState.totalExpectedAllTargets}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                if (uiState.totalExpectedAllTargets > 0) {
                                    (uiState.totalCompletedAllTargets.toFloat() / uiState.totalExpectedAllTargets.toFloat())
                                        .coerceIn(0f, 1f)
                                } else 0f
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Today (IST): ${uiState.versesGeneratedToday} / ${uiState.budgetConfig.dailyLimit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Remaining: ${uiState.remainingDailyQuota}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            item(key = "budget_card") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Safety & Budget Controls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = maxPerRunText,
                                onValueChange = { value -> maxPerRunText = value.filter { it.isDigit() } },
                                label = { Text("Max per run") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("translation_max_per_run_input")
                            )
                            OutlinedTextField(
                                value = dailyLimitText,
                                onValueChange = { value -> dailyLimitText = value.filter { it.isDigit() } },
                                label = { Text("Daily limit") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("translation_daily_limit_input")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Batch: 5 · Pacing: ${uiState.budgetConfig.pacingDelayMs / 1000}s · Stop on ${uiState.budgetConfig.maxConsecutiveQuotaErrors}x quota",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val maxRun = maxPerRunText.toIntOrNull()
                                        ?: uiState.budgetConfig.maxVersesPerRun
                                    val daily = dailyLimitText.toIntOrNull()
                                        ?: uiState.budgetConfig.dailyLimit
                                    onUpdateBudget(maxRun, daily)
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("translation_save_budget_button")
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }

            if (uiState.isRunning || uiState.statusMessage.isNotBlank()) {
                item(key = "run_controls_card") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.isRunning && uiState.activeLanguage != null) {
                                Text(
                                    text = "Active: ${uiState.activeLanguage.englishName} (${uiState.activeCollection?.id.orEmpty()}) · Saved ${uiState.runGeneratedCount} · Failed ${uiState.runFailedCount}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (uiState.statusMessage.isNotBlank()) {
                                Text(
                                    text = uiState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("translation_status_message")
                                )
                            }
                            if (uiState.isRunning) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!uiState.isPaused) {
                                        OutlinedButton(
                                            onClick = onPause,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("translation_pause_button")
                                        ) {
                                            Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Pause")
                                        }
                                    } else {
                                        Button(
                                            onClick = onResume,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("translation_resume_button")
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Resume")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onCancel,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("translation_cancel_button")
                                    ) {
                                        Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "collection_toggle") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedCollection == KuralCollection.THIRUVALLUVAR,
                        onClick = { onSelectCollection(KuralCollection.THIRUVALLUVAR) },
                        label = {
                            Text(
                                "Classical Thirukkural",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("translation_col_classical")
                    )
                    FilterChip(
                        selected = uiState.selectedCollection == KuralCollection.ORIGINAL_KAADHAL,
                        onClick = { onSelectCollection(KuralCollection.ORIGINAL_KAADHAL) },
                        label = {
                            Text(
                                "Original Kaadhal",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("translation_col_original")
                    )
                }
            }

            items(
                items = filteredTargets,
                key = { "${it.language.code}_${it.collection.id}" }
            ) { target ->
                TranslationTargetCard(
                    target = target,
                    maxVersesPerRun = uiState.budgetConfig.maxVersesPerRun,
                    isBusy = uiState.isRunning,
                    onRequestStart = { pendingConfirmationTarget = target },
                    onClearFailures = { onClearFailures(target.language, target.collection) }
                )
            }

            item(key = "export_card") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Export Complete JSON Bundle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Packages all 16 files under translations/<lang>/{thirukkural_1330.json, original_kaadhal_1330.json} compatible with scripts/validate_translations.py.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.lastExportSummary.isNotBlank()) {
                            Text(
                                text = uiState.lastExportSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.testTag("translation_export_summary")
                            )
                        }
                        Button(
                            onClick = onExportZip,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("translation_export_zip_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export & Share 16 JSON Files (ZIP)")
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    pendingConfirmationTarget?.let { target ->
        val plannedCount = minOf(
            uiState.budgetConfig.maxVersesPerRun,
            uiState.remainingDailyQuota,
            target.pendingCount
        ).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { pendingConfirmationTarget = null },
            modifier = Modifier.testTag("translation_confirm_dialog"),
            title = {
                Text("Confirm Translation Run")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Language: ${target.language.englishName} (${target.language.nativeName}, ${target.language.code})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Collection: ${if (target.collection == KuralCollection.THIRUVALLUVAR) "Classical Thirukkural" else "Original Kaadhal Thirukkural"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Resume cursor: Kural #${target.nextCursorId} · Planned: $plannedCount verse(s) in ${KuralAiTranslator.MAX_BATCH_SIZE}-verse batches",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Remaining daily quota: ${uiState.remainingDailyQuota} / ${uiState.budgetConfig.dailyLimit}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "AI output will be saved with needsReview = true and firebase_ai_gemini provenance. Existing valid translations will never be overwritten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirmationTarget = null
                        onConfirmStart(target.language, target.collection)
                    },
                    enabled = plannedCount > 0,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("translation_confirm_start_button")
                ) {
                    Text("Confirm & Start")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingConfirmationTarget = null },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("translation_confirm_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TranslationTargetCard(
    target: TargetProgressUi,
    maxVersesPerRun: Int,
    isBusy: Boolean,
    onRequestStart: () -> Unit,
    onClearFailures: () -> Unit
) {
    val startLabel = if (target.completedCount == 0 && maxVersesPerRun <= 10) {
        "Run $maxVersesPerRun-Verse Pilot"
    } else if (target.completedCount >= target.expectedCount) {
        "Completed"
    } else {
        "Resume Next $maxVersesPerRun"
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("translation_card_${target.language.code}_${target.collection.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "${target.language.englishName} (${target.language.code})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = target.language.nativeName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusBadge(status = target.status)
            }

            LinearProgressIndicator(
                progress = { target.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CountChip(label = "Done", value = target.completedCount)
                CountChip(label = "Pending", value = target.pendingCount)
                CountChip(label = "Failed", value = target.failedCount)
                CountChip(label = "Review", value = target.reviewRequiredCount)
            }

            if (target.lastErrorSummary.isNotBlank()) {
                Text(
                    text = target.lastErrorSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRequestStart,
                    enabled = !isBusy && target.pendingCount > 0,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .semantics { contentDescription = "Start translation for ${target.language.englishName}" }
                        .testTag("translation_start_${target.language.code}_${target.collection.id}")
                ) {
                    Text(startLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (target.failedCount > 0) {
                    OutlinedButton(
                        onClick = onClearFailures,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("translation_clear_failures_${target.language.code}_${target.collection.id}")
                    ) {
                        Text("Clear Failed")
                    }
                }
            }
        }
    }
}

@Composable
private fun CountChip(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatusBadge(status: TranslationJobStatus) {
    val containerColor = when (status) {
        TranslationJobStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer
        TranslationJobStatus.RUNNING -> MaterialTheme.colorScheme.primaryContainer
        TranslationJobStatus.STOPPED_QUOTA,
        TranslationJobStatus.ERROR -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when (status) {
        TranslationJobStatus.COMPLETED -> MaterialTheme.colorScheme.onSecondaryContainer
        TranslationJobStatus.RUNNING -> MaterialTheme.colorScheme.onPrimaryContainer
        TranslationJobStatus.STOPPED_QUOTA,
        TranslationJobStatus.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Text(
            text = status.name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
