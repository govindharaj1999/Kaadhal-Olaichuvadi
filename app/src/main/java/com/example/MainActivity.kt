package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.example.analytics.AdminAnalyticsRepository
import com.example.analytics.AnalyticsManager
import com.example.audio.attemptAutoSignIn
import com.example.audio.onGoogleSignInClicked
import com.example.audio.signOutGoogle
import com.example.data.AppContainer
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.share.KuralImageSharer
import com.example.share.KuralShareTemplate
import com.example.ui.AdminDashboardViewModel
import com.example.ui.KuralDetailUiState
import com.example.ui.KuralViewModel
import com.example.ui.ReflectionViewModel
import com.example.ui.SectionUiState
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KuralReaderScreen
import com.example.ui.screens.ReflectionScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SectionKuralsScreen
import com.example.ui.screens.SettingsScreen
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeScreen
import com.aistudio.kaadhalolai.tvmkqz.features.qrcode.QrCodeViewModel
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_FAVOURITES = "favourites"
private const val ROUTE_REFLECTION = "reflection"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_QR_CODE = "qr_code"
private const val ROUTE_ADMIN_DASHBOARD = "admin_dashboard"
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
    TopLevelTab(ROUTE_REFLECTION, R.string.nav_reflection, Icons.Filled.AutoAwesome, "nav_reflection")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                factory = KuralViewModel.Factory(appContainer.kuralRepository)
            )
            val reflectionViewModel: ReflectionViewModel = viewModel()
            val adminDashboardViewModel: AdminDashboardViewModel = viewModel(
                factory = AdminDashboardViewModel.Factory(appContainer.adminAnalyticsRepository)
            )
            val qrCodeViewModel: QrCodeViewModel = viewModel(
                factory = QrCodeViewModel.Factory(appContainer.qrCodeRepository)
            )

            KaadhalOlaichuvadiTheme {
                KaadhalOlaichuvadiApp(
                    kuralViewModel = kuralViewModel,
                    reflectionViewModel = reflectionViewModel,
                    adminDashboardViewModel = adminDashboardViewModel,
                    qrCodeViewModel = qrCodeViewModel,
                    analyticsManager = appContainer.analyticsManager,
                    adminAnalyticsRepository = appContainer.adminAnalyticsRepository
                )
            }
        }
    }
}

