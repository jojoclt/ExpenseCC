package us.jojonosaur.cctracker.data
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a bank transaction extracted from notifications.
 *
 * @property id Unique identifier for the transaction
 * @property cardNumber The card number used for the transaction (masked for privacy)
 * @property amount The transaction amount
 * @property currency The currency symbol (e.g., $, ₹, €)
 * @property category User-defined category for the transaction
 * @property timestamp When the transaction was detected
 * @property rawText The original notification text
 * @property bankApp The package name of the banking app
 */
@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val cardNumber: String,
    val amount: Double,
    val currency: String = "$",
    val category: String = "Uncategorized",
    val itemName: String = "", // User-defined description of what was purchased
    val merchant: String = "", // Merchant/place where transaction occurred (extracted from notification)
    val timestamp: Long = System.currentTimeMillis(),
    val rawText: String = "",
    val bankApp: String = ""
)

