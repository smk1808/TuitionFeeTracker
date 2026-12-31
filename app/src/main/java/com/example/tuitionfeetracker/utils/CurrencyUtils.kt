package com.example.tuitionfeetracker.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

object CurrencyUtils {
    private val indianLocale: Locale = Locale.forLanguageTag("en-IN")
    private val hundred = BigDecimal(100)

    /**
     * Parses a user-entered rupee string (e.g. "1500" or "1500.50") into exact paise.
     * Returns null if blank, invalid, zero/negative, or has more than 2 decimal places.
     */
    fun parseRupeesToPaise(input: String): Long? {
        val cleaned = input.trim().replace(",", "").removePrefix("₹").trim()
        if (cleaned.isEmpty()) return null
        val decimal = runCatching { BigDecimal(cleaned) }.getOrNull() ?: return null
        if (decimal.compareTo(BigDecimal.ZERO) <= 0) return null
        if (decimal.scale() > 2 && decimal.stripTrailingZeros().scale() > 2) return null
        return runCatching {
            decimal.multiply(hundred).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
        }.getOrNull()
    }

    /** Formats paise into a plain editable rupee string without grouping symbols. */
    fun paiseToEditableRupees(paise: Long): String {
        val rupees = BigDecimal.valueOf(paise).divide(hundred, 2, RoundingMode.HALF_UP)
        return if (paise % 100L == 0L) {
            rupees.setScale(0, RoundingMode.UNNECESSARY).toPlainString()
        } else {
            rupees.stripTrailingZeros().toPlainString()
        }
    }

    /** Formats paise with the ₹ symbol using Indian grouping (e.g., ₹1,500 or ₹1,500.50). */
    fun formatPaise(paise: Long): String {
        val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
            isGroupingUsed = true
            if (paise % 100L == 0L) {
                minimumFractionDigits = 0
                maximumFractionDigits = 0
            } else {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
        }
        val rupees = BigDecimal.valueOf(paise).divide(hundred, 2, RoundingMode.HALF_UP)
        return "₹${formatter.format(rupees)}"
    }
}
