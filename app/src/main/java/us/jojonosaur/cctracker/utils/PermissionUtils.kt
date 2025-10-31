package us.jojonosaur.cctracker.utils

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * Utility object for managing notification permissions.
 * Provides helper methods to check and request notification listener access.
 */
object PermissionUtils {

    /**
     * Check if notification listener permission is granted.
     *
     * @param context Application context
     * @return true if permission is granted, false otherwise
     */
    fun isNotificationListenerEnabled(context: Context): Boolean {
        val packageName = context.packageName
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )

        if (flat.isNullOrEmpty()) {
            return false
        }

        val names = flat.split(":")
        return names.any { it.contains(packageName) }
    }

    /**
     * Open notification listener settings page.
     * User needs to manually enable notification access for the app.
     *
     * @param context Application context
     */
    fun openNotificationListenerSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Check if notification permission is granted (Android 13+).
     *
     * @param context Application context
     * @return true if permission is granted, false otherwise
     */
    fun isNotificationPermissionGranted(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}

