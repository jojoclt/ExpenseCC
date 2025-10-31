package us.jojonosaur.cctracker.utils

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import us.jojonosaur.cctracker.data.InstalledApp

/**
 * Utility for managing installed applications.
 */
object AppUtils {

    /**
     * Get all installed apps on the device (excluding system apps by default).
     *
     * @param context Application context
     * @param includeSystemApps Whether to include system apps
     * @return List of installed applications
     */
    fun getInstalledApps(
        context: Context,
        includeSystemApps: Boolean = false
    ): List<InstalledApp> {
        val packageManager = context.packageManager
        val packages = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)

        return packages
            .filter { appInfo ->
                // Filter out system apps unless explicitly requested
                includeSystemApps || (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0
            }
            .mapNotNull { appInfo ->
                try {
                    InstalledApp(
                        packageName = appInfo.packageName,
                        appName = packageManager.getApplicationLabel(appInfo).toString(),
                        icon = packageManager.getApplicationIcon(appInfo)
                    )
                } catch (e: Exception) {
                    null
                }
            }
            .sortedBy { it.appName.lowercase() }
    }

    /**
     * Get apps that are likely banking/financial apps based on keywords.
     *
     * @param context Application context
     * @return List of potential banking apps
     */
    fun getSuggestedBankingApps(context: Context): List<InstalledApp> {
        val bankingKeywords = listOf(
            "bank", "banking", "pay", "payment", "wallet", "finance", "financial",
            "credit", "card", "money", "transaction", "upi", "bhim", "paytm"
        )

        return getInstalledApps(context, includeSystemApps = false)
            .filter { app ->
                val searchText = "${app.appName} ${app.packageName}".lowercase()
                bankingKeywords.any { keyword -> searchText.contains(keyword) }
            }
    }

    /**
     * Common known banking app package names for quick selection.
     */
    val knownBankingApps = mapOf(
        // Indian Banks
        "com.sbi.lotusintouch" to "SBI",
        "com.csam.icici.bank.imobile" to "ICICI Bank",
        "com.snapwork.hdfc" to "HDFC Bank",
        "net.one97.paytm" to "Paytm",
        "com.phonepe.app" to "PhonePe",
        "com.google.android.apps.nbu.paisa.user" to "Google Pay",
        "in.amazon.mShop.android.shopping" to "Amazon Pay",
        "com.axis.mobile" to "Axis Bank",
        "com.infrasoft.kotak" to "Kotak Bank",
        "com.yesbank" to "Yes Bank",

        // International Banks
        "com.chase.sig.android" to "Chase",
        "com.bankofamerica.mobile" to "Bank of America",
        "com.wellsfargo.mobile.android" to "Wells Fargo",
        "com.citibank.mobile" to "Citibank",
        "com.paypal.android.p2pmobile" to "PayPal",
        "com.venmo" to "Venmo",
        "com.square.cash" to "Cash App"
    )
}

