package com.mevonics.hyperdetect.ui.navigation

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.ScanViewModel
import com.mevonics.hyperdetect.ui.screens.analysis.AnalysisScreen
import com.mevonics.hyperdetect.ui.screens.analysis.AnomalyDetailScreen
import com.mevonics.hyperdetect.ui.screens.analysis.ProcessingScreen
import com.mevonics.hyperdetect.ui.screens.analysis.SpectralDetailScreen
import com.mevonics.hyperdetect.ui.screens.auth.GatewayScreen
import com.mevonics.hyperdetect.ui.screens.auth.LoginScreen
import com.mevonics.hyperdetect.ui.screens.auth.RegisterScreen
import com.mevonics.hyperdetect.ui.screens.home.HomeScreen
import com.mevonics.hyperdetect.ui.screens.history.HistoryScreen
import com.mevonics.hyperdetect.ui.screens.history.NotificationsScreen
import com.mevonics.hyperdetect.ui.screens.knowledge.AnomalyGuideScreen
import com.mevonics.hyperdetect.ui.screens.knowledge.KnowledgeBaseScreen
import com.mevonics.hyperdetect.ui.screens.knowledge.PhysicsScreen
import com.mevonics.hyperdetect.ui.screens.knowledge.SdkReferenceScreen
import com.mevonics.hyperdetect.ui.screens.onboarding.OnboardingScreen
import com.mevonics.hyperdetect.ui.screens.onboarding.SplashScreen
import com.mevonics.hyperdetect.ui.screens.profile.ModelParametersScreen
import com.mevonics.hyperdetect.ui.screens.profile.ModelSelectScreen
import com.mevonics.hyperdetect.ui.screens.profile.PerformanceScreen
import com.mevonics.hyperdetect.ui.screens.profile.ProfileScreen
import com.mevonics.hyperdetect.ui.screens.profile.SettingsScreen
import com.mevonics.hyperdetect.ui.screens.profile.TelemetryScreen
import com.mevonics.hyperdetect.ui.screens.upload.UploadScreen

/**
 * Single-activity navigation graph.
 *
 * The bottom bar is hosted here rather than per-screen so it persists across tab
 * changes and detail pushes without re-composing its state.
 */
@Composable
fun HyperDetectNavHost(
    navController: NavHostController = rememberNavController(),
) {
    val appViewModel: AppViewModel = viewModel()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showChrome = remember(currentRoute) {
        currentRoute != null && CHROMELESS_ROUTES.none { currentRoute.startsWith(it) }
    }
    val selectedTab = BottomTab.forRoute(currentRoute)

    Scaffold(
        containerColor = com.mevonics.hyperdetect.ui.theme.Spectra.Abyss,
        bottomBar = {
            if (showChrome) {
                SpectraBottomBar(
                    selected = selectedTab,
                    onSelect = { tab -> navController.navigateToTab(tab.route) },
                )
            }
        },
    ) { scaffoldPadding ->
        // Only the bottom inset is consumed here; screens draw their own top bar
        // so they can go edge-to-edge behind the status bar.
        val contentPadding = PaddingValues(bottom = scaffoldPadding.calculateBottomPadding())

        Box(
            Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 } },
                exitTransition = { fadeOut(tween(180)) },
                popEnterTransition = { fadeIn(tween(200)) },
                popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(240)) { it / 14 } },
            ) {
                gatewayGraph(navController, appViewModel)
                mainGraph(navController, appViewModel)
                analysisGraph(navController, appViewModel)
                knowledgeGraph(navController)
            }
        }
    }
}

// ---- Graph sections -------------------------------------------------------

private fun NavGraphBuilder.gatewayGraph(nav: NavHostController, app: AppViewModel) {
    composable(Routes.SPLASH) {
        SplashScreen(
            viewModel = app,
            onDestination = { route -> nav.replaceWith(route) },
        )
    }
    composable(Routes.ONBOARDING) {
        OnboardingScreen(
            onFinished = {
                app.completeOnboarding()
                nav.replaceWith(Routes.LOGIN)
            },
        )
    }
    composable(Routes.LOGIN) {
        LoginScreen(
            viewModel = app,
            onAuthenticated = { nav.replaceWith(Routes.HOME) },
            onRegister = { nav.navigate(Routes.REGISTER) },
        )
    }
    composable(Routes.REGISTER) {
        RegisterScreen(
            viewModel = app,
            onAuthenticated = { nav.replaceWith(Routes.HOME) },
            onSignIn = { nav.popBackStack() },
        )
    }
    composable(Routes.GATEWAY) {
        GatewayScreen(
            viewModel = app,
            onUnlocked = { nav.replaceWith(Routes.HOME) },
            onUseAccessKey = { nav.replaceWith(Routes.LOGIN) },
        )
    }
}