@Composable
private fun KaadhalOlaichuvadiApp(
    kuralViewModel: KuralViewModel,
    reflectionViewModel: ReflectionViewModel,
    adminDashboardViewModel: AdminDashboardViewModel,
    qrCodeViewModel: QrCodeViewModel,
    analyticsManager: AnalyticsManager,
    adminAnalyticsRepository: AdminAnalyticsRepository
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showTopLevelNav = TOP_LEVEL_TABS.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Log privacy-minimal app launch / first_open (works for Play & directly shared APKs)
    LaunchedEffect(Unit) {
        analyticsManager.recordAppLaunch()
        // Non-blocking silent Google Sign-In attempt; offline reading of all 2,660 verses never waits for auth
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                adminDashboardViewModel.onAuthStateChangedManually()
                scope.launch {
                    adminAnalyticsRepository.syncCurrentUserSession(incrementOpenCount = true)
                }
            },
            onUnauthenticated = {},
            scope = scope
        )
    }

    // Track screen views cleanly in Firebase Analytics
    val currentRoute = currentDestination?.route
    LaunchedEffect(currentRoute) {
        if (!currentRoute.isNullOrBlank()) {
            analyticsManager.logScreenView(currentRoute.substringBefore("/"))
        }
    }

    val shareImageAction: (KuralEntity) -> Unit = remember(context, scope, snackbarHostState) {
        { kural ->
            scope.launch {
                val result = KuralImageSharer.shareKuralAsImage(context, kural)
                if (result.isFailure) {
                    snackbarHostState.showSnackbar(context.getString(R.string.msg_share_error))
                }
            }
        }
    }

    val shareDashboardImageAction: (KuralEntity) -> Unit = remember(context, scope, snackbarHostState) {
        { kural ->
            scope.launch {
                val result = KuralImageSharer.shareDashboardAsImage(context, kural)
                if (result.isFailure) {
                    snackbarHostState.showSnackbar(context.getString(R.string.msg_share_error))
                }
            }
        }
    }

    val copyKuralAction: (KuralEntity) -> Unit = remember(context, scope, snackbarHostState) {
        { kural ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = KuralShareTemplate.buildShareText(context, kural)
            clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.msg_copied_kural))
            }
        }
    }

    val navigateTab: (String) -> Unit = remember(navController) {
        { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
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
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == tab.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
                            )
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
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == tab.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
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

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .then(contentInsetsModifier)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        enterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
                        exitTransition = { fadeOut(animationSpec = tween(durationMillis = 140)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
                        popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 140)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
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
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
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
                                onShareImage = shareImageAction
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
                                onShareImage = shareImageAction
                            )
                        }

                        composable(ROUTE_REFLECTION) {
                            val reflectionPrompt by reflectionViewModel.promptText.collectAsStateWithLifecycle()
                            val reflectionState by reflectionViewModel.uiState.collectAsStateWithLifecycle()

                            ReflectionScreen(
                                promptText = reflectionPrompt,
                                uiState = reflectionState,
                                onPromptChange = reflectionViewModel::updatePrompt,
                                onSubmit = reflectionViewModel::submitUserQuery,
                                onClear = {
                                    reflectionViewModel.updatePrompt("")
                                    reflectionViewModel.clearReflection()
                                }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            val adminUiState by adminDashboardViewModel.uiState.collectAsStateWithLifecycle()

                            SettingsScreen(
                                adminAccessState = adminUiState.accessState,
                                onBack = { navController.popBackStack() },
                                onOpenAbout = { navController.navigate(ROUTE_ABOUT) },
                                onOpenAdminDashboard = { navController.navigate(ROUTE_ADMIN_DASHBOARD) },
                                onOpenQrCode = { navController.navigate(ROUTE_QR_CODE) }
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
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_ADMIN_DASHBOARD) {
                            val adminUiState by adminDashboardViewModel.uiState.collectAsStateWithLifecycle()

                            AdminDashboardScreen(
                                uiState = adminUiState,
                                onBack = { navController.popBackStack() },
                                onGoogleSignIn = {
                                    adminDashboardViewModel.setSigningIn(true)
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            adminDashboardViewModel.onAuthStateChangedManually()
                                            scope.launch {
                                                adminAnalyticsRepository.syncCurrentUserSession(incrementOpenCount = true)
                                            }
                                        },
                                        onAuthError = { message ->
                                            adminDashboardViewModel.setAuthError(message)
                                        },
                                        onAuthCancelled = {
                                            adminDashboardViewModel.setSigningIn(false)
                                        },
                                        scope = scope
                                    )
                                },
                                onSignOut = {
                                    signOutGoogle(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = {
                                            adminDashboardViewModel.onAuthStateChangedManually()
                                        }
                                    )
                                },
                                onRefresh = adminDashboardViewModel::refreshStats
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

                            SectionKuralsScreen(
                                section = section,
                                kurals = sectionKurals,
                                onBack = { navController.popBackStack() },
                                onOpenKural = { kuralNumber ->
                                    navController.navigate("reader/${collection.id}/$kuralNumber")
                                },
                                onToggleFavourite = kuralViewModel::toggleFavourite,
                                onShareImage = shareImageAction,
                                isLoading = isLoadingSection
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
                                    reflectionViewModel.reflectOnKural(selectedKural)
                                    navigateTab(ROUTE_REFLECTION)
                                },
                                isLoading = isLoadingKural
                            )
                        }
                    }
                }
            }
        }
    }
}
