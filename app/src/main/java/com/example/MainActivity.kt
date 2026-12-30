package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.analytics.AdminAccessState
import com.example.analytics.AdminAnalyticsRepository
import com.example.analytics.AnalyticsManager
import com.example.analytics.FirstOpenTimestampTracker
import com.example.analytics.PseudonymousIdGenerator
import com.example.analytics.UserActivityRepository
import com.example.analytics.UserDisplayNameResolver
import com.example.audio.attemptAutoSignIn
import com.example.audio.onGoogleSignInClicked
import com.example.audio.signOutGoogle
import com.google.firebase.auth.FirebaseAuth
import com.example.data.AppContainer
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.TranslationBatchManager
import com.example.data.TranslationGenerationStore
import com.example.data.TranslationStatus
import com.example.share.KuralImageSharer
import com.example.share.KuralShareTemplate
import com.example.share.ShareSignatureStore
import com.example.ui.AdminDashboardViewModel
import com.example.ui.KaadhalAiViewModel
import com.example.ui.KuralDetailUiState
import com.example.ui.KuralTranslationActionState
import com.example.ui.KuralViewModel
import com.example.ui.ReflectionViewModel
import com.example.ui.SectionUiState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
import com.example.data.AppThemeMode
import com.example.ui.SettingsViewModel
import com.example.ui.components.SocialShareBottomSheet
import com.example.ui.i18n.AppUiStrings
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.ProvideAppLanguage
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminTranslationManagerScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KaadhalAiScreen
import com.example.ui.screens.KuralReaderScreen
import com.example.ui.screens.OfficialWebsiteScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ReflectionScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SectionKuralsScreen
import com.example.ui.screens.SettingsScreen
import com.aistudio.kaadhalolai.tvmkqz.features.birthdays.BirthdayDateMatcher
import com.aistudio.kaadhalolai.tvmkqz.features.birthdays.BirthdayStore
import com.aistudio.kaadhalolai.tvmkqz.features.calendar.TamilCalendarAndBirthdayScreen
import com.aistudio.kaadhalolai.tvmkqz.features.calendar.TamilCalendarRepository
import com.aistudio.kaadhalolai.tvmkqz.features.launch.GrandLaunchScreen
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeScreen
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeViewModel
import com.aistudio.kaadhalolai.tvmkqz.features.welcome.KaadhalAppWithStartGate
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import kotlinx.coroutines.launch

private const val ROUTE_START_GATE = "start_gate"
private const val ROUTE_GRAND_LAUNCH = "grand_launch"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_FAVOURITES = "favourites"
private const val ROUTE_REFLECTION = "reflection"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_PRIVACY_POLICY = "privacy_policy"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_OFFICIAL_WEBSITE = "official_website"
private const val ROUTE_AI_CHAT = "ai_chat"
private const val ROUTE_QR_CODE = "qr_code"
private const val ROUTE_ADMIN_DASHBOARD = "admin_dashboard"
private const val ROUTE_ADMIN_TRANSLATIONS = "admin_translations"
private const val ROUTE_SECTION = "section/{collectionId}/{sectionId}"
private const val ROUTE_READER = "reader/{collectionId}/{kuralNumber}"

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
)

