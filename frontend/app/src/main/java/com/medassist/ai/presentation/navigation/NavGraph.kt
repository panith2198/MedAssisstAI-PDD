package com.medassist.ai.presentation.navigation

import android.app.Activity
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.navigation.navigation
import com.medassist.ai.data.local.preferences.TokenManager
import com.medassist.ai.data.local.preferences.UserPreferences
import com.medassist.ai.presentation.auth.login.LoginScreen
import com.medassist.ai.presentation.auth.login.LoginViewModel
import com.medassist.ai.presentation.auth.register.RegisterScreen
import com.medassist.ai.presentation.auth.register.RegisterViewModel
import com.medassist.ai.presentation.chat.ChatScreen
import com.medassist.ai.presentation.chat.ChatViewModel
import com.medassist.ai.presentation.history.HistoryScreen
import com.medassist.ai.presentation.history.HistoryViewModel
import com.medassist.ai.presentation.home.HomeScreen
import com.medassist.ai.presentation.home.HomeViewModel
import com.medassist.ai.presentation.labreport.LabReportResultScreen
import com.medassist.ai.presentation.labreport.LabReportUploadScreen
import com.medassist.ai.presentation.labreport.LabReportViewModel
import com.medassist.ai.presentation.onboarding.OnboardingScreen
import com.medassist.ai.presentation.onboarding.OnboardingViewModel
import com.medassist.ai.presentation.profile.ProfileScreen
import com.medassist.ai.presentation.profile.ProfileViewModel
import com.medassist.ai.presentation.settings.SettingsScreen
import com.medassist.ai.presentation.settings.SettingsViewModel
import com.medassist.ai.presentation.splash.SplashScreen
import com.medassist.ai.presentation.symptom.SymptomInputScreen
import com.medassist.ai.presentation.symptom.SymptomResultScreen
import com.medassist.ai.presentation.symptom.SymptomViewModel
import com.medassist.ai.presentation.analytics.AnalyticsScreen
import com.medassist.ai.presentation.diet.DietSuggestionScreen
import com.medassist.ai.presentation.diet.DietTrackerScreen
import com.medassist.ai.presentation.medication.MedicationReminderScreen
import com.medassist.ai.presentation.notification.NotificationScreen
import com.medassist.ai.presentation.theme.*

