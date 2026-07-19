package com.example.allergenguard

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.allergenguard.ui.history.HistoryScreen
import com.example.allergenguard.ui.launch.LaunchDestination
import com.example.allergenguard.ui.launch.LaunchViewModel
import com.example.allergenguard.ui.onboarding.OnboardingScreen
import com.example.allergenguard.ui.profile.ProfileScreen
import com.example.allergenguard.ui.result.ResultScreen
import com.example.allergenguard.ui.scanner.ScannerScreen

sealed class Screen(val route: String) {
    data object Launch : Screen("launch")
    data object Onboarding : Screen("onboarding")
    data object Scanner : Screen("scanner")
    data object History : Screen("history")
    data object Profile : Screen("profile")
    data object Result : Screen("result/{barcode}?recordHistory={recordHistory}") {
        fun createRoute(barcode: String, recordHistory: Boolean = true) =
            "result/$barcode?recordHistory=$recordHistory"
    }
}

private data class TopLevelDestination(
    val screen: Screen,
    val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Screen.Scanner, R.string.nav_scan, Icons.Default.QrCodeScanner),
    TopLevelDestination(Screen.History, R.string.nav_history, Icons.Default.History),
    TopLevelDestination(Screen.Profile, R.string.nav_profile, Icons.Default.Person)
)

@Composable
fun MainNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = topLevelDestinations.any { it.screen.route == currentRoute }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevelDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.screen.route,
                            onClick = { navController.navigateTopLevel(destination.screen.route) },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(stringResource(destination.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Launch.route,
            modifier = Modifier.padding(contentPadding),
            enterTransition = {
                fadeIn() + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start)
            },
            exitTransition = {
                fadeOut() + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start)
            },
            popEnterTransition = {
                fadeIn() + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End)
            },
            popExitTransition = {
                fadeOut() + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End)
            }
        ) {
            composable(Screen.Launch.route) {
                LaunchRoute(
                    onDestinationReady = { destination ->
                        navController.navigate(destination) {
                            popUpTo(Screen.Launch.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onComplete = {
                        navController.navigate(Screen.Scanner.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Scanner.route) {
                ScannerScreen(
                    onNavigateToResult = { barcode, recordHistory ->
                        navController.navigate(Screen.Result.createRoute(barcode, recordHistory))
                    },
                    onNavigateToProfile = { navController.navigateTopLevel(Screen.Profile.route) }
                )
            }
            composable(Screen.History.route) {
                HistoryScreen(
                    onNavigateToResult = {
                        navController.navigate(Screen.Result.createRoute(it, recordHistory = false))
                    }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen(onNavigateBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.Result.route,
                arguments = listOf(
                    navArgument("barcode") { type = NavType.StringType },
                    navArgument("recordHistory") {
                        type = NavType.BoolType
                        defaultValue = true
                    }
                )
            ) {
                ResultScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onScanNext = {
                        if (!navController.popBackStack(Screen.Scanner.route, false)) {
                            navController.navigateTopLevel(Screen.Scanner.route)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LaunchRoute(
    onDestinationReady: (String) -> Unit,
    viewModel: LaunchViewModel = hiltViewModel()
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    LaunchedEffect(destination) {
        when (destination) {
            LaunchDestination.LOADING -> Unit
            LaunchDestination.ONBOARDING -> onDestinationReady(Screen.Onboarding.route)
            LaunchDestination.SCANNER -> onDestinationReady(Screen.Scanner.route)
        }
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

private fun NavController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(Screen.Scanner.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
