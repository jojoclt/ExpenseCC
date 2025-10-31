package us.jojonosaur.cctracker.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import us.jojonosaur.cctracker.data.PreferencesManager
import us.jojonosaur.cctracker.data.TransactionDatabase
import us.jojonosaur.cctracker.data.TransactionRepository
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

    // Coroutine scope for async operations
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var repository: TransactionRepository
    private lateinit var preferencesManager: PreferencesManager

    // Cache of selected banking apps (updated from preferences)
    private var selectedBankApps = emptySet<String>()


    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")

        // Initialize database and repository
        val database = TransactionDatabase.getDatabase(applicationContext)
        repository = TransactionRepository(database.transactionDao())

        // Initialize preferences manager
        preferencesManager = PreferencesManager(applicationContext)

        // Load selected banking apps
        serviceScope.launch {
            preferencesManager.selectedBankApps.collect { apps ->
                selectedBankApps = apps
                Log.d(TAG, "Selected bank apps updated: ${apps.size} apps")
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

            // Parse the notification
            val transaction = NotificationParser.parseNotification(fullText, packageName)

            if (transaction != null) {
                Log.d(TAG, "Parsed transaction: Card=${transaction.cardNumber}, Amount=${transaction.currency}${transaction.amount}")

                // Save to database
                serviceScope.launch {
                    try {
                        val id = repository.insertTransaction(transaction)
                        Log.d(TAG, "Transaction saved with ID: $id")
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
        serviceScope.cancel()
        Log.d(TAG, "Service destroyed")
    }
}

