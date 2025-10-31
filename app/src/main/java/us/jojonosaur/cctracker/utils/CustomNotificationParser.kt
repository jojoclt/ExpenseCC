package us.jojonosaur.cctracker.utils

import us.jojonosaur.cctracker.data.AppRegexPattern
import us.jojonosaur.cctracker.data.Transaction
import java.util.regex.Pattern

/**
 * Enhanced parser that supports custom regex patterns per app.
 */
object CustomNotificationParser {

    /**
     * Parse notification with custom pattern if available, fall back to default.
     */
    fun parseNotification(
        text: String,
        packageName: String,
        customPattern: AppRegexPattern? = null
    ): Transaction? {
        try {
            // Try custom patterns first
            if (customPattern != null) {
                val result = parseWithCustomPattern(text, packageName, customPattern)
                if (result != null) return result
            }

            // Fall back to default parser
            return NotificationParser.parseNotification(text, packageName)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * Parse with user-defined custom regex patterns.
     */
    private fun parseWithCustomPattern(
        text: String,
        packageName: String,
        pattern: AppRegexPattern
    ): Transaction? {
        var cardNumber: String? = null
        var amount: Double? = null
        var currency = pattern.defaultCurrency // Always start with default
        var merchant = ""

        // Extract card number
        if (pattern.cardNumberEnabled && pattern.cardNumberRegex.isNotBlank()) {
            cardNumber = extractWithRegex(text, pattern.cardNumberRegex)
        }

        // Extract amount
        if (pattern.amountEnabled && pattern.amountRegex.isNotBlank()) {
            val amountStr = extractWithRegex(text, pattern.amountRegex)
            amount = amountStr?.replace(",", "")?.toDoubleOrNull()
        }

        // Extract currency (optional - if disabled or fails, uses default)
        if (pattern.currencyEnabled && pattern.currencyRegex.isNotBlank()) {
            val extractedCurrency = extractWithRegex(text, pattern.currencyRegex)
            if (!extractedCurrency.isNullOrBlank()) {
                currency = extractedCurrency
            }
            // If extraction fails, currency already has the default value
        }

        // Extract merchant
        if (pattern.merchantEnabled && pattern.merchantRegex.isNotBlank()) {
            merchant = extractWithRegex(text, pattern.merchantRegex) ?: ""
        }

        // Create transaction if we have required fields
        if (cardNumber != null && amount != null && amount > 0) {
            return Transaction(
                cardNumber = cardNumber,
                amount = amount,
                currency = currency, // Will be default if currency extraction was disabled or failed
                category = "Uncategorized",
                merchant = merchant,
                timestamp = System.currentTimeMillis(),
                rawText = text,
                bankApp = packageName
            )
        }

        return null
    }

    /**
     * Extract first capture group from regex pattern.
     */
    private fun extractWithRegex(text: String, regex: String): String? {
        return try {
            val pattern = Pattern.compile(regex)
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() > 0) {
                matcher.group(1)
            } else if (matcher.find()) {
                matcher.group(0)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

