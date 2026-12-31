package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.SafetyGuideId
import com.example.ui.checker.ScamCheckerViewModel
import com.example.ui.navigation.SafeBuddyRoutes
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SafetyGuideScreen
import com.example.ui.screens.ScamCheckerScreen
import com.example.ui.theme.SafeBuddyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SafeBuddyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    SafeBuddyApp()
                }
            }
        }
    }
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(
        route = SafeBuddyRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
    ),
    TopLevelDestination(
        route = SafeBuddyRoutes.CHECKER,
        labelRes = R.string.nav_checker,
        selectedIcon = Icons.Filled.Shield,
        unselectedIcon = Icons.Outlined.Shield,
        testTag = "nav_checker",
    ),
    TopLevelDestination(
        route = SafeBuddyRoutes.HELP,
        labelRes = R.string.nav_help,
        selectedIcon = Icons.AutoMirrored.Filled.HelpOutline,
        unselectedIcon = Icons.AutoMirrored.Outlined.HelpOutline,
        testTag = "nav_help",
    ),
)

@Composable
fun SafeBuddyApp(
    navController: NavHostController = rememberNavController(),
    checkerViewModel: ScamCheckerViewModel = viewModel(factory = ScamCheckerViewModel.Factory),
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val checkerState by checkerViewModel.state.collectAsStateWithLifecycle()

    val isSelected: (String) -> Boolean = { route ->
        when (route) {
            SafeBuddyRoutes.HOME -> currentRoute == SafeBuddyRoutes.HOME ||
                currentRoute == SafeBuddyRoutes.GUIDE_PATTERN
            else -> currentRoute == route
        }
    }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    TOP_LEVEL_DESTINATIONS.forEach { dest ->
                        val selected = isSelected(dest.route)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = {
                                Text(text = stringResource(dest.labelRes))
                            },
                            modifier = Modifier.testTag(dest.testTag),
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    SafeBuddyNavHost(
                        navController = navController,
                        checkerState = checkerState,
                        checkerViewModel = checkerViewModel,
                        onNavigateToChecker = { navigateTopLevel(SafeBuddyRoutes.CHECKER) },
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = isSelected(dest.route)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(dest.labelRes))
                                },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                SafeBuddyNavHost(
                    navController = navController,
                    checkerState = checkerState,
                    checkerViewModel = checkerViewModel,
                    onNavigateToChecker = { navigateTopLevel(SafeBuddyRoutes.CHECKER) },
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun SafeBuddyNavHost(
    navController: NavHostController,
    checkerState: com.example.ui.checker.ScamCheckerScreenState,
    checkerViewModel: ScamCheckerViewModel,
    onNavigateToChecker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = SafeBuddyRoutes.HOME,
        modifier = modifier.fillMaxSize(),
    ) {
        composable(SafeBuddyRoutes.HOME) {
            HomeScreen(
                onOpenChecker = onNavigateToChecker,
                onQuickCheckSample = { sample ->
                    checkerViewModel.selectSample(sample, autoCheck = true)
                    onNavigateToChecker()
                },
                onOpenGuide = { guideId ->
                    navController.navigate(SafeBuddyRoutes.guideRoute(guideId.routeId))
                },
            )
        }

        composable(SafeBuddyRoutes.CHECKER) {
            ScamCheckerScreen(
                state = checkerState,
                onMessageChanged = checkerViewModel::onMessageChanged,
                onSelectSample = { sample ->
                    checkerViewModel.selectSample(sample, autoCheck = true)
                },
                onPasteAndCheck = checkerViewModel::pasteAndCheck,
                onCheckMessage = checkerViewModel::checkMessage,
                onClear = checkerViewModel::clearAll,
            )
        }

        composable(
            route = SafeBuddyRoutes.GUIDE_PATTERN,
            arguments = listOf(navArgument("guideId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val guideId = SafetyGuideId.fromRouteId(backStackEntry.arguments?.getString("guideId"))
            SafetyGuideScreen(
                guideId = guideId,
                onBack = { navController.popBackStack() },
                onOpenChecker = onNavigateToChecker,
            )
        }

        composable(SafeBuddyRoutes.HELP) {
            HelpScreen()
        }
    }
}
