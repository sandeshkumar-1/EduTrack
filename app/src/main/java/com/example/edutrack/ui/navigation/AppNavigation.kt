package com.example.edutrack.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.edutrack.EduTrackApp
import com.example.edutrack.ui.screens.DashboardScreen
import com.example.edutrack.ui.screens.HistoryScreen
import com.example.edutrack.ui.screens.SessionDetailScreen
import com.example.edutrack.ui.screens.SessionFormScreen
import com.example.edutrack.ui.screens.StatsScreen
import com.example.edutrack.ui.screens.SubjectScreen

/** All route strings in one place; arguments are appended with helper functions. */
object Routes {
    const val DASHBOARD = "dashboard"
    const val HISTORY = "history"
    const val STATS = "stats"
    const val SUBJECTS = "subjects"

    const val ARG_SESSION_ID = "sessionId"
    const val DETAIL = "session/{$ARG_SESSION_ID}"
    const val FORM = "form?$ARG_SESSION_ID={$ARG_SESSION_ID}"

    fun detail(id: Long) = "session/$id"
    fun form(id: Long? = null) = if (id == null) "form" else "form?$ARG_SESSION_ID=$id"
}

private data class TopLevel(
    val route: String,
    val label: String,
    val selected: ImageVector,
    val unselected: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevel(Routes.DASHBOARD, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopLevel(Routes.HISTORY, "History", Icons.Filled.History, Icons.Outlined.History),
    TopLevel(Routes.STATS, "Progress", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    TopLevel(Routes.SUBJECTS, "Subjects", Icons.Filled.School, Icons.Outlined.School),
)

@Composable
fun EduTrackRoot() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val messenger = (LocalContext.current.applicationContext as EduTrackApp).container.messenger

    // Every CRUD operation posts a message here; show it as a Snackbar (User Feedback requirement).
    LaunchedEffect(messenger) {
        messenger.messages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = topLevelDestinations.any { tl -> destination?.hierarchy?.any { it.route == tl.route } == true }
    val showFab = destination?.route == Routes.DASHBOARD || destination?.route == Routes.HISTORY

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    topLevelDestinations.forEach { tl ->
                        val selected = destination?.hierarchy?.any { it.route == tl.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navController.navigateTopLevel(tl.route) },
                            icon = { Icon(if (selected) tl.selected else tl.unselected, tl.label) },
                            label = { Text(tl.label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showFab) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(Routes.form()) },
                    icon = { Icon(Icons.Filled.Add, null) },
                    text = { Text("Log session") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { innerPadding ->
        AppNavHost(navController, innerPadding)
    }
}

@Composable
private fun AppNavHost(navController: NavHostController, padding: PaddingValues) {
    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
        modifier = Modifier.padding(padding),
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() },
    ) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onAddSession = { navController.navigate(Routes.form()) },
                onOpenSession = { navController.navigate(Routes.detail(it)) },
                onOpenSubjects = { navController.navigateTopLevel(Routes.SUBJECTS) },
                onOpenHistory = { navController.navigateTopLevel(Routes.HISTORY) },
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(
                onOpenSession = { navController.navigate(Routes.detail(it)) },
                onAddSession = { navController.navigate(Routes.form()) },
            )
        }
        composable(Routes.STATS) { StatsScreen() }
        composable(Routes.SUBJECTS) { SubjectScreen() }

        // Navigation argument: required Long id.
        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument(Routes.ARG_SESSION_ID) { type = NavType.LongType }),
        ) {
            SessionDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.form(it)) },
            )
        }

        // Navigation argument: optional Long id (-1 = "add" mode, otherwise "edit" mode).
        composable(
            route = Routes.FORM,
            arguments = listOf(
                navArgument(Routes.ARG_SESSION_ID) { type = NavType.LongType; defaultValue = -1L }
            ),
        ) {
            SessionFormScreen(
                onBack = { navController.popBackStack() },
                onGoToSubjects = {
                    navController.popBackStack()
                    navController.navigateTopLevel(Routes.SUBJECTS)
                },
            )
        }
    }
}

/** Bottom-bar navigation: single top, keep each tab's state when switching. */
private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
