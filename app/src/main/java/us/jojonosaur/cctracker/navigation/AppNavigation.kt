package us.jojonosaur.cctracker.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import us.jojonosaur.cctracker.ui.screens.BankAppSelectionScreen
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
                }
            )
        }

        composable(Screen.BankAppSelection.route) {
            BankAppSelectionScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