private fun NavGraphBuilder.mainGraph(nav: NavHostController, app: AppViewModel) {
    composable(Routes.HOME) {
        HomeScreen(
            viewModel = app,
            onNewScan = { nav.navigateToTab(Routes.UPLOAD) },
            onModelStatus = { nav.navigate(Routes.MODEL_SELECT) },
            onNotifications = { nav.navigate(Routes.NOTIFICATIONS) },
            onProfile = { nav.navigateToTab(Routes.PROFILE) },
            onOpenScan = { id -> nav.navigate(Routes.analysis(id)) },
            onTelemetry = { nav.navigate(Routes.TELEMETRY) },
        )
    }
    composable(Routes.UPLOAD) {
        UploadScreen(
            viewModel = app,
            onAnalyze = { uri -> nav.navigate(Routes.processing(Uri.encode(uri.toString()))) },
            onProfile = { nav.navigateToTab(Routes.PROFILE) },
        )
    }
    composable(Routes.HISTORY) {
        HistoryScreen(
            viewModel = app,
            onOpenScan = { id -> nav.navigate(Routes.analysis(id)) },
            onNotifications = { nav.navigate(Routes.NOTIFICATIONS) },
            onProfile = { nav.navigateToTab(Routes.PROFILE) },
        )
    }
    composable(Routes.PROFILE) {
        ProfileScreen(
            viewModel = app,
            onSettings = { nav.navigate(Routes.SETTINGS) },
            onModelPreferences = { nav.navigate(Routes.MODEL_PARAMS) },
            onKnowledgeBase = { nav.navigate(Routes.KNOWLEDGE) },
            onPerformance = { nav.navigate(Routes.PERFORMANCE) },
            onSignOut = { app.signOut(); nav.replaceWith(Routes.LOGIN) },
        )
    }

    composable(Routes.NOTIFICATIONS) {
        NotificationsScreen(viewModel = app, onBack = { nav.popBackStack() })
    }
    composable(Routes.SETTINGS) {
        SettingsScreen(
            viewModel = app,
            onBack = { nav.popBackStack() },
            onModelParameters = { nav.navigate(Routes.MODEL_PARAMS) },
        )
    }
    composable(Routes.MODEL_SELECT) {
        ModelSelectScreen(viewModel = app, onBack = { nav.popBackStack() })
    }
    composable(Routes.MODEL_PARAMS) {
        ModelParametersScreen(viewModel = app, onBack = { nav.popBackStack() })
    }
    composable(Routes.TELEMETRY) {
        TelemetryScreen(
            viewModel = app,
            onBack = { nav.popBackStack() },
            onPerformance = { nav.navigate(Routes.PERFORMANCE) },
        )
    }
    composable(Routes.PERFORMANCE) {
        PerformanceScreen(viewModel = app, onBack = { nav.popBackStack() })
    }
}

private fun NavGraphBuilder.analysisGraph(nav: NavHostController, app: AppViewModel) {
    composable(
        route = Routes.PROCESSING_ROUTE,
        arguments = listOf(navArgument(Routes.ARG_IMAGE_URI) { type = NavType.StringType }),
    ) { entry ->
        val encoded = entry.arguments?.getString(Routes.ARG_IMAGE_URI).orEmpty()
        val scanViewModel: ScanViewModel = viewModel()
        ProcessingScreen(
            imageUri = Uri.parse(Uri.decode(encoded)),
            appViewModel = app,
            scanViewModel = scanViewModel,
            onComplete = { scanId ->
                app.refreshScans()
                nav.replaceWith(Routes.analysis(scanId), popUpTo = Routes.UPLOAD)
            },
            onCancel = { nav.popBackStack() },
        )
    }

    composable(
        route = Routes.ANALYSIS_ROUTE,
        arguments = listOf(navArgument(Routes.ARG_SCAN_ID) { type = NavType.StringType }),
    ) { entry ->
        val scanId = entry.arguments?.getString(Routes.ARG_SCAN_ID).orEmpty()
        AnalysisScreen(
            scanId = scanId,
            appViewModel = app,
            scanViewModel = viewModel(),
            onBack = { nav.popBackStack() },
            onOpenAnomaly = { nav.navigate(Routes.anomaly(scanId)) },
            onOpenSpectral = { nav.navigate(Routes.spectral(scanId)) },
        )
    }

    composable(
        route = Routes.ANOMALY_ROUTE,
        arguments = listOf(navArgument(Routes.ARG_SCAN_ID) { type = NavType.StringType }),
    ) { entry ->
        AnomalyDetailScreen(
            scanId = entry.arguments?.getString(Routes.ARG_SCAN_ID).orEmpty(),
            appViewModel = app,
            onBack = { nav.popBackStack() },
            onOpenSpectral = { id -> nav.navigate(Routes.spectral(id)) },
        )
    }

    composable(
        route = Routes.SPECTRAL_ROUTE,
        arguments = listOf(navArgument(Routes.ARG_SCAN_ID) { type = NavType.StringType }),
    ) { entry ->
        SpectralDetailScreen(
            scanId = entry.arguments?.getString(Routes.ARG_SCAN_ID).orEmpty(),
            appViewModel = app,
            scanViewModel = viewModel(),
            onBack = { nav.popBackStack() },
        )
    }
}

private fun NavGraphBuilder.knowledgeGraph(nav: NavHostController) {
    composable(Routes.KNOWLEDGE) {
        KnowledgeBaseScreen(
            onBack = { nav.popBackStack() },
            onSdkReference = { nav.navigate(Routes.SDK_REFERENCE) },
            onPhysics = { nav.navigate(Routes.PHYSICS) },
            onAnomalyGuide = { nav.navigate(Routes.ANOMALY_GUIDE) },
        )
    }
    composable(Routes.SDK_REFERENCE) { SdkReferenceScreen(onBack = { nav.popBackStack() }) }
    composable(Routes.PHYSICS) { PhysicsScreen(onBack = { nav.popBackStack() }) }
    composable(Routes.ANOMALY_GUIDE) { AnomalyGuideScreen(onBack = { nav.popBackStack() }) }
}

// ---- Navigation helpers ---------------------------------------------------

/** Replaces the current destination, clearing it from the back stack. */
private fun NavHostController.replaceWith(route: String, popUpTo: String? = null) {
    navigate(route) {
        popUpTo(popUpTo ?: graph.startDestinationId) { inclusive = popUpTo == null }
        launchSingleTop = true
    }
}

/**
 * Tab switching: single-top, state-saving, and never stacking duplicate tabs —
 * pressing back from any tab returns to Home, not through every tab visited.
 */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
