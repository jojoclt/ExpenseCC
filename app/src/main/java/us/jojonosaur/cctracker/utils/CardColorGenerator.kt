package us.jojonosaur.cctracker.utils

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

/**
 * Utility to generate consistent colors based on card numbers.
 * Same card number always gets the same color.
 */
object CardColorGenerator {

    /**
     * Generate a color from a card number.
     * Uses hash-based generation to ensure same card = same color.
     */
    fun getColorForCard(cardNumber: String): Color {
        // Use hashCode to generate consistent color for same card
        val hash = cardNumber.hashCode()

        // Generate HSL values for pleasant colors
        val hue = (abs(hash) % 360).toFloat()
        val saturation = 0.6f + (abs(hash shr 8) % 20) / 100f // 60-80%
        val lightness = 0.4f + (abs(hash shr 16) % 20) / 100f // 40-60%

        return hslToRgb(hue, saturation, lightness)
    }

    /**
     * Convert HSL to RGB color.
     */
    private fun hslToRgb(hue: Float, saturation: Float, lightness: Float): Color {
        val c = (1 - abs(2 * lightness - 1)) * saturation
        val x = c * (1 - abs((hue / 60) % 2 - 1))
        val m = lightness - c / 2

        val (r, g, b) = when {
            hue < 60 -> Triple(c, x, 0f)
            hue < 120 -> Triple(x, c, 0f)
            hue < 180 -> Triple(0f, c, x)
            hue < 240 -> Triple(0f, x, c)
            hue < 300 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        return Color(
            red = (r + m),
            green = (g + m),
            blue = (b + m),
            alpha = 1f
        )
    }
}

