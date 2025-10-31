package us.jojonosaur.cctracker.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.NavType
import us.jojonosaur.cctracker.ui.screens.BankAppSelectionScreen
import us.jojonosaur.cctracker.ui.screens.CardManagementScreen
import us.jojonosaur.cctracker.ui.screens.CustomRegexScreen
import us.jojonosaur.cctracker.ui.screens.SettingsScreen
import us.jojonosaur.cctracker.ui.screens.TransactionsScreen
import us.jojonosaur.cctracker.viewmodel.TransactionViewModel

/**
 * Navigation graph for the application.
 * Defines the navigation structure between different screens.
 */
@Composable
fun AppNavigation(
    navController: NavHostController,
    viewModel: TransactionViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Transactions.route
    ) {
        composable(Screen.Transactions.route) {
            TransactionsScreen(
                viewModel = viewModel,
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToBankAppSelection = {
                    navController.navigate(Screen.BankAppSelection.route)
                },
                onNavigateToCardManagement = {
                    navController.navigate(Screen.CardManagement.route)
                }
            )
        }

        composable(Screen.BankAppSelection.route) {
            BankAppSelectionScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onConfigureRegex = { packageName, appName ->
                    navController.navigate(Screen.CustomRegex.createRoute(packageName, appName))
                }
            )
        }

        composable(
            route = Screen.CustomRegex.route,
            arguments = listOf(
                navArgument("packageName") { type = NavType.StringType },
                navArgument("appName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val packageName = backStackEntry.arguments?.getString("packageName") ?: ""
            val appName = backStackEntry.arguments?.getString("appName") ?: ""
            CustomRegexScreen(
                packageName = packageName,
                appName = appName,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.CardManagement.route) {
            CardManagementScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

