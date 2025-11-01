package us.jojonosaur.cctracker.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import us.jojonosaur.cctracker.MainActivity
import us.jojonosaur.cctracker.R
import us.jojonosaur.cctracker.data.AppRegexPattern
import us.jojonosaur.cctracker.data.PreferencesManager
import us.jojonosaur.cctracker.data.TransactionDatabase
import us.jojonosaur.cctracker.data.TransactionRepository
import us.jojonosaur.cctracker.utils.CustomNotificationParser
import us.jojonosaur.cctracker.utils.NotificationParser

/**
 * NotificationListenerService that listens for bank transaction notifications.
 *
 * This service automatically extracts transaction information from banking app
 * notifications and stores them in the local database.
 *
 * SETUP INSTRUCTIONS:
 * 1. The app must request notification access permission from the user
 * 2. User must manually enable notification access in:
 *    Settings > Apps > Special app access > Notification access > Enable this app
 * 3. The service will automatically start once permission is granted
 *
 * PRIVACY NOTES:
 * - Only notifications from banking apps are processed
 * - Data is stored locally on the device
 * - No data is transmitted to external servers
 * - Users can disable the service at any time through system settings
 */
class BankNotificationListenerService : NotificationListenerService() {

    private val TAG = "BankNotificationListener"

    companion object {
        private const val CHANNEL_ID = "transaction_recorded"
        private const val CHANNEL_NAME = "Transaction Notifications"
        private const val NOTIFICATION_ID_BASE = 1000
        const val ACTION_RESCAN_NOTIFICATIONS = "us.jojonosaur.cctracker.RESCAN_NOTIFICATIONS"
    }

    // Coroutine scope for async operations
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var repository: TransactionRepository
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var database: TransactionDatabase
    private lateinit var notificationManager: NotificationManager

    // Cache of selected banking apps (updated from preferences)
    private var selectedBankApps = emptySet<String>()
    private var customPatterns = mutableMapOf<String, AppRegexPattern>()
    private var notificationCounter = 0

