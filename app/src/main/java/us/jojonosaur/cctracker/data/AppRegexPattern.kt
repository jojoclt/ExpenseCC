package us.jojonosaur.cctracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing custom regex patterns for a specific banking app.
 * Allows users to define their own extraction patterns per app.
 */
@Entity(tableName = "app_regex_patterns")
data class AppRegexPattern(
    @PrimaryKey
    val packageName: String,
    val appName: String = "",

    // Card number extraction patterns
    val cardNumberRegex: String = "",
    val cardNumberEnabled: Boolean = false,

    // Amount extraction patterns
    val amountRegex: String = "",
    val amountEnabled: Boolean = false,

    // Currency extraction patterns
    val currencyRegex: String = "",
    val currencyEnabled: Boolean = false,

    // Merchant/place extraction patterns
    val merchantRegex: String = "",
    val merchantEnabled: Boolean = false,

    // Default currency if not found
    val defaultCurrency: String = "$",

    // Additional patterns
    val additionalKeywords: String = "", // Comma-separated keywords for validation

    // Metadata
    val lastModified: Long = System.currentTimeMillis()
)

