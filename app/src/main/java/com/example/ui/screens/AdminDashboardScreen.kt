package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.analytics.ActivityFilterState
import com.example.analytics.AdminAccessState
import com.example.analytics.AdminAnalyticsStats
import com.aistudio.kaadhalolai.tvmkqz.AdminLiveControlsSection
import com.aistudio.kaadhalolai.tvmkqz.AppLiveConfig
import com.example.ui.components.AdminSignatureSettingsCard
import com.example.analytics.DailyUsagePoint
import com.example.analytics.InstallChannel
import com.example.analytics.OwnerReleaseMetadata
import com.example.ui.AdminDashboardDataState
import com.example.ui.AdminDashboardUiState
import com.example.ui.OwnerReleaseUiState
import com.example.ui.components.palmLeafScrollGrain
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.serifFontFamilyFor
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    uiState: AdminDashboardUiState,
    onBack: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    onRefreshOwnerRelease: () -> Unit = {},
    onDownloadOwnerApk: (OwnerReleaseMetadata) -> Unit = {},
    onOpenDownloadedApk: () -> Unit = {},
    onSaveDownloadedApk: (String) -> Unit = {},
    onRefreshActivity: () -> Unit = {},
    onUpdateActivityFilter: ((ActivityFilterState) -> ActivityFilterState) -> Unit = {},
    onResetActivityFilter: () -> Unit = {},
    onSaveRetentionPolicy: (Int, Boolean) -> Unit = { _, _ -> },
    ownerActionMessage: String? = null,
    announcements: List<String> = emptyList(),
    onOpenTranslationManager: (() -> Unit)? = null,
    onSaveSignatureText: (String) -> Unit = {},
    onPickSignatureImage: () -> Unit = {},
    onRemoveSignatureImage: () -> Unit = {},
    onClearAllSignature: () -> Unit = {},
    signatureStatusMessage: String? = null,
    liveConfig: AppLiveConfig = AppLiveConfig()
) {
    when (val access = uiState.accessState) {
        is AdminAccessState.Unauthorized -> {
            // Non-admin users see ZERO admin dashboard data, analytics, owner APK install UI, or admin controls.
            // Instead show honest Kaadhal Thirukkural info and ONLY real announcements if provided.
            BackHandler(onBack = onBack)
            NonAdminInfoView(
                announcements = announcements.filter { it.isNotBlank() },
                onBack = onBack,
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
        }

        is AdminAccessState.SignedOut -> {
            // Unauthenticated users see ZERO admin details, metrics, project info, or install UI.
            // Only a minimal neutral Google Sign-In trigger is kept so the verified Owner can sign in.
            BackHandler(onBack = onBack)
            AdminSignedOutView(
                isSigningIn = uiState.isSigningIn,
                errorMessage = uiState.authErrorMessage,
                onBack = onBack,
                onGoogleSignIn = onGoogleSignIn,
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
        }

        is AdminAccessState.Authorized -> {
            val uiStrings = LocalAppUiStrings.current
                        var showGvAlbum by remember { mutableStateOf(false) }
            if (showGvAlbum) {
                BackHandler { showGvAlbum = false }
                GvAlbumScreen(
                    onBack = { showGvAlbum = false },
                    modifier = modifier
                )
                return
            }
            
            val appLanguage = LocalAppLanguage.current
            Scaffold(
                modifier = modifier
                    .fillMaxSize()
                    .palmLeafScrollGrain(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = uiStrings.adminTitle,
                                    fontFamily = serifFontFamilyFor(appLanguage),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiStrings.adminSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                                                        OutlinedButton(
                                onClick = { showGvAlbum = true },
                                modifier = Modifier.padding(end = 4.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(text = "GV", fontWeight = FontWeight.Bold)
                                                        }
                                                        
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("admin_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = uiStrings.actionBack,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("admin_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = uiStrings.adminRefresh,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("admin_signout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = uiStrings.adminSignOut,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            ) { innerPadding ->
                AdminAuthorizedContent(
                    adminEmail = access.email,
                    uiState = uiState,
                    dataState = uiState.dataState,
                    ownerReleaseState = uiState.ownerReleaseState,
                    onRefresh = onRefresh,
                    onRefreshOwnerRelease = onRefreshOwnerRelease,
                    onDownloadOwnerApk = onDownloadOwnerApk,
                    onOpenDownloadedApk = onOpenDownloadedApk,
                    onSaveDownloadedApk = onSaveDownloadedApk,
                    onRefreshActivity = onRefreshActivity,
                    onUpdateActivityFilter = onUpdateActivityFilter,
                    onResetActivityFilter = onResetActivityFilter,
                    onSaveRetentionPolicy = onSaveRetentionPolicy,
                    ownerActionMessage = ownerActionMessage,
                    onOpenTranslationManager = onOpenTranslationManager,
                    onSaveSignatureText = onSaveSignatureText,
                    onPickSignatureImage = onPickSignatureImage,
                    onRemoveSignatureImage = onRemoveSignatureImage,
                    onClearAllSignature = onClearAllSignature,
                    signatureStatusMessage = signatureStatusMessage,
                    liveConfig = liveConfig,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NonAdminInfoView(
    announcements: List<String>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current
    val appLanguage = LocalAppLanguage.current
    Scaffold(
        modifier = modifier.palmLeafScrollGrain(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiStrings.nonAdminInfoTitle,
                            fontFamily = serifFontFamilyFor(appLanguage),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiStrings.nonAdminInfoSubtitle,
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
                        modifier = Modifier.testTag("non_admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = uiStrings.actionBack,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 720.dp)
                .testTag("admin_non_admin_info_view"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "non_admin_intro") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = uiStrings.nonAdminInfoTitle,
                            fontFamily = serifFontFamilyFor(appLanguage),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = uiStrings.nonAdminInfoDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            item(key = "non_admin_purpose") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = uiStrings.nonAdminInfoPurposeTitle,
                            fontFamily = serifFontFamilyFor(appLanguage),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.7f))
                        Text(
                            text = uiStrings.nonAdminInfoPurposeBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "non_admin_features") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = uiStrings.nonAdminInfoFeaturesTitle,
                            fontFamily = serifFontFamilyFor(appLanguage),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.7f))
                        Text(
                            text = uiStrings.nonAdminInfoFeaturesBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (announcements.isNotEmpty()) {
                item(key = "non_admin_updates") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("non_admin_updates_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = uiStrings.nonAdminInfoUpdatesTitle,
                                fontFamily = serifFontFamilyFor(appLanguage),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.7f))
                            announcements.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminSignedOutView(
    isSigningIn: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onGoogleSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiStrings = LocalAppUiStrings.current
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_signed_out_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = uiStrings.actionBack,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .testTag("admin_signed_out_view"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = uiStrings.adminNeutralSignInPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(
                    onClick = onGoogleSignIn,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_google_signin_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = uiStrings.adminSigningIn)
                    } else {
                        Text(text = uiStrings.adminSignInButton)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAuthorizedContent(
    adminEmail: String,
    uiState: AdminDashboardUiState,
    dataState: AdminDashboardDataState,
    ownerReleaseState: OwnerReleaseUiState,
    onRefresh: () -> Unit,
    onRefreshOwnerRelease: () -> Unit,
    onDownloadOwnerApk: (OwnerReleaseMetadata) -> Unit,
    onOpenDownloadedApk: () -> Unit,
    onSaveDownloadedApk: (String) -> Unit,
    onRefreshActivity: () -> Unit,
    onUpdateActivityFilter: ((ActivityFilterState) -> ActivityFilterState) -> Unit,
    onResetActivityFilter: () -> Unit,
    onSaveRetentionPolicy: (Int, Boolean) -> Unit,
    ownerActionMessage: String?,
    onOpenTranslationManager: (() -> Unit)? = null,
    onSaveSignatureText: (String) -> Unit = {},
    onPickSignatureImage: () -> Unit = {},
    onRemoveSignatureImage: () -> Unit = {},
    onClearAllSignature: () -> Unit = {},
    signatureStatusMessage: String? = null,
    liveConfig: AppLiveConfig = AppLiveConfig(),
    modifier: Modifier = Modifier
) {
    val uiStrings = LocalAppUiStrings.current
    LazyColumn(
        modifier = modifier
            .widthIn(max = 720.dp)
            .testTag("admin_authorized_dashboard"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "admin_badge") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiStrings.adminVerifiedBadge,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = adminEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Owner-only private APK Download & Install section (rendered solely for verified Owner)
        item(key = "owner_install_card") {
            OwnerInstallCard(
                releaseState = ownerReleaseState,
                onRefresh = onRefreshOwnerRelease,
                onDownload = onDownloadOwnerApk,
                onOpen = onOpenDownloadedApk,
                onSave = onSaveDownloadedApk,
                actionMessage = ownerActionMessage
            )
        }

        // Owner-only Copy & Share Signature Settings (rendered solely for verified Owner)
        item(key = "admin_signature_settings_card") {
            AdminSignatureSettingsCard(
                onSaveSignatureText = onSaveSignatureText,
                onPickSignatureImage = onPickSignatureImage,
                onRemoveSignatureImage = onRemoveSignatureImage,
                onClearAllSignature = onClearAllSignature,
                statusMessage = signatureStatusMessage
            )
        }

        // Owner-only live app background, announcement & update banner controls
        item(key = "admin_live_controls_card") {
            AdminLiveControlsSection(currentConfig = liveConfig)
        }

        // Owner-only Multilingual AI Translation Manager (rendered solely for verified Owner)
        if (onOpenTranslationManager != null) {
            item(key = "admin_translation_manager_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI Translation Manager (8 Languages)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Resumable 5-verse batches via Firebase AI Logic with budget controls and 16-file JSON export.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onOpenTranslationManager,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_open_translation_manager_button")
                        ) {
                            Text("Open Translation Manager")
                        }
                    }
                }
            }
        }

        when (dataState) {
            is AdminDashboardDataState.Idle,
            is AdminDashboardDataState.Loading -> {
                item(key = "admin_loading") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = uiStrings.adminLoadingStats,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is AdminDashboardDataState.Error -> {
                item(key = "admin_error") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = uiStrings.adminErrorTitle,
                                fontFamily = TamilSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = dataState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Button(
                                onClick = onRefresh,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("admin_retry_button")
                            ) {
                                Text(text = uiStrings.adminRetry)
                            }
                        }
                    }
                }
            }

            is AdminDashboardDataState.Loaded -> {
                val stats = dataState.stats
                item(key = "metrics_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = uiStrings.adminMetricsSectionTitle,
                            fontFamily = TamilSerifFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (stats.collectionStartDate != null) {
                                stringResource(R.string.admin_collection_start, stats.collectionStartDate)
                            } else {
                                stringResource(R.string.admin_collection_not_started)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (stats.totalRecordedInstalls == 0) {
                    item(key = "empty_note") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiStrings.adminEmptyStatsNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                item(key = "metrics_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricPairRow(
                            leftLabel = stringResource(R.string.admin_metric_total_installs),
                            leftValue = stats.totalRecordedInstalls.toString(),
                            rightLabel = stringResource(R.string.admin_metric_total_opens),
                            rightValue = stats.totalAppOpens.toString()
                        )
                        MetricPairRow(
                            leftLabel = stringResource(R.string.admin_metric_dau),
                            leftValue = stats.dau.toString(),
                            rightLabel = stringResource(R.string.admin_metric_wau),
                            rightValue = stats.wau.toString()
                        )
                        MetricPairRow(
                            leftLabel = stringResource(R.string.admin_metric_mau),
                            leftValue = stats.mau.toString(),
                            rightLabel = stringResource(R.string.admin_metric_new_today),
                            rightValue = stats.newUsersToday.toString()
                        )
                        MetricPairRow(
                            leftLabel = stringResource(R.string.admin_metric_returning_today),
                            leftValue = stats.returningUsersToday.toString(),
                            rightLabel = stringResource(R.string.admin_metric_new_30d),
                            rightValue = stats.newUsersLast30Days.toString()
                        )
                        MetricSingleCard(
                            label = stringResource(R.string.admin_metric_returning_30d),
                            value = stats.returningUsersLast30Days.toString()
                        )
                    }
                }

                item(key = "historical_card") {
                    HistoricalDataCard(stats = stats)
                }

                item(key = "channels_card") {
                    InstallChannelsCard(stats = stats)
                }

                item(key = "trends_card") {
                    UsageTrendsCard(points = stats.dailyTrend)
                }
            }
        }

        // Private User Activity History, Copy/Share Audit Lists, Filters & Retention Policy
        // Rendered STRICTLY inside AdminAccessState.Authorized
        item(key = "admin_activity_tracking_sections") {
            AdminActivityTrackingSections(
                activityState = uiState.activityState,
                filterState = uiState.activityFilter,
                retentionMessage = uiState.retentionMessage,
                isSavingRetention = uiState.isSavingRetention,
                onRefreshActivity = onRefreshActivity,
                onUpdateFilter = onUpdateActivityFilter,
                onResetFilter = onResetActivityFilter,
                onSaveRetentionPolicy = onSaveRetentionPolicy
            )
        }
    }
}

@Composable
private fun MetricPairRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MetricSingleCard(label = leftLabel, value = leftValue, modifier = Modifier.weight(1f))
        MetricSingleCard(label = rightLabel, value = rightValue, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MetricSingleCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoricalDataCard(stats: AdminAnalyticsStats) {
    val olaColors = LocalOlaichuvadiColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_historical_status_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.admin_historical_title),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (!stats.historicalDataAvailable) {
                Text(
                    text = stringResource(R.string.admin_historical_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                )
            } else {
                Text(
                    text = stringResource(R.string.admin_historical_available),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                stats.historicalSummaries.forEach { summary ->
                    HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summary.periodLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = summary.source,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${summary.totalInstalls} / ${summary.totalOpens}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.6f))
            Text(
                text = if (stats.firebaseAnalyticsConfiguredInJson) {
                    stringResource(R.string.admin_ga4_status_linked)
                } else {
                    stringResource(R.string.admin_ga4_status_pending)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
            Text(
                text = stringResource(R.string.admin_signed_in_scope_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun InstallChannelsCard(stats: AdminAnalyticsStats) {
    val olaColors = LocalOlaichuvadiColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_channels_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.admin_channels_title),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            ChannelCountRow(
                label = stringResource(R.string.admin_channel_shared_apk),
                count = stats.channelCounts[InstallChannel.DIRECT_SHARED_APK] ?: 0
            )
            HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.5f))
            ChannelCountRow(
                label = stringResource(R.string.admin_channel_google_play),
                count = stats.channelCounts[InstallChannel.GOOGLE_PLAY] ?: 0
            )
            HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.5f))
            ChannelCountRow(
                label = stringResource(R.string.admin_channel_other_store),
                count = stats.channelCounts[InstallChannel.OTHER_STORE] ?: 0
            )
            HorizontalDivider(color = olaColors.hairline.copy(alpha = 0.5f))
            ChannelCountRow(
                label = stringResource(R.string.admin_channel_unknown),
                count = stats.channelCounts[InstallChannel.UNKNOWN] ?: 0
            )
            Text(
                text = stringResource(R.string.admin_channels_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun ChannelCountRow(label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun UsageTrendsCard(points: List<DailyUsagePoint>) {
    val activeColor = MaterialTheme.colorScheme.primary
    val newColor = MaterialTheme.colorScheme.secondary
    val maxVal = (points.maxOfOrNull { maxOf(it.activeUsers, it.newInstalls) } ?: 0).coerceAtLeast(1)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_trends_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.admin_trends_title),
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendChip(color = activeColor, label = stringResource(R.string.admin_trends_legend_active))
                LegendChip(color = newColor, label = stringResource(R.string.admin_trends_legend_new))
            }
            if (points.all { it.activeUsers == 0 && it.newInstalls == 0 }) {
                Text(
                    text = stringResource(R.string.admin_trends_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val slotWidth = size.width / points.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.34f).coerceAtLeast(3f)
                    val chartHeight = size.height - 8f

                    points.forEachIndexed { index, point ->
                        val baseX = index * slotWidth + slotWidth * 0.14f
                        val activeHeight = (point.activeUsers.toFloat() / maxVal) * chartHeight
                        if (activeHeight > 0f) {
                            drawRoundRect(
                                color = activeColor,
                                topLeft = Offset(baseX, size.height - activeHeight),
                                size = Size(barWidth, activeHeight),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                        val newHeight = (point.newInstalls.toFloat() / maxVal) * chartHeight
                        if (newHeight > 0f) {
                            drawRoundRect(
                                color = newColor,
                                topLeft = Offset(baseX + barWidth + 2f, size.height - newHeight),
                                size = Size(barWidth, newHeight),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.firstOrNull()?.shortLabel.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = points.getOrNull(points.size / 2)?.shortLabel.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = points.lastOrNull()?.shortLabel.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendChip(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color = color, shape = CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OwnerInstallCard(
    releaseState: OwnerReleaseUiState,
    onRefresh: () -> Unit,
    onDownload: (OwnerReleaseMetadata) -> Unit,
    onOpen: () -> Unit,
    onSave: (String) -> Unit,
    actionMessage: String?
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_owner_install_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.InstallMobile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.owner_install_title),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = stringResource(R.string.owner_install_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )

            when (releaseState) {
                is OwnerReleaseUiState.Idle,
                is OwnerReleaseUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.owner_install_checking),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is OwnerReleaseUiState.NoRelease -> {
                    Text(
                        text = stringResource(R.string.owner_install_no_release),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("owner_install_refresh_button")
                    ) {
                        Text(text = stringResource(R.string.admin_refresh))
                    }
                }

                is OwnerReleaseUiState.Available -> {
                    val rel = releaseState.release
                    OwnerReleaseMetaText(rel)
                    Button(
                        onClick = { onDownload(rel) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("owner_download_apk_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.owner_install_download_button))
                    }
                }

                is OwnerReleaseUiState.Downloading -> {
                    OwnerReleaseMetaText(releaseState.release)
                    LinearProgressIndicator(
                        progress = { (releaseState.progressPercent.coerceIn(0, 100)) / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(
                            R.string.owner_install_downloading_format,
                            releaseState.progressPercent
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                is OwnerReleaseUiState.Downloaded -> {
                    OwnerReleaseMetaText(releaseState.release)
                    Text(
                        text = stringResource(R.string.owner_install_sha_verified),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Button(
                        onClick = onOpen,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("owner_open_apk_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.owner_install_open_button))
                    }
                    OutlinedButton(
                        onClick = { onSave(releaseState.release.fileName) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("owner_save_apk_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.owner_install_save_button))
                    }
                }

                is OwnerReleaseUiState.Error -> {
                    Text(
                        text = stringResource(R.string.owner_install_error_prefix, releaseState.message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(
                        onClick = {
                            val rel = releaseState.release
                            if (rel != null) onDownload(rel) else onRefresh()
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("owner_install_retry_button")
                    ) {
                        Text(text = stringResource(R.string.admin_retry))
                    }
                }
            }

            if (!actionMessage.isNullOrBlank()) {
                Text(
                    text = actionMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = stringResource(R.string.owner_install_security_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun OwnerReleaseMetaText(release: OwnerReleaseMetadata) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(
                R.string.owner_install_version_format,
                release.versionName,
                release.versionCode
            ),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (release.sizeBytes > 0L) {
            val sizeMb = release.sizeBytes / (1024.0 * 1024.0)
            Text(
                text = stringResource(R.string.owner_install_size_format, sizeMb),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (release.notes.isNotBlank()) {
            Text(
                text = release.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
