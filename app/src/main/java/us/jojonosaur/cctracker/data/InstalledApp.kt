package us.jojonosaur.cctracker.data

import android.graphics.drawable.Drawable

/**
 * Model representing an installed application on the device.
 */
data class InstalledApp(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val isSelected: Boolean = false
)