private val TOP_LEVEL_TABS = listOf(
    TopLevelTab(ROUTE_HOME, R.string.nav_home, Icons.Filled.Home, "nav_home"),
    TopLevelTab(ROUTE_SEARCH, R.string.nav_search, Icons.Filled.Search, "nav_search"),
    TopLevelTab(ROUTE_FAVOURITES, R.string.nav_favourites, Icons.Filled.Favorite, "nav_favourites"),
    TopLevelTab(ROUTE_REFLECTION, R.string.nav_reflection, Icons.Filled.AutoAwesome, "nav_reflection"),
    TopLevelTab(ROUTE_AI_CHAT, R.string.nav_ai_chat, Icons.Filled.Forum, "nav_ai_chat")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.aistudio.kaadhalolai.tvmkqz.UpdateChecker.checkForUpdate(this, 1)
   
        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT
            )
        )
        val appContainer = AppContainer(applicationContext)

        setContent {
            val kuralViewModel: KuralViewModel = viewModel(
                factory = KuralViewModel.Factory(
                    repository = appContainer.kuralRepository,
                    translationRepository = appContainer.kuralTranslationRepository,
                    preferencesRepository = appContainer.preferencesRepository
                )
            )
            val reflectionViewModel: ReflectionViewModel = viewModel()
            val kaadhalAiViewModel: KaadhalAiViewModel = viewModel(
                factory = KaadhalAiViewModel.Factory(application = application)
            )
            val adminDashboardViewModel: AdminDashboardViewModel = viewModel(
                factory = AdminDashboardViewModel.Factory(
                    repository = appContainer.adminAnalyticsRepository,
                    ownerReleaseRepository = appContainer.ownerReleaseRepository,
                    userActivityRepository = appContainer.userActivityRepository
                )
            )
            val qrCodeViewModel: QrCodeViewModel = viewModel(
                factory = QrCodeViewModel.Factory(appContainer.qrCodeRepository)
            )
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    preferencesRepository = appContainer.preferencesRepository,
                    translationRepository = appContainer.kuralTranslationRepository,
                    aiTranslator = appContainer.kuralAiTranslator
                )
            )
            val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (settingsUiState.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemDark
            }
            LaunchedEffect(isDark) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            ProvideAppLanguage(language = settingsUiState.language) {
                KaadhalOlaichuvadiTheme(
                    themeMode = settingsUiState.themeMode,
                    fontScale = settingsUiState.fontScale
                ) {
                    KaadhalOlaichuvadiApp(
                        kuralViewModel = kuralViewModel,
                        reflectionViewModel = reflectionViewModel,
                        kaadhalAiViewModel = kaadhalAiViewModel,
                        adminDashboardViewModel = adminDashboardViewModel,
                        qrCodeViewModel = qrCodeViewModel,
                        settingsViewModel = settingsViewModel,
                        analyticsManager = appContainer.analyticsManager,
                        firstOpenTimestampTracker = appContainer.firstOpenTimestampTracker,
                        adminAnalyticsRepository = appContainer.adminAnalyticsRepository,
                        userActivityRepository = appContainer.userActivityRepository,
                        translationBatchManager = appContainer.translationBatchManager,
                        translationGenerationStore = appContainer.translationGenerationStore,
                        isDarkTheme = isDark
                    )
                }
            }
        }
    }
}

private fun TopLevelTab.labelFor(strings: AppUiStrings): String = when (route) {
    ROUTE_HOME -> strings.navHome
    ROUTE_SEARCH -> strings.navSearch
    ROUTE_FAVOURITES -> strings.navFavourites
    ROUTE_REFLECTION -> strings.navReflection
    else -> strings.navHome
}