@Composable
fun NavGraph(
    userPreferences: UserPreferences,
    tokenManager: TokenManager,
    isLoggedIn: Boolean,
    modifier: Modifier = Modifier,
    startDestination: String = NavRoutes.Splash.route
) {
    val navController = rememberNavController()
    val isDark = isSystemInDarkTheme()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Verify if bottom bar should show for this route
    val showBottomBar = currentRoute in listOf(
        NavRoutes.Home.route,
        NavRoutes.SymptomInput.route,
        NavRoutes.LabUpload.route,
        NavRoutes.Chat.route,
        NavRoutes.History.route
    )

    // SpringSmooth: Position animation spring spec for the selection indicator
    val springSmooth = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )

    // Transitions specs
    val standardEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(350)) + fadeIn(animationSpec = tween(350))
    }
    val standardExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(350)) + fadeOut(animationSpec = tween(350))
    }
    val standardPopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(200)) + fadeIn(animationSpec = tween(200))
    }
    val standardPopExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(200)) + fadeOut(animationSpec = tween(200))
    }

    val modalEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideInVertically(initialOffsetY = { it }, animationSpec = tween(350)) + fadeIn(animationSpec = tween(350))
    }
    val modalExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutVertically(targetOffsetY = { it }, animationSpec = tween(350)) + fadeOut(animationSpec = tween(350))
    }

    LaunchedEffect(isLoggedIn) {
        val currentDest = navController.currentDestination?.route
        // Prevent navigating during Splash or Onboarding
        if (currentDest == NavRoutes.Splash.route || currentDest == NavRoutes.Onboarding.route) {
            return@LaunchedEffect
        }
        if (isLoggedIn) {
            navController.navigate("MainGraph") {
                popUpTo(0) { inclusive = true }
            }
        } else {
            navController.navigate("AuthGraph") {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = if (isDark) MedSurfaceDark else MedSurface,
                    tonalElevation = 8.dp
                ) {
                    BottomNavItems.forEach { item ->
                        val selected = if (item.route == NavRoutes.Chat.route) {
                            currentRoute?.startsWith("chat") == true
                        } else {
                            currentRoute == item.route
                        }

                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                val destinationRoute = if (item.route == NavRoutes.Chat.route) {
                                    NavRoutes.Chat.createRoute(null)
                                } else {
                                    item.route
                                }

                                val isCurrentRouteChat = currentRoute?.startsWith("chat") == true
                                val isTargetRouteChat = item.route == NavRoutes.Chat.route
                                val hasChatArgs = navBackStackEntry?.arguments?.getString("conversationId") != null ||
                                        navBackStackEntry?.arguments?.getString("referenceId") != null
                                
                                val shouldNavigate = if (isCurrentRouteChat && isTargetRouteChat) {
                                    hasChatArgs
                                } else {
                                    currentRoute != item.route
                                }

                                if (shouldNavigate) {
                                    navController.navigate(destinationRoute) {
                                        popUpTo(NavRoutes.Home.route) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = !isTargetRouteChat
                                    }
                                }
                            },
                            icon = {
                                val scale by animateFloatAsState(
                                    targetValue = if (selected) 1.22f else 1.0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "tabIconScale"
                                )
                                Crossfade(
                                    targetState = selected,
                                    animationSpec = tween(150),
                                    label = "iconCrossfade"
                                ) { isSelected ->
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.contentDescription,
                                        tint = if (isSelected) MedPrimary else if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MedPrimary else if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = if (isDark) MedSurfaceVariantDark else MedPrimaryContainer
                            )
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(paddingValues),
            enterTransition = { fadeIn(animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) }
        ) {
            // Splash Screen
            composable(
                route = NavRoutes.Splash.route,
                exitTransition = standardExit
            ) {
                SplashScreen(
                    userPreferences = userPreferences,
                    tokenManager = tokenManager,
                    onNavigateNext = { route ->
                        navController.navigate(route) {
                            popUpTo(NavRoutes.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            // Onboarding Screen
            composable(
                route = NavRoutes.Onboarding.route,
                enterTransition = standardEnter,
                exitTransition = standardExit,
                popEnterTransition = standardPopEnter,
                popExitTransition = standardPopExit
            ) {
                val viewModel: OnboardingViewModel = hiltViewModel()
                OnboardingScreen(
                    viewModel = viewModel,
                    onFinish = {
                        navController.navigate("AuthGraph") {
                            popUpTo(NavRoutes.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            // Auth Graph
            navigation(
                startDestination = NavRoutes.Login.route,
                route = "AuthGraph"
            ) {
                composable(
                    route = NavRoutes.Login.route,
                    enterTransition = standardEnter,
                    exitTransition = standardExit,
                    popEnterTransition = standardPopEnter,
                    popExitTransition = standardPopExit
                ) {
                    val viewModel: LoginViewModel = hiltViewModel()
                    LoginScreen(
                        viewModel = viewModel,
                        onNavigateToRegister = {
                            navController.navigate(NavRoutes.Register.route)
                        },
                        onNavigateToHome = {
                            navController.navigate(NavRoutes.Home.route) {
                                popUpTo("AuthGraph") { inclusive = true }
                            }
                        }
                    )
                }

                composable(
                    route = NavRoutes.Register.route,
                    enterTransition = standardEnter,
                    exitTransition = standardExit,
                    popEnterTransition = standardPopEnter,
                    popExitTransition = standardPopExit
                ) {
                    val viewModel: RegisterViewModel = hiltViewModel()
                    RegisterScreen(
                        viewModel = viewModel,
                        onNavigateToLogin = {
                            navController.navigate(NavRoutes.Login.route) {
                                popUpTo(NavRoutes.Register.route) { inclusive = true }
                            }
                        },
                        onNavigateToHome = {
                            navController.navigate(NavRoutes.Home.route) {
                                popUpTo("AuthGraph") { inclusive = true }
                            }
                        }
                    )
                }
            }

            // Main Graph
            navigation(
                startDestination = NavRoutes.Home.route,
                route = "MainGraph"
            ) {
                composable(
                    route = NavRoutes.Home.route,
                    enterTransition = standardEnter,
                    exitTransition = standardExit,
                    popEnterTransition = standardPopEnter,
                    popExitTransition = standardPopExit,
                    deepLinks = listOf(
                        navDeepLink { uriPattern = "medassist://home" }
                    )
                ) {
                    val viewModel: HomeViewModel = hiltViewModel()
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateToSymptomInput = { navController.navigate(NavRoutes.SymptomInput.route) },
                        onNavigateToLabUpload = { navController.navigate(NavRoutes.LabUpload.route) },
                        onNavigateToChat = { convId ->
                            navController.navigate(NavRoutes.Chat.createRoute(convId))
                        },
                        onNavigateToSymptomResult = { checkId ->
                            navController.navigate(NavRoutes.SymptomResult.createRoute(checkId))
                        },
                        onNavigateToLabResult = { reportId ->
                            navController.navigate(NavRoutes.LabResult.createRoute(reportId))
                        },
                        onNavigateToProfile = { navController.navigate(NavRoutes.Profile.route) },
                        onNavigateToSettings = { navController.navigate(NavRoutes.Settings.route) },
                        onNavigateToHistory = {
                            navController.navigate(NavRoutes.History.route) {
                                popUpTo(NavRoutes.Home.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateToAnalytics = { navController.navigate(NavRoutes.Analytics.route) },
                        onNavigateToDietSuggestion = { navController.navigate(NavRoutes.DietSuggestion.route) },
                        onNavigateToDietTracker = { navController.navigate(NavRoutes.DietTracker.route) },
                        onNavigateToMedicationReminder = { navController.navigate(NavRoutes.MedicationReminder.route) },
                        onNavigateToNotifications = { navController.navigate(NavRoutes.Notifications.route) }
                    )
                }

                composable(
                    route = NavRoutes.SymptomInput.route,
                    enterTransition = modalEnter,
                    exitTransition = modalExit,
                    popEnterTransition = modalEnter,
                    popExitTransition = modalExit
                ) {
                    val viewModel: SymptomViewModel = hiltViewModel()
                    SymptomInputScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToResult = { checkId ->
                            navController.navigate(NavRoutes.SymptomResult.createRoute(checkId))
                        }
                    )
                }

                composable(
                    route = NavRoutes.SymptomResult.route,
                    arguments = listOf(navArgument("checkId") { type = NavType.StringType }),
                    enterTransition = standardEnter,
                    exitTransition = standardExit,
                    popEnterTransition = standardPopEnter,
                    popExitTransition = standardPopExit,
                    deepLinks = listOf(
                        navDeepLink { uriPattern = "medassist://symptom_result/{checkId}" }
                    )
                ) { backStackEntry ->
                    val checkId = backStackEntry.arguments?.getString("checkId") ?: ""
                    val viewModel: SymptomViewModel = hiltViewModel()
                    SymptomResultScreen(
                        checkId = checkId,
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onStartConsultation = { refId ->
                            navController.navigate(
                                NavRoutes.Chat.createRoute(conversationId = null, contextType = "symptom", referenceId = refId)
                            )
                        }
                    )
                }

                composable(
                    route = NavRoutes.LabUpload.route,
                    enterTransition = modalEnter,
                    exitTransition = modalExit,
                    popEnterTransition = modalEnter,
                    popExitTransition = modalExit
                ) {
                    val viewModel: LabReportViewModel = hiltViewModel()
                    LabReportUploadScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToResult = { reportId ->
                            navController.navigate(NavRoutes.LabResult.createRoute(reportId))
                        }
                    )
                }

                composable(
                    route = NavRoutes.LabResult.route,
                    arguments = listOf(navArgument("reportId") { type = NavType.StringType }),
                    enterTransition = standardEnter,
                    exitTransition = standardExit,
                    popEnterTransition = standardPopEnter,
                    popExitTransition = standardPopExit,
                    deepLinks = listOf(
                        navDeepLink { uriPattern = "medassist://lab_result/{reportId}" }
                    )
                ) { backStackEntry ->
                    val reportId = backStackEntry.arguments?.getString("reportId") ?: ""
                    val viewModel: LabReportViewModel = hiltViewModel()
                    LabReportResultScreen(
                        reportId = reportId,
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onStartConsultation = { refId ->
                            navController.navigate(
                                NavRoutes.Chat.createRoute(conversationId = null, contextType = "lab", referenceId = refId)
                            )
                        }
                    )
                }

                composable(
                    route = NavRoutes.Chat.route,
                    arguments = listOf(
                        navArgument("conversationId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("contextType") {
                            type = NavType.StringType
                            defaultValue = "general"
                        },
                        navArgument("referenceId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                    enterTransition = standardEnter,
                    exitTransition = standardExit,
                    popEnterTransition = standardPopEnter,
                    popExitTransition = standardPopExit,
                    deepLinks = listOf(
                        navDeepLink {
                            uriPattern = "medassist://chat?conversationId={conversationId}&contextType={contextType}&referenceId={referenceId}"
                        }
                    )
                ) { backStackEntry ->
                    val conversationId = backStackEntry.arguments?.getString("conversationId")
                    val contextType = backStackEntry.arguments?.getString("contextType") ?: "general"
                    val referenceId = backStackEntry.arguments?.getString("referenceId")
                    val viewModel: ChatViewModel = hiltViewModel()
                    ChatScreen(
                        conversationId = conversationId,
                        contextType = contextType,
                        referenceId = referenceId,
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NavRoutes.History.route,
                    enterTransition = standardEnter,
                    exitTransition = standardExit,
                    popEnterTransition = standardPopEnter,
                    popExitTransition = standardPopExit
                ) {
                    val viewModel: HistoryViewModel = hiltViewModel()
                    HistoryScreen(
                        viewModel = viewModel,
                        onNavigateToSymptomResult = { checkId ->
                            navController.navigate(NavRoutes.SymptomResult.createRoute(checkId))
                        },
                        onNavigateToLabResult = { reportId ->
                            navController.navigate(NavRoutes.LabResult.createRoute(reportId))
                        },
                        onNavigateToChat = { convId ->
                            navController.navigate(NavRoutes.Chat.createRoute(convId))
                        }
                    )
                }

                composable(
                    route = NavRoutes.Profile.route,
                    enterTransition = modalEnter,
                    exitTransition = modalExit,
                    popEnterTransition = modalEnter,
                    popExitTransition = modalExit
                ) {
                    val viewModel: ProfileViewModel = hiltViewModel()
                    ProfileScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NavRoutes.Settings.route,
                    enterTransition = modalEnter,
                    exitTransition = modalExit,
                    popEnterTransition = modalEnter,
                    popExitTransition = modalExit
                ) {
                    val viewModel: SettingsViewModel = hiltViewModel()
                    SettingsScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NavRoutes.Analytics.route,
                    enterTransition = standardEnter,
                    exitTransition = standardExit
                ) {
                    AnalyticsScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NavRoutes.DietSuggestion.route,
                    enterTransition = standardEnter,
                    exitTransition = standardExit
                ) {
                    DietSuggestionScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NavRoutes.DietTracker.route,
                    enterTransition = standardEnter,
                    exitTransition = standardExit
                ) {
                    DietTrackerScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NavRoutes.MedicationReminder.route,
                    enterTransition = standardEnter,
                    exitTransition = standardExit
                ) {
                    MedicationReminderScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NavRoutes.Notifications.route,
                    enterTransition = standardEnter,
                    exitTransition = standardExit
                ) {
                    NotificationScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
