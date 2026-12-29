package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.analytics.AdminAccessState
import com.example.analytics.FirstOpenTimestampFormatter
import com.example.data.AppFontScale
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.KuralCollection
import com.example.ui.components.palmLeafScrollGrain
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    adminAccessState: AdminAccessState,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenQrCode: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenWebsite: () -> Unit = {},
    selectedLanguage: AppLanguage = AppLanguage.TAMIL,
    kaadhalTranslationAvailableCount: Int = KuralCollection.ORIGINAL_KAADHAL.expectedCount,
    thiruvalluvarTranslationAvailableCount: Int = KuralCollection.THIRUVALLUVAR.expectedCount,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    selectedFontScale: AppFontScale = AppFontScale.NORMAL,
    onSelectFontScale: (AppFontScale) -> Unit = {},
    selectedThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    isUserSignedIn: Boolean = false,
    currentUserLabel: String = "",
    onSignIn: () -> Unit = {},
    onSignOut: () -> Unit = {},
    firstOpenTimestampMs: Long? = null,
    isSigningIn: Boolean = false,
    authErrorMessage: String? = null,
    onDismissAuthError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val olaColors = LocalOlaichuvadiColors.current
    val strings = LocalAppUiStrings.current
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAuthErrorDialog by remember { mutableStateOf(!authErrorMessage.isNullOrBlank()) }
    LaunchedEffect(authErrorMessage) {
        showAuthErrorDialog = !authErrorMessage.isNullOrBlank()
    }
    val hasAnyTranslation = kaadhalTranslationAvailableCount > 0 || thiruvalluvarTranslationAvailableCount > 0

    val translationBadge = when {
        selectedLanguage == AppLanguage.TAMIL -> strings.translationStatusOriginal
        hasAnyTranslation -> String.format(
            strings.translationAvailableFormat,
            kaadhalTranslationAvailableCount,
            KuralCollection.ORIGINAL_KAADHAL.expectedCount
        )
        else -> strings.translationUnavailableShort
    }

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
                            text = strings.settingsTitle,
                            fontFamily = TamilSerifFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.settingsSubtitle,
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
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.actionBack,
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
                .widthIn(max = 640.dp)
                .testTag("settings_screen_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Language Settings (22 Eighth Schedule Indian Languages)
            item(key = "settings_language") {
                SettingsSectionCard(title = strings.languageSectionTitle) {
                    SettingsRowItem(
                        icon = Icons.Filled.Translate,
                        title = selectedLanguage.displayLabel,
                        description = strings.languageSectionSubtitle,
                        badgeText = translationBadge,
                        badgeIsPositive = selectedLanguage == AppLanguage.TAMIL || hasAnyTranslation,
                        onClick = { showLanguageDialog = true },
                        testTag = "settings_language_item"
                    )
                    if (selectedLanguage != AppLanguage.TAMIL) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 14.dp)
                                .testTag("settings_translation_unavailable_note")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = String.format(
                                        strings.translationCoverageCollectionsFormat,
                                        kaadhalTranslationAvailableCount,
                                        thiruvalluvarTranslationAvailableCount
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.testTag("settings_translation_coverage_counts")
                                )
                                if (!hasAnyTranslation) {
                                    Text(
                                        text = String.format(
                                            strings.translationUnavailableBannerBody,
                                            selectedLanguage.displayLabel
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Font Size Settings
            item(key = "settings_font_size") {
                SettingsSectionCard(title = strings.fontSizeTitle) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.FormatSize,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.fontSizeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.fontSizePreviewLabel,
                                fontFamily = TamilSerifFontFamily,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val options = listOf(
                                AppFontScale.SMALL to strings.fontSizeSmall,
                                AppFontScale.NORMAL to strings.fontSizeNormal,
                                AppFontScale.LARGE to strings.fontSizeLarge,
                                AppFontScale.EXTRA_LARGE to strings.fontSizeExtraLarge
                            )
                            options.forEach { (scale, label) ->
                                OptionPillButton(
                                    label = label,
                                    selected = selectedFontScale == scale,
                                    onClick = { onSelectFontScale(scale) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_font_scale_${scale.id}")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Theme Settings (Light / Dark / System Default)
            item(key = "settings_theme") {
                SettingsSectionCard(title = strings.themeTitle) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.themeSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val themeOptions = listOf(
                                Triple(AppThemeMode.LIGHT, strings.themeLight, Icons.Filled.LightMode),
                                Triple(AppThemeMode.DARK, strings.themeDark, Icons.Filled.DarkMode),
                                Triple(AppThemeMode.SYSTEM, strings.themeSystem, Icons.Filled.SettingsBrightness)
                            )
                            themeOptions.forEach { (mode, label, icon) ->
                                ThemeOptionTile(
                                    label = label,
                                    icon = icon,
                                    selected = selectedThemeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_theme_${mode.id}")
                                )
                            }
                        }
                    }
                }
            }

            // 4. Creator Information Card
            item(key = "settings_creator") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_creator_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.creatorTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.creatorName,
                                fontFamily = TamilSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.creatorLocation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val formattedFirstOpen = remember(firstOpenTimestampMs) {
                            FirstOpenTimestampFormatter.format(firstOpenTimestampMs)
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                            color = olaColors.hairline.copy(alpha = 0.6f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_first_open_block"),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (formattedFirstOpen.isAvailable) {
                                Text(
                                    text = formattedFirstOpen.dateLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("first_open_date_text")
                                )
                                Text(
                                    text = formattedFirstOpen.timeLine.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("first_open_time_text")
                                )
                            } else {
                                Text(
                                    text = formattedFirstOpen.dateLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("first_open_unavailable_text")
                                )
                            }
                        }
                    }
                }
            }

            // 5. About, Privacy Policy, Official Website, QR Code, Admin Dashboard
            item(key = "settings_entries") {
                SettingsSectionCard(title = strings.infoSectionTitle) {
                    SettingsRowItem(
                        icon = Icons.Filled.Info,
                        title = strings.aboutTitle,
                        description = strings.aboutSubtitle,
                        badgeText = null,
                        onClick = onOpenAbout,
                        testTag = "settings_about_item"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = olaColors.hairline.copy(alpha = 0.7f)
                    )

                    SettingsRowItem(
                        icon = Icons.Filled.PrivacyTip,
                        title = strings.privacyPolicyTitle,
                        description = strings.privacyPolicySubtitle,
                        badgeText = null,
                        onClick = onOpenPrivacyPolicy,
                        testTag = "settings_privacy_policy_item"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = olaColors.hairline.copy(alpha = 0.7f)
                    )

                    SettingsRowItem(
                        icon = Icons.Filled.Public,
                        title = strings.officialWebsiteTitle,
                        description = stringResource(R.string.official_website_url),
                        badgeText = null,
                        onClick = onOpenWebsite,
                        testTag = "settings_official_website_item"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = olaColors.hairline.copy(alpha = 0.7f)
                    )

                    SettingsRowItem(
                        icon = Icons.Filled.QrCode2,
                        title = strings.qrTitle,
                        description = strings.qrSubtitle,
                        badgeText = null,
                        onClick = onOpenQrCode,
                        testTag = "settings_qr_code_item"
                    )

                    val isAuthorizedAdmin = isUserSignedIn && adminAccessState is AdminAccessState.Authorized
                    if (isAuthorizedAdmin) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = olaColors.hairline.copy(alpha = 0.7f)
                        )

                        SettingsRowItem(
                            icon = Icons.Filled.AdminPanelSettings,
                            title = strings.adminTitle,
                            description = strings.adminSubtitle,
                            badgeText = strings.settingsAdminBadgeAuthorized,
                            badgeIsPositive = true,
                            onClick = onOpenAdminDashboard,
                            testTag = "settings_admin_item"
                        )
                    }
                }
            }

            item(key = "settings_account") {
                val isAdminSignedIn = isUserSignedIn && adminAccessState is AdminAccessState.Authorized
                SettingsSectionCard(title = strings.settingsAccountSectionTitle) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .testTag("settings_account_card"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isAdminSignedIn) Icons.Filled.AdminPanelSettings else Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isAdminSignedIn -> strings.settingsAccountAdminLabel
                                            isUserSignedIn -> strings.settingsAccountSignedInLabel
                                            else -> strings.settingsAccountSignedOutTitle
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isAdminSignedIn) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.testTag("settings_account_admin_badge")
                                        ) {
                                            Text(
                                                text = strings.settingsAdminBadgeAuthorized,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (isUserSignedIn && currentUserLabel.isNotBlank()) {
                                    Text(
                                        text = currentUserLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Text(
                            text = when {
                                isAdminSignedIn -> strings.settingsAccountAdminDesc
                                isUserSignedIn -> strings.settingsAccountSignedInDesc
                                else -> strings.settingsAccountSignedOutDesc
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!authErrorMessage.isNullOrBlank() && !isUserSignedIn) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_auth_error_banner")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_auth_error_title),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                showAuthErrorDialog = false
                                                onDismissAuthError()
                                            },
                                            modifier = Modifier.testTag("settings_auth_error_dismiss")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = stringResource(R.string.settings_auth_error_dismiss),
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    SelectionContainer {
                                        Text(
                                            text = authErrorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("Auth Error", authErrorMessage))
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.settings_auth_error_copied),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_auth_error_copy")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(text = stringResource(R.string.settings_auth_error_copy))
                                        }
                                    }
                                }
                            }
                        }
                        if (isUserSignedIn) {
                            OutlinedButton(
                                onClick = { showLogoutDialog = true },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isAdminSignedIn) {
                                        strings.settingsAdminLogoutButton
                                    } else {
                                        strings.settingsLogoutButton
                                    }
                                )
                            }
                        } else {
                            Button(
                                onClick = onSignIn,
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_signin_button")
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = stringResource(R.string.settings_auth_signing_in))
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = strings.settingsAccountSignInButton)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "settings_footer") {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = String.format(
                        strings.settingsVersionFooterFormat,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("settings_version_footer")
                )
            }
        }
    }

    if (showAuthErrorDialog && !authErrorMessage.isNullOrBlank() && !isUserSignedIn) {
        AlertDialog(
            onDismissRequest = { showAuthErrorDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_auth_error_title),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectionContainer {
                        Text(
                            text = authErrorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAuthErrorDialog = false
                        onSignIn()
                    },
                    modifier = Modifier.testTag("settings_auth_error_retry_button")
                ) {
                    Text(text = stringResource(R.string.settings_auth_error_retry))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Auth Error", authErrorMessage))
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_auth_error_copied),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.testTag("settings_auth_error_dialog_copy")
                    ) {
                        Text(text = stringResource(R.string.settings_auth_error_copy))
                    }
                    TextButton(
                        onClick = { showAuthErrorDialog = false },
                        modifier = Modifier.testTag("settings_auth_error_dialog_ok")
                    ) {
                        Text(text = stringResource(R.string.settings_auth_error_ok))
                    }
                }
            },
            modifier = Modifier.testTag("settings_auth_error_dialog")
        )
    }

    if (showLogoutDialog) {
        val isAdminSignedIn = isUserSignedIn && adminAccessState is AdminAccessState.Authorized
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = if (isAdminSignedIn) {
                        strings.settingsAdminLogoutDialogTitle
                    } else {
                        strings.settingsLogoutDialogTitle
                    },
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isAdminSignedIn) {
                        strings.settingsAdminLogoutDialogBody
                    } else {
                        strings.settingsLogoutDialogBody
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("settings_logout_confirm_button")
                ) {
                    Text(text = strings.settingsLogoutConfirm)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.testTag("settings_logout_cancel_button")
                ) {
                    Text(text = strings.settingsLogoutCancel)
                }
            }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            selectedLanguage = selectedLanguage,
            onSelectLanguage = { language ->
                onSelectLanguage(language)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontFamily = TamilSerifFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
private fun OptionPillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        },
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ThemeOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier.heightIn(min = 64.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LanguagePickerDialog(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppUiStrings.current
    var query by remember { mutableStateOf("") }
    val orderedLanguages = remember {
        val primary = listOf(
            AppLanguage.TAMIL,
            AppLanguage.ENGLISH,
            AppLanguage.HINDI,
            AppLanguage.TELUGU,
            AppLanguage.KANNADA,
            AppLanguage.MALAYALAM,
            AppLanguage.MARATHI,
            AppLanguage.GUJARATI,
            AppLanguage.BENGALI
        )
        primary + AppLanguage.entries.filterNot { it in primary }
    }
    val filtered = remember(query, orderedLanguages) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            orderedLanguages
        } else {
            orderedLanguages.filter { lang ->
                lang.englishName.lowercase().contains(q) ||
                    lang.nativeName.lowercase().contains(q) ||
                    lang.code.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.languagePickerTitle,
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.languageSearchHint) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_search_input")
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .testTag("language_picker_list"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.code }) { language ->
                        val isSelected = language == selectedLanguage
                        Surface(
                            onClick = { onSelectLanguage(language) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("language_option_${language.code}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = language.englishName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = language.nativeName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = strings.languageSelectedBadge,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("language_dialog_close_button")
            ) {
                Text(text = strings.actionClose)
            }
        }
    )
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    description: String,
    badgeText: String?,
    onClick: () -> Unit,
    testTag: String,
    badgeIsPositive: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(10.dp)
                    .size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (badgeIsPositive) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (badgeIsPositive) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
