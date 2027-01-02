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
import androidx.compose.material3.SnackbarDuration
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
import com.aistudio.kaadhalolai.tvmkqz.AppConfigRepository
import com.aistudio.kaadhalolai.tvmkqz.AppLiveConfig
import com.aistudio.kaadhalolai.tvmkqz.AutoWelcomeVoiceEffect
import com.aistudio.kaadhalolai.tvmkqz.GoldDustParticles
import com.aistudio.kaadhalolai.tvmkqz.LiveGrandBackground
import com.aistudio.kaadhalolai.tvmkqz.TamilWelcomeSpeaker
import com.aistudio.kaadhalolai.tvmkqz.features.welcome.KaadhalAppWithStartGate
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding

private const val ROUTE_START_GATE = "start_gate"
private const val ROUTE_GRAND_LAUNCH = "grand_launch"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_KIDS_STORIES = "kids_stories"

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
        com.aistudio.kaadhalolai.tvmkqz.UpdateChecker.checkForUpdate(this, BuildConfig.VERSION_CODE)
   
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
                    androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
                                        var liveTime by remember { mutableStateOf("") }
                var liveDate by remember { mutableStateOf("") }
                LaunchedEffect(Unit) {
                    val timeFmt = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
                    val dateFmt = SimpleDateFormat("dd-MM-yyyy • EEEE", Locale.getDefault())
                    while (true) {
                        val now = Date()
                        liveTime = timeFmt.format(now)
                        liveDate = dateFmt.format(now)
                        delay(1000L)
                    }
                }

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
                                        val isNewYearPeriod = remember {
                val cal = java.util.Calendar.getInstance()
                val year = cal.get(java.util.Calendar.YEAR)
                val month = cal.get(java.util.Calendar.MONTH)
                val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
                year == 2027 && month == java.util.Calendar.JANUARY && day in 1..10
            }
            var showNewYear by remember { mutableStateOf(isNewYearPeriod) }
            var showNameFirstTime by remember { mutableStateOf(isNewYearPeriod) }
            NewYearFireworksOverlay(
                show = showNewYear,
                ownerName = if (showNameFirstTime) "Govindharaj" else "",
                onFinished = {
                    showNameFirstTime = false // முதல் முறைக்குப் பிறகு பெயர் வராது, பட்டாசு மட்டும் வெடிக்கும்
                    showNewYear = false
                }
                )
                            Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 8.dp, end = 12.dp)
                        .background(Color(0x99000000), shape = RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = liveTime,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = liveDate,
                        color = Color(0xFFFFE4B5),
                        fontSize = 10.sp
                    )
                }

            
            
    
        }

                        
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
    val liveConfig by remember(context) {
        AppConfigRepository.observeConfig(context)
    }.collectAsStateWithLifecycle(initialValue = AppLiveConfig())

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
            activeShareKural = kural
        }
    }

    val copyKuralAction: (KuralEntity) -> Unit = remember(context, scope, snackbarHostState, currentLanguage, cacheVersion, userActivityRepository) {
        { kural ->
            val entry = (settingsViewModel.getTranslationStatus(
                language = currentLanguage,
                collectionId = kural.collectionId,
                kuralNumber = kural.kuralNumber
            ) as? TranslationStatus.Available)?.entry
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = KuralShareTemplate.buildShareText(
                context = context,
                kural = kural,
                language = currentLanguage,
                translation = entry
            )
            clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
            scope.launch {
                // Privacy guarantee: passes ONLY Kural metadata, NEVER clipboard text
                userActivityRepository.recordKuralCopy(kural)
            }
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.msg_copied_kural))
            }
        }
    }

    val navigateTab: (String) -> Unit = remember(navController) {
        { route ->
            if (route == ROUTE_AI_CHAT) {
                navController.navigate(ROUTE_AI_CHAT) {
                    launchSingleTop = true
                }
            } else {
                navController.navigate(route) {
                    popUpTo(ROUTE_HOME) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    val olaColors = com.example.ui.theme.LocalOlaichuvadiColors.current
                    val navBrush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = if (olaColors.isDark) {
                            listOf(
                                androidx.compose.ui.graphics.Color(0xFF1D0D3B),
                                androidx.compose.ui.graphics.Color(0xFF2D1147),
                                androidx.compose.ui.graphics.Color(0xFF181943)
                            )
                        } else {
                            listOf(
                                androidx.compose.ui.graphics.Color(0xFFFFF7FD),
                                androidx.compose.ui.graphics.Color(0xFFF6ECFF),
                                androidx.compose.ui.graphics.Color(0xFFEFF4FF)
                            )
                        }
                    )
                    androidx.compose.material3.Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        shadowElevation = 10.dp,
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(
                            width = 0.9.dp,
                            color = olaColors.goldLeaf.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.background(
                            brush = navBrush,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                    ) {
                        NavigationBar(
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            tonalElevation = 0.dp
                        ) {
                            TOP_LEVEL_TABS.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == tab.route
                                } == true
                                val tabLabel = if (tab.route == ROUTE_AI_CHAT) {
                                    stringResource(tab.labelRes)
                                } else {
                                    tab.labelFor(uiStrings)
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tabLabel
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) {
                                                androidx.compose.ui.text.font.FontWeight.Bold
                                            } else {
                                                androidx.compose.ui.text.font.FontWeight.Medium
                                            }
                                        )
                                    },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        selectedIconColor = androidx.compose.ui.graphics.Color.White,
                                        selectedTextColor = if (olaColors.isDark) olaColors.goldBright else olaColors.magenta,
                                        indicatorColor = olaColors.magenta,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavigationRail) {
                    val olaColors = com.example.ui.theme.LocalOlaichuvadiColors.current
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == tab.route
                            } == true
                            val tabLabel = if (tab.route == ROUTE_AI_CHAT) {
                                stringResource(tab.labelRes)
                            } else {
                                tab.labelFor(uiStrings)
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                    selectedIconColor = androidx.compose.ui.graphics.Color.White,
                                    selectedTextColor = if (olaColors.isDark) olaColors.goldBright else olaColors.magenta,
                                    indicatorColor = olaColors.magenta,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                val contentInsetsModifier = if (useNavigationRail && showTopLevelNav) {
                    Modifier
                        .displayCutoutPadding()
                        .navigationBarsPadding()
                } else {
                    Modifier
                }

                LiveGrandBackground(
                    bgImageUrl = liveConfig.bgImageUrl,
                    backgroundPhotoBase64 = liveConfig.backgroundPhotoBase64,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .then(
                            if (!liveConfig.hasBackgroundPhoto) {
                                Modifier.background(MaterialTheme.colorScheme.background)
                            } else {
                                Modifier
                            }
                        )
                        .then(contentInsetsModifier)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_START_GATE,
                        enterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
                        exitTransition = { fadeOut(animationSpec = tween(durationMillis = 140)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
                        popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 140)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (!liveConfig.hasBackgroundPhoto) {
                                    Modifier.background(MaterialTheme.colorScheme.background)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        composable(ROUTE_START_GATE) {
                            LaunchedEffect(Unit) {
                                BirthdayStore.ensureLoaded(context)
                            }
                            AutoWelcomeVoiceEffect()
                            val allBirthdays by BirthdayStore.entries.collectAsStateWithLifecycle()
                            val todayDdMm = remember { BirthdayDateMatcher.formatTodayDdMm() }
                            val todayCount = remember(allBirthdays, todayDdMm) {
                                BirthdayDateMatcher.filterMatchingToday(allBirthdays, todayDdMm).size
                            }
                            var skippedInitialAudioCallback by remember { mutableStateOf(false) }
                            val welcomeSpeaker = remember(context) { TamilWelcomeSpeaker(context) }
                            DisposableEffect(welcomeSpeaker) {
                                onDispose { welcomeSpeaker.stopAndRelease() }
                            }
                            Box(modifier = Modifier.fillMaxSize()) {
                                KaadhalAppWithStartGate(
                                    onStartClicked = {
                                        welcomeSpeaker.stop()
                                        navController.navigate(ROUTE_HOME) {
                                            popUpTo(ROUTE_START_GATE) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onPlayWelcomeAudio = {
                                        if (!skippedInitialAudioCallback) {
                                            skippedInitialAudioCallback = true
                                        } else {
                                            welcomeSpeaker.speak("காதல் திருக்குறளுக்கு உங்களை அன்போடு வரவேற்பதில் மகிழ்ச்சி")
                                        }
                                        analyticsManager.logScreenView("welcome_audio_triggered")
                                    },
                                    onOpenCalendar = {
                                        welcomeSpeaker.stop()
                                        navController.navigate(ROUTE_CALENDAR)
                                    },
                                    todayBirthdaysCount = todayCount
                                )
                                GoldDustParticles()
                            }
                        }

                        composable(ROUTE_GRAND_LAUNCH) {
                            GrandLaunchScreen(
                                onConfirm = {
                                    navController.navigate(ROUTE_HOME) {
                                        popUpTo(ROUTE_GRAND_LAUNCH) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(ROUTE_CALENDAR) {
                            LaunchedEffect(Unit) {
                                BirthdayStore.ensureLoaded(context)
                            }
                            val allBirthdays by BirthdayStore.entries.collectAsStateWithLifecycle()
                            var selectedBirthdayPhotoUri by remember { mutableStateOf<android.net.Uri?>(null) }
                            var birthdayStatusMessage by remember { mutableStateOf<String?>(null) }
                            val birthdayPhotoPicker = rememberLauncherForActivityResult(
                                contract = ActivityResultContracts.PickVisualMedia()
                            ) { uri ->
                                if (uri != null && isOwnerAuthorizedNow()) {
                                    selectedBirthdayPhotoUri = uri
                                }
                            }
                            val calendarDay = remember {
                                TamilCalendarRepository.getDay(BirthdayDateMatcher.formatDisplayDateKey())
                            }
                            TamilCalendarAndBirthdayScreen(
                                calendarDay = calendarDay,
                                allBirthdays = allBirthdays,
                                isAuthorizedAdmin = isUserSignedIn && isOwnerAuthorizedNow(),
                                onBack = { navController.popBackStack() },
                                onPickBirthdayPhoto = {
                                    if (isOwnerAuthorizedNow()) {
                                        birthdayPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                },
                                selectedPhotoUri = selectedBirthdayPhotoUri,
                                onClearSelectedPhoto = { selectedBirthdayPhotoUri = null },
                                onAddBirthday = { name, dateDdMm, wish ->
                                    if (isOwnerAuthorizedNow()) {
                                        val ownerEmail = runCatching {
                                            safeFirebaseAuth(context)?.currentUser?.email
                                        }.getOrNull().orEmpty()
                                        scope.launch {
                                            val result = BirthdayStore.addEntry(
                                                context = context,
                                                name = name,
                                                dateDdMm = dateDdMm,
                                                wishMessage = wish,
                                                photoUri = selectedBirthdayPhotoUri,
                                                createdByEmail = ownerEmail
                                            )
                                            result.onSuccess {
                                                selectedBirthdayPhotoUri = null
                                                birthdayStatusMessage = context.getString(R.string.birthday_saved_msg)
                                            }.onFailure { err ->
                                                birthdayStatusMessage = err.localizedMessage
                                                    ?: context.getString(R.string.msg_share_error)
                                            }
                                        }
                                    }
                                },
                                onDeleteBirthday = { entryId ->
                                    if (isOwnerAuthorizedNow()) {
                                        BirthdayStore.deleteEntry(context, entryId)
                                        birthdayStatusMessage = context.getString(R.string.birthday_deleted_msg)
                                    }
                                },
                                adminStatusMessage = birthdayStatusMessage
                            )
                        }
composable(ROUTE_KIDS_STORIES) {
    com.aistudio.kaadhalolai.tvmkqz.features.kids_stories.KidsStoriesScreen(
        onBack = { navController.popBackStack() }
    )
}

                        composable(ROUTE_HOME) {
                            val activeCollection by kuralViewModel.activeCollection.collectAsStateWithLifecycle()
                            val collectionCounts by kuralViewModel.collectionCounts.collectAsStateWithLifecycle()
                            val dailyKural by kuralViewModel.dailyKural.collectAsStateWithLifecycle()
                            val activeSectionCounts by kuralViewModel.activeSectionCounts.collectAsStateWithLifecycle()
                            val isInitializing by kuralViewModel.isInitializing.collectAsStateWithLifecycle()

                            HomeScreen(
                                activeCollection = activeCollection,
                                collectionCounts = collectionCounts,
                                dailyKural = dailyKural,
                                sectionCounts = activeSectionCounts,
                                onSelectCollection = kuralViewModel::selectCollection,
                                onOpenSection = { section ->
                                    navController.navigate("section/${section.collection.id}/${section.id}")
                                },
                                onOpenKural = { collection, kuralNumber ->
                                    navController.navigate("reader/${collection.id}/$kuralNumber")
                                },
                                onToggleFavourite = kuralViewModel::toggleFavourite,
                                onShareDailyImage = shareDashboardImageAction,
                                isLoadingDaily = isInitializing,
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                onOpenWebsite = { navController.navigate(ROUTE_OFFICIAL_WEBSITE) },
                                onOpenAiChat = { navController.navigate(ROUTE_AI_CHAT) },
                                onOpenKidsStories = { navController.navigate(ROUTE_KIDS_STORIES) },
                                
                                onOpenCalendar = { navController.navigate(ROUTE_CALENDAR) },
                                selectedLanguage = currentLanguage,
                                dailyTranslationStatus = dailyKural?.let(translationStatusFor)
                                    ?: TranslationStatus.OriginalTamil
                            )
                        }

                        composable(ROUTE_SEARCH) {
                            val activeCollection by kuralViewModel.activeCollection.collectAsStateWithLifecycle()
                            val collectionCounts by kuralViewModel.collectionCounts.collectAsStateWithLifecycle()
                            val searchQuery by kuralViewModel.searchQuery.collectAsStateWithLifecycle()
                            val searchUiState by kuralViewModel.searchUiState.collectAsStateWithLifecycle()

                            SearchScreen(
                                activeCollection = activeCollection,
                                collectionCounts = collectionCounts,
                                query = searchQuery,
                                searchUiState = searchUiState,
                                onSelectCollection = kuralViewModel::selectCollection,
                                onQueryChange = kuralViewModel::updateSearchQuery,
                                onOpenKural = { collection, kuralNumber ->
                                    navController.navigate("reader/${collection.id}/$kuralNumber")
                                },
                                onToggleFavourite = kuralViewModel::toggleFavourite,
                                onShareImage = shareImageAction,
                                selectedLanguage = currentLanguage,
                                translationStatusFor = translationStatusFor,
                                onOpenAiChat = { navController.navigate(ROUTE_AI_CHAT) }
                            )
                        }

                        composable(ROUTE_FAVOURITES) {
                            val activeCollection by kuralViewModel.activeCollection.collectAsStateWithLifecycle()
                            val collectionCounts by kuralViewModel.collectionCounts.collectAsStateWithLifecycle()
                            val favouriteKurals by kuralViewModel.favouriteKurals.collectAsStateWithLifecycle()

                            FavouritesScreen(
                                activeCollection = activeCollection,
                                collectionCounts = collectionCounts,
                                favourites = favouriteKurals,
                                onSelectCollection = kuralViewModel::selectCollection,
                                onOpenKural = { collection, kuralNumber ->
                                    navController.navigate("reader/${collection.id}/$kuralNumber")
                                },
                                onToggleFavourite = kuralViewModel::toggleFavourite,
                                onShareImage = shareImageAction,
                                selectedLanguage = currentLanguage,
                                translationStatusFor = translationStatusFor
                            )
                        }

                        composable(ROUTE_REFLECTION) {
                            val reflectionPrompt by reflectionViewModel.promptText.collectAsStateWithLifecycle()
                            val reflectionState by reflectionViewModel.uiState.collectAsStateWithLifecycle()

                            ReflectionScreen(
                                promptText = reflectionPrompt,
                                uiState = reflectionState,
                                onPromptChange = reflectionViewModel::updatePrompt,
                                onSubmit = { reflectionViewModel.submitUserQuery(currentLanguage) },
                                onClear = {
                                    reflectionViewModel.updatePrompt("")
                                    reflectionViewModel.clearReflection()
                                },
                                onRetry = { reflectionViewModel.retryLastQuery(currentLanguage) },
                                onOpenAiChat = { navController.navigate(ROUTE_AI_CHAT) }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            val adminUiState by adminDashboardViewModel.uiState.collectAsStateWithLifecycle()

                            SettingsScreen(
                                adminAccessState = adminUiState.accessState,
                                onBack = { navController.popBackStack() },
                                onOpenAbout = { navController.navigate(ROUTE_ABOUT) },
                                onOpenAdminDashboard = {
                                    if (isOwnerAuthorizedNow()) {
                                        navController.navigate(ROUTE_ADMIN_DASHBOARD)
                                    }
                                },
                                onOpenQrCode = { navController.navigate(ROUTE_QR_CODE) },
                                onOpenPrivacyPolicy = { navController.navigate(ROUTE_PRIVACY_POLICY) },
                                onOpenWebsite = { navController.navigate(ROUTE_OFFICIAL_WEBSITE) },
                                selectedLanguage = settingsUiState.language,
                                kaadhalTranslationAvailableCount = settingsUiState.kaadhalTranslationAvailableCount,
                                thiruvalluvarTranslationAvailableCount = settingsUiState.thiruvalluvarTranslationAvailableCount,
                                onSelectLanguage = settingsViewModel::setLanguage,
                                selectedFontScale = settingsUiState.fontScale,
                                onSelectFontScale = settingsViewModel::setFontScale,
                                selectedThemeMode = settingsUiState.themeMode,
                                onSelectThemeMode = settingsViewModel::setThemeMode,
                                isUserSignedIn = isUserSignedIn,
                                currentUserLabel = currentUserLabel,
                                isSigningIn = isSettingsSigningIn,
                                authErrorMessage = settingsAuthErrorMessage,
                                onDismissAuthError = { settingsAuthErrorMessage = null },
                                onSignIn = {
                                    settingsAuthErrorMessage = null
                                    isSettingsSigningIn = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isSettingsSigningIn = false
                                            settingsAuthErrorMessage = null
                                            val user = runCatching { safeFirebaseAuth(context)?.currentUser }.getOrNull()
                                            isUserSignedIn = user != null
                                            currentUserLabel = if (user != null) {
                                                val safeName = UserDisplayNameResolver.sanitizeForStorage(user.displayName)
                                                val pid = PseudonymousIdGenerator.fromUid(user.uid)
                                                if (safeName.isNotEmpty()) "$safeName ($pid)" else pid
                                            } else {
                                                ""
                                            }
                                            adminDashboardViewModel.onAuthStateChangedManually()
                                            scope.launch {
                                                runCatching {
                                                    adminAnalyticsRepository.syncCurrentUserSession(incrementOpenCount = true)
                                                    firstOpenTimestampTracker.syncFromAuthenticatedFirestoreIfAvailable()
                                                    userActivityRepository.recordLogin(markPreviousInterrupted = true)
                                                }
                                            }
                                        },
                                        onAuthError = { message ->
                                            isSettingsSigningIn = false
                                            settingsAuthErrorMessage = message
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = message,
                                                    duration = SnackbarDuration.Long,
                                                    withDismissAction = true
                                                )
                                            }
                                        },
                                        onAuthCancelled = {
                                            isSettingsSigningIn = false
                                        },
                                        onAuthCancelledWithDetails = { details ->
                                            isSettingsSigningIn = false
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = details,
                                                    duration = SnackbarDuration.Long,
                                                    withDismissAction = true
                                                )
                                            }
                                        },
                                        scope = scope
                                    )
                                },
                                onSignOut = {
                                    settingsAuthErrorMessage = null
                                    isSettingsSigningIn = false
                                    performIndividualLogout(true)
                                },
                                firstOpenTimestampMs = firstOpenTimestampMs
                            )
                        }

                        composable(ROUTE_PRIVACY_POLICY) {
                            PrivacyPolicyScreen(
                                onBack = { navController.popBackStack() },
                                onOpenWebsite = { navController.navigate(ROUTE_OFFICIAL_WEBSITE) }
                            )
                        }

                        composable(ROUTE_QR_CODE) {
                            val qrUiState by qrCodeViewModel.uiState.collectAsStateWithLifecycle()

                            QrCodeScreen(
                                uiState = qrUiState,
                                onBack = { navController.popBackStack() },
                                onUrlInputChange = qrCodeViewModel::onUrlInputChange,
                                onSaveAndGenerate = qrCodeViewModel::saveAndGenerateQr,
                                onRegenerate = qrCodeViewModel::regenerateQr
                            )
                        }

                        composable(ROUTE_ABOUT) {
                            AboutScreen(
                                onBack = { navController.popBackStack() },
                                onOpenWebsite = { navController.navigate(ROUTE_OFFICIAL_WEBSITE) }
                            )
                        }

                        composable(ROUTE_OFFICIAL_WEBSITE) {
                            OfficialWebsiteScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_AI_CHAT) {
                            val aiChatState by kaadhalAiViewModel.uiState.collectAsStateWithLifecycle()
                            KaadhalAiScreen(
                                uiState = aiChatState,
                                selectedLanguage = currentLanguage,
                                onBack = { navController.popBackStack() },
                                onInputChange = kaadhalAiViewModel::updateInput,
                                onSend = { kaadhalAiViewModel.sendCurrentInput(currentLanguage) },
                                onSendSuggestion = { prompt ->
                                    kaadhalAiViewModel.sendSuggestedPrompt(prompt, currentLanguage)
                                },
                                onRetry = { kaadhalAiViewModel.retryLastMessage(currentLanguage) },
                                onClearChat = kaadhalAiViewModel::clearChat,
                                onAttachImage = kaadhalAiViewModel::attachImageFromUri,
                                onRemoveAttachedImage = kaadhalAiViewModel::clearAttachedImage,
                                onGenerateCard = { messageId ->
                                    kaadhalAiViewModel.generateCardForMessage(messageId, currentLanguage)
                                },
                                onSaveCard = kaadhalAiViewModel::saveCardToGallery,
                                onShareCard = { messageId ->
                                    kaadhalAiViewModel.shareCard(messageId, currentLanguage)
                                }
                            )
                        }

                        composable(ROUTE_ADMIN_DASHBOARD) {
                            val adminUiState by adminDashboardViewModel.uiState.collectAsStateWithLifecycle()
                            val canAccessAdmin = isUserSignedIn &&
                                adminUiState.accessState is AdminAccessState.Authorized &&
                                isOwnerAuthorizedNow()
                            if (!canAccessAdmin) {
                                LaunchedEffect(adminUiState.accessState, isUserSignedIn) {
                                    navController.popBackStack()
                                }
                                return@composable
                            }
                            var ownerActionMessage by remember { mutableStateOf<String?>(null) }
                            var signatureStatusMessage by remember { mutableStateOf<String?>(null) }
                            val pickSignatureImageLauncher = rememberLauncherForActivityResult(
                                contract = ActivityResultContracts.PickVisualMedia()
                            ) { selectedUri ->
                                if (selectedUri != null && isOwnerAuthorizedNow()) {
                                    scope.launch {
                                        val res = ShareSignatureStore.saveSignatureImageFromUri(context, selectedUri)
                                        signatureStatusMessage = if (res.isSuccess) {
                                            context.getString(R.string.admin_signature_image_saved_msg)
                                        } else {
                                            res.exceptionOrNull()?.localizedMessage
                                                ?: context.getString(R.string.msg_share_error)
                                        }
                                    }
                                }
                            }
                            val saveApkLauncher = rememberLauncherForActivityResult(
                                contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
                            ) { targetUri ->
                                if (targetUri != null) {
                                    scope.launch {
                                        val res = adminDashboardViewModel.saveDownloadedApkToUri(targetUri)
                                        ownerActionMessage = if (res.isSuccess) {
                                            context.getString(R.string.owner_install_saved_msg)
                                        } else {
                                            res.exceptionOrNull()?.localizedMessage
                                                ?: context.getString(R.string.owner_install_open_error)
                                        }
                                    }
                                }
                            }

                            AdminDashboardScreen(
                                uiState = adminUiState,
                                onBack = { navController.popBackStack() },
                                onGoogleSignIn = {
                                    adminDashboardViewModel.setSigningIn(true)
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            ownerActionMessage = null
                                            adminDashboardViewModel.onAuthStateChangedManually()
                                            scope.launch {
                                                adminAnalyticsRepository.syncCurrentUserSession(incrementOpenCount = true)
                                                firstOpenTimestampTracker.syncFromAuthenticatedFirestoreIfAvailable()
                                                userActivityRepository.recordLogin(markPreviousInterrupted = true)
                                            }
                                        },
                                        onAuthError = { message ->
                                            adminDashboardViewModel.setAuthError(message)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = message,
                                                    duration = SnackbarDuration.Long,
                                                    withDismissAction = true
                                                )
                                            }
                                        },
                                        onAuthCancelled = {
                                            adminDashboardViewModel.setSigningIn(false)
                                        },
                                        onAuthCancelledWithDetails = { details ->
                                            adminDashboardViewModel.setSigningIn(false)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = details,
                                                    duration = SnackbarDuration.Long,
                                                    withDismissAction = true
                                                )
                                            }
                                        },
                                        scope = scope
                                    )
                                },
                                onSignOut = {
                                    ownerActionMessage = null
                                    performIndividualLogout(true)
                                    navController.popBackStack()
                                },
                                onRefresh = adminDashboardViewModel::refreshStats,
                                onRefreshOwnerRelease = adminDashboardViewModel::refreshOwnerRelease,
                                onDownloadOwnerApk = { release ->
                                    ownerActionMessage = null
                                    adminDashboardViewModel.downloadOwnerApk(release)
                                },
                                onOpenDownloadedApk = {
                                    val opened = adminDashboardViewModel.openDownloadedApk(context)
                                    if (opened.isFailure) {
                                        ownerActionMessage = context.getString(R.string.owner_install_open_error)
                                    }
                                },
                                onSaveDownloadedApk = { fileName ->
                                    saveApkLauncher.launch(fileName)
                                },
                                onRefreshActivity = adminDashboardViewModel::refreshActivity,
                                onUpdateActivityFilter = adminDashboardViewModel::updateActivityFilter,
                                onResetActivityFilter = adminDashboardViewModel::resetActivityFilter,
                                onSaveRetentionPolicy = adminDashboardViewModel::saveRetentionPolicy,
                                ownerActionMessage = ownerActionMessage,
                                onOpenTranslationManager = {
                                    if (adminUiState.accessState is AdminAccessState.Authorized) {
                                        translationBatchManager.syncProgressFromCache()
                                        navController.navigate(ROUTE_ADMIN_TRANSLATIONS)
                                    }
                                },
                                onSaveSignatureText = { newText ->
                                    if (isOwnerAuthorizedNow()) {
                                        ShareSignatureStore.saveSignatureText(context, newText)
                                        signatureStatusMessage = context.getString(R.string.admin_signature_saved_msg)
                                    }
                                },
                                onPickSignatureImage = {
                                    if (isOwnerAuthorizedNow()) {
                                        pickSignatureImageLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                },
                                onRemoveSignatureImage = {
                                    if (isOwnerAuthorizedNow()) {
                                        ShareSignatureStore.clearSignatureImage(context)
                                        signatureStatusMessage = context.getString(R.string.admin_signature_image_removed_msg)
                                    }
                                },
                                onClearAllSignature = {
                                    if (isOwnerAuthorizedNow()) {
                                        ShareSignatureStore.clearAll(context)
                                        signatureStatusMessage = context.getString(R.string.admin_signature_cleared_msg)
                                    }
                                },
                                signatureStatusMessage = signatureStatusMessage,
                                liveConfig = liveConfig
                            )
                        }

                        composable(ROUTE_ADMIN_TRANSLATIONS) {
                            val adminUiState by adminDashboardViewModel.uiState.collectAsStateWithLifecycle()
                            val canAccessAdmin = isUserSignedIn &&
                                adminUiState.accessState is AdminAccessState.Authorized &&
                                isOwnerAuthorizedNow()
                            if (!canAccessAdmin) {
                                LaunchedEffect(adminUiState.accessState, isUserSignedIn) {
                                    navController.popBackStack()
                                }
                                return@composable
                            }
                            val managerState by translationBatchManager.uiState.collectAsStateWithLifecycle()
                            AdminTranslationManagerScreen(
                                uiState = managerState,
                                onBack = { navController.popBackStack() },
                                onSelectCollection = translationBatchManager::selectCollection,
                                onSync = translationBatchManager::syncProgressFromCache,
                                onUpdateBudget = { maxPerRun, dailyLimit ->
                                    translationBatchManager.updateBudgetConfig(maxPerRun, dailyLimit)
                                },
                                onConfirmStart = { language, collection ->
                                    translationBatchManager.startRun(
                                        language = language,
                                        collection = collection,
                                        userConfirmed = true
                                    )
                                },
                                onPause = translationBatchManager::pause,
                                onResume = translationBatchManager::resume,
                                onCancel = translationBatchManager::cancel,
                                onClearFailures = translationBatchManager::clearFailuresForTarget,
                                onExportZip = {
                                    scope.launch {
                                        val result = translationBatchManager.exportZipBundle()
                                        result.onSuccess { (zipFile, _) ->
                                            runCatching {
                                                val intent = translationGenerationStore.createShareIntent(zipFile)
                                                context.startActivity(
                                                    Intent.createChooser(intent, "Export 16 Translation JSON Files")
                                                )
                                            }.onFailure { err ->
                                                snackbarHostState.showSnackbar(
                                                    err.localizedMessage ?: "Unable to share translation ZIP."
                                                )
                                            }
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar(
                                                err.localizedMessage ?: "Export failed."
                                            )
                                        }
                                    }
                                }
                            )
                        }

                        composable(
                            route = ROUTE_SECTION,
                            arguments = listOf(
                                navArgument("collectionId") { type = NavType.StringType },
                                navArgument("sectionId") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val collectionId = backStackEntry.arguments?.getString("collectionId")
                                ?: KuralCollection.ORIGINAL_KAADHAL.id
                            val collection = KuralCollection.fromId(collectionId)
                            val sectionId = backStackEntry.arguments?.getString("sectionId")
                                ?: KuralSection.ORIG_KAADHAL.id
                            val section = KuralSection.fromId(sectionId)
                            val sectionStateFlow = remember(collection.id, section.id) {
                                kuralViewModel.observeSectionUiState(collection, section)
                            }
                            val sectionUiState by sectionStateFlow.collectAsStateWithLifecycle()
                            val sectionKurals = (sectionUiState as? SectionUiState.Loaded)?.kurals.orEmpty()
                            val isLoadingSection = sectionUiState is SectionUiState.Loading

                            val batchState by settingsViewModel.batchTranslationState.collectAsStateWithLifecycle()

                            SectionKuralsScreen(
                                section = section,
                                kurals = sectionKurals,
                                onBack = { navController.popBackStack() },
                                onOpenKural = { kuralNumber ->
                                    navController.navigate("reader/${collection.id}/$kuralNumber")
                                },
                                onToggleFavourite = kuralViewModel::toggleFavourite,
                                onShareImage = shareImageAction,
                                isLoading = isLoadingSection,
                                selectedLanguage = currentLanguage,
                                translationStatusFor = translationStatusFor,
                                batchTranslationState = batchState,
                                onTranslateBatch = { list ->
                                    settingsViewModel.translateMissingBatch(currentLanguage, list)
                                }
                            )
                        }

                        composable(
                            route = ROUTE_READER,
                            arguments = listOf(
                                navArgument("collectionId") { type = NavType.StringType },
                                navArgument("kuralNumber") { type = NavType.IntType }
                            )
                        ) { backStackEntry ->
                            val collectionId = backStackEntry.arguments?.getString("collectionId")
                                ?: KuralCollection.ORIGINAL_KAADHAL.id
                            val collection = KuralCollection.fromId(collectionId)
                            val kuralNumber = backStackEntry.arguments?.getInt("kuralNumber") ?: 1
                            val kuralDetailFlow = remember(collection.id, kuralNumber) {
                                kuralViewModel.observeKuralDetailUiState(collection, kuralNumber)
                            }
                            val kuralDetailState by kuralDetailFlow.collectAsStateWithLifecycle()
                            val kural = (kuralDetailState as? KuralDetailUiState.Found)?.kural
                            val isLoadingKural = kuralDetailState is KuralDetailUiState.Loading

                            val section = remember(kural?.sectionId) {
                                kural?.let { KuralSection.fromId(it.sectionId) }
                            }
                            val sectionKuralsFlow = remember(collection.id, section?.id) {
                                if (section == null) null
                                else kuralViewModel.observeSectionKurals(collection, section)
                            }
                            val sectionKurals = if (sectionKuralsFlow != null) {
                                sectionKuralsFlow.collectAsStateWithLifecycle().value
                            } else {
                                emptyList()
                            }
                            val currentIndex = sectionKurals.indexOfFirst { it.kuralNumber == kuralNumber }
                            val prevNumber = if (currentIndex > 0) {
                                sectionKurals[currentIndex - 1].kuralNumber
                            } else null
                            val nextNumber = if (currentIndex in 0 until sectionKurals.lastIndex) {
                                sectionKurals[currentIndex + 1].kuralNumber
                            } else null

                            val actionStates by settingsViewModel.translationActionStates.collectAsStateWithLifecycle()
                            val actionKey = settingsViewModel.translationActionKey(
                                language = currentLanguage,
                                collectionId = collection.id,
                                kuralNumber = kuralNumber
                            )
                            val actionState = actionStates[actionKey] ?: KuralTranslationActionState.Idle
                            val translationStatus = remember(currentLanguage, collection.id, kuralNumber, cacheVersion) {
                                settingsViewModel.getTranslationStatus(
                                    language = currentLanguage,
                                    collectionId = collection.id,
                                    kuralNumber = kuralNumber
                                )
                            }

                            KuralReaderScreen(
                                collection = collection,
                                kural = kural,
                                previousKuralNumber = prevNumber,
                                nextKuralNumber = nextNumber,
                                onBack = { navController.popBackStack() },
                                onNavigateToKural = { targetNumber ->
                                    navController.navigate("reader/${collection.id}/$targetNumber") {
                                        popUpTo(backStackEntry.destination.id) { inclusive = true }
                                    }
                                },
                                onToggleFavourite = kuralViewModel::toggleFavourite,
                                onShareImage = shareImageAction,
                                onCopyKural = copyKuralAction,
                                onDeepReflection = { selectedKural ->
                                    reflectionViewModel.reflectOnKural(selectedKural, currentLanguage)
                                    navigateTab(ROUTE_REFLECTION)
                                },
                                isLoading = isLoadingKural,
                                selectedLanguage = currentLanguage,
                                translationStatus = translationStatus,
                                translationActionState = actionState,
                                onTranslateKural = if (kural != null && currentLanguage != AppLanguage.TAMIL) {
                                    { settingsViewModel.translateKural(currentLanguage, kural) }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
            }
        }

        activeShareKural?.let { selectedKural ->
            val shareEntry = remember(selectedKural, currentLanguage, cacheVersion) {
                (settingsViewModel.getTranslationStatus(
                    language = currentLanguage,
                    collectionId = selectedKural.collectionId,
                    kuralNumber = selectedKural.kuralNumber
                ) as? TranslationStatus.Available)?.entry
            }
            SocialShareBottomSheet(
                kural = selectedKural,
                websiteUrl = KuralShareTemplate.OFFICIAL_WEBSITE_URL,
                language = currentLanguage,
                translation = shareEntry,
                onDismiss = { activeShareKural = null },
                onFeedback = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onKuralShareInitiated = { sharedKural ->
                    scope.launch { userActivityRepository.recordKuralShareInitiated(sharedKural) }
                },
                onKuralCopied = { copiedKural ->
                    scope.launch { userActivityRepository.recordKuralCopy(copiedKural) }
                }
            )
        }
    }
}
