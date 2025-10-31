package us.jojonosaur.cctracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a credit card with billing cycle information.
 * Allows tracking of billing cutoff dates for each card.
 */
@Entity(tableName = "cards")
data class Card(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // Card identification
    val cardNumber: String, // Masked: ****1234
    val cardName: String = "", // User-friendly name (e.g., "Chase Sapphire")
    val bankApp: String = "", // Associated banking app package name

    // Billing cycle
    val billingCycleDay: Int = 1, // Day of month (1-31) when billing cycle starts/cuts
    val enableBillingCycle: Boolean = false,

    // Default category for this card
    val defaultCategory: String = "Uncategorized",

    // Metadata
    val createdAt: Long = System.currentTimeMillis(),
    val lastModified: Long = System.currentTimeMillis()
)

