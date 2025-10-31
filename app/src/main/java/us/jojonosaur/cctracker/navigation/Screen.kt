package us.jojonosaur.cctracker.navigation

/**
 * Sealed class representing the navigation routes in the app.
 */
sealed class Screen(val route: String) {
    object Transactions : Screen("transactions")
    object Settings : Screen("settings")
    object BankAppSelection : Screen("bank_app_selection")
    object CustomRegex : Screen("custom_regex/{packageName}/{appName}") {
        fun createRoute(packageName: String, appName: String) =
            "custom_regex/$packageName/$appName"
    }
    object CardManagement : Screen("card_management")
}