    // Broadcast receiver for rescan action
    private val rescanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_RESCAN_NOTIFICATIONS) {
                Log.d(TAG, "Rescan notifications triggered")
                rescanActiveNotifications()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")

        // Initialize database and repository
        database = TransactionDatabase.getDatabase(applicationContext)
        repository = TransactionRepository(database.transactionDao())

        // Initialize preferences manager
        preferencesManager = PreferencesManager(applicationContext)

        // Initialize notification manager and create channel
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()

        // Register broadcast receiver for rescan action
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(rescanReceiver, IntentFilter(ACTION_RESCAN_NOTIFICATIONS), RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(rescanReceiver, IntentFilter(ACTION_RESCAN_NOTIFICATIONS))
        }

        // Load selected banking apps
        serviceScope.launch {
            preferencesManager.selectedBankApps.collect { apps ->
                selectedBankApps = apps
                Log.d(TAG, "Selected bank apps updated: ${apps.size} apps")
            }
        }

        // Load custom regex patterns
        serviceScope.launch {
            database.appRegexPatternDao().getAllPatterns().collect { patterns ->
                customPatterns.clear()
                patterns.forEach { pattern ->
                    customPatterns[pattern.packageName] = pattern
                }
                Log.d(TAG, "Custom patterns loaded: ${patterns.size} patterns")
            }
        }
    }

    /**
     * Called when a notification is posted.
     * Extracts transaction data from banking app notifications.
     */
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)

        sbn?.let { statusBarNotification ->
            val packageName = statusBarNotification.packageName

            // Check if notification is from a selected banking app
            if (selectedBankApps.isEmpty()) {
                Log.d(TAG, "No banking apps selected. Please select apps in settings.")
                return
            }

            if (!selectedBankApps.contains(packageName)) {
                Log.d(TAG, "Ignoring notification from non-selected app: $packageName")
                return
            }

            val notification = statusBarNotification.notification
            val extras = notification.extras

            // Extract notification title and text
            val title = extras.getCharSequence("android.title")?.toString() ?: ""
            val text = extras.getCharSequence("android.text")?.toString() ?: ""
            val bigText = extras.getCharSequence("android.bigText")?.toString() ?: ""

            // Combine all text for parsing
            val fullText = "$title $text $bigText"

            Log.d(TAG, "Notification from $packageName: $fullText")

            // Check if this is a transaction notification
            if (!NotificationParser.isTransactionNotification(fullText)) {
                Log.d(TAG, "Not a transaction notification")
                return
            }

            // Parse the notification with custom pattern if available
            val customPattern = customPatterns[packageName]
            val transaction = CustomNotificationParser.parseNotification(fullText, packageName, customPattern)

            if (transaction != null) {
                Log.d(TAG, "Parsed transaction: Card=${transaction.cardNumber}, Amount=${transaction.currency}${transaction.amount}")

                // Save to database
                serviceScope.launch {
                    try {
                        val id = repository.insertTransaction(transaction)
                        Log.d(TAG, "Transaction saved with ID: $id")

                        // Send notification to user that transaction was recorded
                        sendTransactionNotification(
                            appName = packageName,
                            cardNumber = transaction.cardNumber,
                            amount = transaction.amount,
                            currency = transaction.currency,
                            merchant = transaction.merchant
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Error saving transaction", e)
                    }
                }
            } else {
                Log.d(TAG, "Failed to parse transaction from notification")
            }
        }
    }

    /**
     * Called when a notification is removed.
     */
    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        // We don't need to do anything when notifications are removed
    }

    /**
     * Called when the service is connected to the notification listener.
     */
    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d(TAG, "Notification listener connected")
    }

    /**
     * Called when the service is disconnected from the notification listener.
     */
    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        Log.d(TAG, "Notification listener disconnected")
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(rescanReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering receiver", e)
        }
        serviceScope.cancel()
        Log.d(TAG, "Service destroyed")
    }

    /**
     * Rescan all active notifications.
     * This is useful when user adds a new banking app and wants to process existing notifications.
     */
    private fun rescanActiveNotifications() {
        try {
            val activeNotifications = activeNotifications
            if (activeNotifications == null || activeNotifications.isEmpty()) {
                Log.d(TAG, "No active notifications to rescan")
                return
            }

            Log.d(TAG, "Rescanning ${activeNotifications.size} active notifications")

            // Process each active notification
            activeNotifications.forEach { sbn ->
                val packageName = sbn.packageName

                // Only process notifications from selected banking apps
                if (selectedBankApps.contains(packageName)) {
                    Log.d(TAG, "Processing notification from $packageName")

                    val notification = sbn.notification
                    val extras = notification.extras

                    // Extract notification text
                    val title = extras.getCharSequence("android.title")?.toString() ?: ""
                    val text = extras.getCharSequence("android.text")?.toString() ?: ""
                    val bigText = extras.getCharSequence("android.bigText")?.toString() ?: ""
                    val fullText = "$title $text $bigText"

                    // Check if this is a transaction notification
                    if (NotificationParser.isTransactionNotification(fullText)) {
                        // Parse with custom pattern if available
                        val customPattern = customPatterns[packageName]
                        val transaction = CustomNotificationParser.parseNotification(fullText, packageName, customPattern)

                        if (transaction != null) {
                            Log.d(TAG, "Found transaction: Card=${transaction.cardNumber}, Amount=${transaction.currency}${transaction.amount}")

                            // Save to database
                            serviceScope.launch {
                                try {
                                    val id = repository.insertTransaction(transaction)
                                    Log.d(TAG, "Transaction saved with ID: $id")

                                    // Send notification
                                    sendTransactionNotification(
                                        appName = packageName,
                                        cardNumber = transaction.cardNumber,
                                        amount = transaction.amount,
                                        currency = transaction.currency,
                                        merchant = transaction.merchant
                                    )
                                } catch (e: Exception) {
                                    Log.e(TAG, "Error saving transaction during rescan", e)
                                }
                            }
                        }
                    }
                }
            }

            Log.d(TAG, "Rescan completed")
        } catch (e: Exception) {
            Log.e(TAG, "Error during rescan", e)
        }
    }

    /**
     * Create notification channel for transaction notifications (Android 8.0+)
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications when transactions are recorded"
                enableVibration(true)
                enableLights(true)
            }
            notificationManager.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel created")
        }
    }

    /**
     * Send notification to user that a transaction was recorded
     */
    private fun sendTransactionNotification(
        appName: String,
        cardNumber: String,
        amount: Double,
        currency: String,
        merchant: String = ""
    ) {
        try {
            // Create intent to open app when notification is clicked
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            // Get app name from package manager
            val pm = packageManager
            val appLabel = try {
                val appInfo = pm.getApplicationInfo(appName, 0)
                pm.getApplicationLabel(appInfo).toString()
            } catch (e: Exception) {
                appName.split(".").lastOrNull() ?: appName
            }

            // Build content text with merchant if available
            val contentText = if (merchant.isNotBlank()) {
                "$currency${String.format("%.2f", amount)} at $merchant"
            } else {
                "$currency${String.format("%.2f", amount)} on card $cardNumber"
            }

            // Build big text with merchant if available
            val bigText = buildString {
                append("From app: $appLabel\n")
                if (merchant.isNotBlank()) {
                    append("Merchant: $merchant\n")
                }
                append("Card ending: $cardNumber\n")
                append("Amount: $currency${String.format("%.2f", amount)}")
            }

            // Build notification
            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Transaction Recorded")
                .setContentText(contentText)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(bigText)
                )
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .build()

            // Send notification with unique ID
            val notificationId = NOTIFICATION_ID_BASE + (notificationCounter++ % 1000)
            notificationManager.notify(notificationId, notification)

            Log.d(TAG, "Transaction notification sent: $currency$amount${if (merchant.isNotBlank()) " at $merchant" else ""} on $cardNumber from $appLabel")
        } catch (e: Exception) {
            Log.e(TAG, "Error sending notification", e)
        }
    }
}

