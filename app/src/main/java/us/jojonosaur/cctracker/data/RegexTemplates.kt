package us.jojonosaur.cctracker.data

/**
 * Predefined regex templates for common banking apps.
 * Users can load these templates to quickly configure regex patterns.
 */
object RegexTemplates {

    data class RegexTemplate(
        val name: String,
        val cardNumberRegex: String = "",
        val amountRegex: String = "",
        val currencyRegex: String = "",
        val merchantRegex: String = "",
        val defaultCurrency: String = "$"
    )

    /**
     * Map of package name prefixes to their regex templates
     */
    val templates = mapOf(
        // Taiwan DBS Bank
        "com.dbs" to RegexTemplate(
            name = "DBS Bank Taiwan",
            cardNumberRegex = "信用卡號末四碼\\s*(\\d{4})",
            amountRegex = "約NT\\$([\\d,]+(?:\\.\\d+)?)元",
            currencyRegex = "",
            merchantRegex = "在\\s*([A-Za-z\\p{Han}]+)",
            defaultCurrency = "NT$"
        ),

        // Taiwan Banking (Generic Traditional Chinese)
        "tw.com." to RegexTemplate(
            name = "Taiwan Bank (Generic)",
            cardNumberRegex = "末四碼\\s*(\\d{4})",
            amountRegex = "NT\\$([\\d,]+(?:\\.\\d+)?)",
            currencyRegex = "",
            merchantRegex = "於\\s*([A-Za-z\\p{Han}\\s]+)",
            defaultCurrency = "NT$"
        ),

        // Indian Banks (Generic)
        "in.co." to RegexTemplate(
            name = "Indian Bank (Generic)",
            cardNumberRegex = "card.*?(\\d{4})",
            amountRegex = "Rs\\.?\\s*([\\d,]+(?:\\.\\d+)?)",
            currencyRegex = "(Rs\\.?|₹)",
            merchantRegex = "at\\s+([A-Za-z0-9\\s]+?)(?=\\s+on|$)",
            defaultCurrency = "₹"
        ),

        // US Banks (Generic)
        "com.chase" to RegexTemplate(
            name = "Chase Bank",
            cardNumberRegex = "card ending in (\\d{4})",
            amountRegex = "\\$([\\d,]+\\.\\d{2})",
            currencyRegex = "(\\$)",
            merchantRegex = "at\\s+([A-Za-z0-9\\s&'-]+?)(?=\\s|$)",
            defaultCurrency = "$"
        ),

        "com.bankofamerica" to RegexTemplate(
            name = "Bank of America",
            cardNumberRegex = "ending\\s+(\\d{4})",
            amountRegex = "\\$([\\d,]+\\.\\d{2})",
            currencyRegex = "",
            merchantRegex = "at\\s+([A-Za-z0-9\\s]+)",
            defaultCurrency = "$"
        ),

        // PayPal
        "com.paypal" to RegexTemplate(
            name = "PayPal",
            cardNumberRegex = "card.*?(\\d{4})",
            amountRegex = "\\$([\\d,]+\\.\\d{2})",
            currencyRegex = "",
            merchantRegex = "to\\s+([A-Za-z0-9\\s]+)",
            defaultCurrency = "$"
        ),

        // Samsung Pay
        "com.samsung.android.spay" to RegexTemplate(
            name = "Samsung Pay",
            cardNumberRegex = "card.*?(\\d{4})",
            amountRegex = "([\\d,]+\\.\\d{2})",
            currencyRegex = "([\\$₹€£¥NT\\$]+)",
            merchantRegex = "at\\s+([A-Za-z\\p{Han}0-9\\s]+)",
            defaultCurrency = "$"
        ),

        // Google Pay India
        "com.google.android.apps.nbu.paisa.user" to RegexTemplate(
            name = "Google Pay India",
            cardNumberRegex = "card.*?(\\d{4})",
            amountRegex = "₹([\\d,]+(?:\\.\\d+)?)",
            currencyRegex = "",
            merchantRegex = "to\\s+([A-Za-z\\s]+)",
            defaultCurrency = "₹"
        ),

        // PhonePe
        "com.phonepe.app" to RegexTemplate(
            name = "PhonePe",
            cardNumberRegex = "card.*?(\\d{4})",
            amountRegex = "Rs\\.?\\s*([\\d,]+)",
            currencyRegex = "",
            merchantRegex = "to\\s+([A-Za-z\\s]+)",
            defaultCurrency = "₹"
        ),

        // Paytm
        "net.one97.paytm" to RegexTemplate(
            name = "Paytm",
            cardNumberRegex = "card.*?(\\d{4})",
            amountRegex = "Rs\\.?\\s*([\\d,]+(?:\\.\\d+)?)",
            currencyRegex = "",
            merchantRegex = "to\\s+([A-Za-z\\s]+)",
            defaultCurrency = "₹"
        )
    )

    /**
     * Get template for a package name.
     * Tries exact match first, then prefix match.
     */
    fun getTemplateForPackage(packageName: String): RegexTemplate? {
        // Try exact match first
        templates[packageName]?.let { return it }

        // Try prefix match
        templates.entries.forEach { (prefix, template) ->
            if (packageName.startsWith(prefix)) {
                return template
            }
        }

        return null
    }

    /**
     * Get all available templates as a list
     */
    fun getAllTemplates(): List<Pair<String, RegexTemplate>> {
        return templates.toList()
    }
}

