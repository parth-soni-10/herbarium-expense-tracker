package com.herbarium.app.ui.nav

import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.herbarium.app.OpenRequest
import com.herbarium.app.di.AppContainer
import com.herbarium.app.ui.screens.add.AddScreen
import com.herbarium.app.ui.screens.accounts.AccountsScreen
import com.herbarium.app.ui.screens.budget.BudgetScreen
import com.herbarium.app.ui.screens.history.HistoryScreen
import com.herbarium.app.ui.screens.home.HomeScreen
import com.herbarium.app.ui.screens.inbox.InboxScreen
import com.herbarium.app.ui.screens.recurring.RecurringScreen
import com.herbarium.app.ui.screens.rewards.RewardsScreen
import com.herbarium.app.ui.screens.scribble.ScribbleScreen
import com.herbarium.app.ui.screens.settings.SettingsScreen

@Composable
fun MainNav(
    container: AppContainer,
    openRequest: OpenRequest? = null,
    sharedText: String = "",
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"

    // A notification, shortcut or share pushes its screen on top of the current one.
    // Home stays underneath on a cold start, so Back always has somewhere to go.
    LaunchedEffect(openRequest?.key) {
        val request = openRequest ?: return@LaunchedEffect
        navController.navigate(request.route) { launchSingleTop = true }
    }
    val hideBar = route.startsWith("add") || route == "budget" || route == "accounts" ||
        route == "recurring" || route == "scribble" || route == "inbox"

    fun go(routeName: String) {
        navController.navigate(routeName) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(spring(stiffness = 520f)) +
                    slideInHorizontally(spring(stiffness = 420f, dampingRatio = 0.9f)) { it / 18 }
            },
            exitTransition = { fadeOut(tween(130)) },
            popEnterTransition = { fadeIn(tween(160)) },
            popExitTransition = {
                fadeOut(tween(130)) +
                    slideOutHorizontally(spring(stiffness = 420f, dampingRatio = 0.9f)) { it / 18 }
            },
        ) {
            composable("home") {
                HomeScreen(
                    container = container,
                    onAdd = { categoryId -> navController.navigate("add?categoryId=$categoryId") },
                    onEdit = { id -> navController.navigate("add?expenseId=$id") },
                    onSeeHistory = { go("history") },
                    onBudget = { navController.navigate("budget") },
                    onRewards = { go("rewards") },
                    onScribble = { navController.navigate("scribble") },
                    onInbox = { go("inbox") },
                )
            }
            composable("history") {
                HistoryScreen(
                    container = container,
                    onEdit = { id -> navController.navigate("add?expenseId=$id") },
                    onAdd = { navController.navigate("add") },
                )
            }
            composable("rewards") { RewardsScreen(container) }
            composable("settings") {
                SettingsScreen(
                    container = container,
                    onAccounts = { navController.navigate("accounts") },
                    onRecurring = { navController.navigate("recurring") },
                )
            }
            composable("accounts") {
                AccountsScreen(container = container, onBack = { navController.popBackStack() })
            }
            composable("recurring") {
                RecurringScreen(container = container, onBack = { navController.popBackStack() })
            }
            composable("scribble") {
                ScribbleScreen(
                    container = container,
                    initialText = sharedText,
                    onDone = { navController.popBackStack() },
                )
            }
            composable("inbox") {
                InboxScreen(container = container, onBack = { navController.popBackStack() })
            }
            composable("budget") {
                BudgetScreen(container = container, onBack = { navController.popBackStack() })
            }
            composable(
                route = "add?expenseId={expenseId}&categoryId={categoryId}",
                arguments = listOf(
                    navArgument("expenseId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("categoryId") { type = NavType.LongType; defaultValue = 0L },
                ),
            ) { backStackEntry ->
                AddScreen(
                    container = container,
                    expenseId = backStackEntry.arguments?.getLong("expenseId") ?: 0L,
                    initialCategoryId = backStackEntry.arguments?.getLong("categoryId") ?: 0L,
                    onDone = { navController.popBackStack() },
                )
            }
        }

        if (!hideBar) {
            HerbBottomBar(
                currentRoute = route,
                onSelect = { go(it) },
                onAdd = { navController.navigate("add") },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
