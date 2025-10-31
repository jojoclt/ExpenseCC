package us.jojonosaur.cctracker.utils

import us.jojonosaur.cctracker.data.Transaction
import java.util.regex.Pattern

/**
 * Utility class for parsing bank transaction notifications.
 * Contains regex patterns to extract card numbers and transaction amounts.
 */
object NotificationParser {

    /**
     * Regex patterns for detecting card numbers in various formats:
     * - Last 4 digits: xxxx 1234, XX1234, ****1234
     * - Full cards with masking: XXXX XXXX XXXX 1234, **** **** **** 1234
     * - Partial display: Card ending 1234
     */
    private val CARD_NUMBER_PATTERNS = listOf(
        // Matches "xxxx 1234", "XXXX1234", "****1234"
        Pattern.compile("(?:x{4}|X{4}|\\*{4})\\s?(?:x{4}|X{4}|\\*{4})?\\s?(?:x{4}|X{4}|\\*{4})?\\s?(\\d{4})"),
        // Matches "Card ending 1234", "card ending in 1234"
        Pattern.compile("(?:card|Card|CARD)\\s+(?:ending|Ending|ENDING)\\s+(?:in\\s+)?(\\d{4})"),
        // Matches "A/c XX1234"
        Pattern.compile("(?:A/c|a/c|Account)\\s+(?:x{2}|X{2}|\\*{2})?(\\d{4})"),
        // Matches standalone last 4 digits with context
        Pattern.compile("(?:on|for|from)\\s+(?:card|Card|CARD)?\\s*(?:x{4}|X{4}|\\*{4}|no\\.)?\\s*(\\d{4})"),
        // Generic 16-digit card with masking
        Pattern.compile("(\\d{4})\\s?(\\d{4})\\s?(\\d{4})\\s?(\\d{4})")
    )

    /**
     * Regex patterns for detecting transaction amounts in various formats:
     * - USD: $123.45, $ 123.45, USD 123.45
     * - INR: Rs.123.45, Rs 123.45, INR 123.45, ₹123.45
     * - EUR: €123.45, EUR 123.45
     * - GBP: £123.45, GBP 123.45
     * - General: 123.45, 1,234.56
     */
    private val AMOUNT_PATTERNS = listOf(
        // USD formats
        Pattern.compile("(?:USD|US\\$|\\$)\\s?([0-9,]+\\.?\\d{0,2})"),
        // INR formats
        Pattern.compile("(?:INR|Rs\\.?|₹)\\s?([0-9,]+\\.?\\d{0,2})"),
        // EUR formats
        Pattern.compile("(?:EUR|€)\\s?([0-9,]+\\.?\\d{0,2})"),
        // GBP formats
        Pattern.compile("(?:GBP|£)\\s?([0-9,]+\\.?\\d{0,2})"),
        // Generic amount after keywords
        Pattern.compile("(?:amount|Amount|AMOUNT|of|charged|debited|spent)\\s+(?:Rs\\.?|₹|\\$|€|£)?\\s?([0-9,]+\\.?\\d{0,2})"),
        // Generic numeric amount (fallback)
        Pattern.compile("\\b([0-9]{1,3}(?:,?[0-9]{3})*(?:\\.[0-9]{2})?)\\b")
    )

    /**
     * Currency symbols mapping
     */
    private val CURRENCY_SYMBOLS = mapOf(
        "USD" to "$",
        "US$" to "$",
        "INR" to "₹",
        "Rs" to "₹",
        "Rs." to "₹",
        "EUR" to "€",
        "GBP" to "£"
    )

    /**
     * Parse notification text and extract transaction details.
     *
     * @param text The notification text to parse
     * @param packageName The package name of the banking app
     * @return Parsed Transaction object or null if parsing fails
     */
    fun parseNotification(text: String, packageName: String): Transaction? {
        try {
            val cardNumber = extractCardNumber(text)
            val (amount, currency) = extractAmount(text)

            // Only create transaction if we have both card number and amount
            if (cardNumber != null && amount != null) {
                return Transaction(
                    cardNumber = cardNumber,
                    amount = amount,
                    currency = currency,
                    category = "Uncategorized",
                    timestamp = System.currentTimeMillis(),
                    rawText = text,
                    bankApp = packageName
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * Extract card number from notification text.
     * Attempts to match various card number formats.
     */
    private fun extractCardNumber(text: String): String? {
        for (pattern in CARD_NUMBER_PATTERNS) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                // Return the last 4 digits in a formatted way
                val lastFour = if (matcher.groupCount() >= 4) {
                    // Full card number found
                    "${matcher.group(1)} ${matcher.group(2)} ${matcher.group(3)} ${matcher.group(4)}"
                } else {
                    // Just last 4 digits
                    val digits = matcher.group(1)
                    "****$digits"
                }
                return lastFour
            }
        }
        return null
    }

    /**
     * Extract amount and currency from notification text.
     * Returns a Pair of (amount, currency symbol).
     */
    private fun extractAmount(text: String): Pair<Double?, String> {
        var currency = "$" // Default currency

        for (pattern in AMOUNT_PATTERNS) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                try {
                    // Extract the amount string and remove commas
                    val amountStr = matcher.group(1)?.replace(",", "")
                    val amount = amountStr?.toDoubleOrNull()

                    if (amount != null && amount > 0) {
                        // Try to detect currency from the matched text
                        val fullMatch = matcher.group(0)
                        currency = detectCurrency(fullMatch)
                        return Pair(amount, currency)
                    }
                } catch (e: Exception) {
                    continue
                }
            }
        }
        return Pair(null, currency)
    }

    /**
     * Detect currency symbol from matched text.
     */
    private fun detectCurrency(text: String): String {
        for ((key, value) in CURRENCY_SYMBOLS) {
            if (text.contains(key, ignoreCase = true)) {
                return value
            }
        }

        // Direct symbol detection
        return when {
            text.contains("₹") -> "₹"
            text.contains("$") -> "$"
            text.contains("€") -> "€"
            text.contains("£") -> "£"
            else -> "$"
        }
    }

    /**
     * Validate if the notification is likely a transaction notification.
     * Looks for common keywords in banking transaction notifications.
     */
    fun isTransactionNotification(text: String): Boolean {
        val keywords = listOf(
            "debited", "credited", "spent", "paid", "transaction", "purchase",
            "payment", "withdrawn", "deposit", "transfer", "amount", "charged",
            "card", "account", "balance", "INR", "USD", "Rs", "₹", "$"
        )

        val lowerText = text.lowercase()
        return keywords.any { lowerText.contains(it.lowercase()) }
    }
}

