package us.jojonosaur.cctracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import us.jojonosaur.cctracker.navigation.AppNavigation
import us.jojonosaur.cctracker.ui.theme.ExpenseCCTheme
import us.jojonosaur.cctracker.viewmodel.TransactionViewModel

/**
 * Main Activity for the Expense Tracker application.
 *
 * This activity sets up the navigation and ViewModel for the entire app.
 * The app automatically tracks expenses from banking notifications.
 *
 * FEATURES:
 * - Automatic transaction detection from bank notifications
 * - Manual transaction categorization
 * - Transaction search and filtering
 * - Privacy-focused local data storage
 *
 * PERMISSIONS REQUIRED:
 * - Notification Listener Access (must be enabled manually by user)
 *
 * @see BankNotificationListenerService for notification processing
 * @see TransactionViewModel for data management
 */
class MainActivity : ComponentActivity() {

    // ViewModel for managing transaction data
    private val viewModel: TransactionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ExpenseCCTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    // Main navigation graph
                    AppNavigation(
                        navController = navController,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}
