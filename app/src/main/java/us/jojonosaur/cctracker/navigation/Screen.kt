package us.jojonosaur.cctracker.navigation

/**
 * Sealed class representing the navigation routes in the app.
 */
sealed class Screen(val route: String) {
    object Transactions : Screen("transactions")
    object Settings : Screen("settings")
    object BankAppSelection : Screen("bank_app_selection")
}