@Composable
private fun KaadhalOlaichuvadiApp(
    kuralViewModel: KuralViewModel,
    reflectionViewModel: ReflectionViewModel,
    kaadhalAiViewModel: KaadhalAiViewModel,
    adminDashboardViewModel: AdminDashboardViewModel,
    qrCodeViewModel: QrCodeViewModel,
    settingsViewModel: SettingsViewModel,
    analyticsManager: AnalyticsManager,
    firstOpenTimestampTracker: FirstOpenTimestampTracker,
    adminAnalyticsRepository: AdminAnalyticsRepository,
    userActivityRepository: UserActivityRepository,
    translationBatchManager: TranslationBatchManager,
    translationGenerationStore: TranslationGenerationStore,
    isDarkTheme: Boolean = false
) {
    val firstOpenTimestampMs by firstOpenTimestampTracker.firstOpenTimestampMs.collectAsStateWithLifecycle(initialValue = null)
    val uiStrings = LocalAppUiStrings.current
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showTopLevelNav = TOP_LEVEL_TABS
        .filter { it.route != ROUTE_AI_CHAT }
        .any { tab ->
            currentDestination?.hierarchy?.any { it.route == tab.route } == true
        }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isUserSignedIn by remember {
        mutableStateOf(runCatching { safeFirebaseAuth(context)?.currentUser != null }.getOrDefault(false))
    }
    var currentUserLabel by remember { mutableStateOf("") }
    var isSettingsSigningIn by remember { mutableStateOf(false) }
    var settingsAuthErrorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(context) {
        val auth = safeFirebaseAuth(context)
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            isUserSignedIn = user != null
            currentUserLabel = if (user != null) {
                val safeName = UserDisplayNameResolver.sanitizeForStorage(user.displayName)
                val pid = PseudonymousIdGenerator.fromUid(user.uid)
                if (safeName.isNotEmpty()) "$safeName ($pid)" else pid
            } else {
                ""
            }
        }
        auth?.addAuthStateListener(listener)
        onDispose {
            auth?.removeAuthStateListener(listener)
        }
    }

    // Track foreground heartbeat while user is signed in (used to detect interrupted sessions honestly)
    DisposableEffect(lifecycleOwner, userActivityRepository) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    userActivityRepository.recordHeartbeat()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isOwnerAuthorizedNow: () -> Boolean = remember(context) {
        {
            val user = runCatching { safeFirebaseAuth(context)?.currentUser }.getOrNull()
            com.example.analytics.AdminAccessEvaluator.isAuthorizedOwner(
                email = user?.email,
                emailVerified = user?.isEmailVerified == true
            )
        }
    }

    val performIndividualLogout: (Boolean) -> Unit = remember(context, credentialManager, scope, snackbarHostState, userActivityRepository, adminDashboardViewModel) {
        { showSnackbar ->
            scope.launch {
                runCatching { userActivityRepository.recordLogoutForCurrentUser() }
                signOutGoogle(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = {
                        adminDashboardViewModel.onAuthStateChangedManually()
                        if (showSnackbar) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.settings_logout_success_msg)
                                )
                            }
                        }
                    },
                    context = context
                )
            }
        }
    }

    // Log privacy-minimal app launch / first_open (works for Play & directly shared APKs)
    LaunchedEffect(Unit) {
        // Record write-once first-open timestamp BEFORE analyticsManager writes local install metadata
        firstOpenTimestampTracker.recordFirstOpenIfEligible()
        analyticsManager.recordAppLaunch()
    }

    // Track screen views cleanly in Firebase Analytics, keep white system icons on GrandLaunchScreen,
    // and defer silent auto sign-in until entering Home so nothing interrupts the 5.5s opening animation.
    val currentRoute = currentDestination?.route
    val isOnGrandLaunch = currentRoute == null ||
        currentRoute == ROUTE_START_GATE ||
        currentRoute == ROUTE_GRAND_LAUNCH
    var hasAttemptedAutoSignIn by remember { mutableStateOf(false) }

    LaunchedEffect(isOnGrandLaunch, isDarkTheme) {
        val window = (context as? android.app.Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val useLightBars = !isOnGrandLaunch && !isDarkTheme
        controller.isAppearanceLightStatusBars = useLightBars
        controller.isAppearanceLightNavigationBars = useLightBars
    }

    LaunchedEffect(currentRoute) {
        if (!currentRoute.isNullOrBlank()) {
            analyticsManager.logScreenView(currentRoute.substringBefore("/"))
        }
        if (currentRoute == ROUTE_HOME && !hasAttemptedAutoSignIn) {
            hasAttemptedAutoSignIn = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    adminDashboardViewModel.onAuthStateChangedManually()
                    scope.launch {
                        adminAnalyticsRepository.syncCurrentUserSession(incrementOpenCount = true)
                        firstOpenTimestampTracker.syncFromAuthenticatedFirestoreIfAvailable()
                        userActivityRepository.recordLogin(markPreviousInterrupted = true)
                    }
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val currentLanguage = settingsUiState.language
    val cacheVersion = settingsUiState.translationCacheVersion
    val translationStatusFor: (KuralEntity) -> TranslationStatus = remember(currentLanguage, cacheVersion) {
        { kural ->
            settingsViewModel.getTranslationStatus(
                language = currentLanguage,
                collectionId = kural.collectionId,
                kuralNumber = kural.kuralNumber
            )
        }
    }

    var activeShareKural by remember { mutableStateOf<KuralEntity?>(null) }

    val shareImageAction: (KuralEntity) -> Unit = remember {
        { kural ->
            activeShareKural = kural
        }
    }

    val shareDashboardImageAction: (KuralEntity) -> Unit = remember {
        { kural ->
       
