package com.example.tuitionfeetracker.utils

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

object CurrencyUtils {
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

    /**
     * Formats paise with the ₹ symbol using Indian grouping
     * (e.g., ₹1,500 or ₹1,50,000.50), consistent across JVM and Android.
     */
    fun formatPaise(paise: Long): String {
        val isNegative = paise < 0L
        val absPaise = abs(paise)
        val wholeRupees = absPaise / 100L
        val remainderPaise = absPaise % 100L
        val groupedWhole = formatIndianInteger(wholeRupees.toString())
        val prefix = if (isNegative) "-₹" else "₹"
        return if (remainderPaise == 0L) {
            "$prefix$groupedWhole"
        } else {
            "$prefix$groupedWhole.${remainderPaise.toString().padStart(2, '0')}"
        }
    }

    private fun formatIndianInteger(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        var rest = digits.dropLast(3)
        val groups = mutableListOf<String>()
        while (rest.length > 2) {
            groups.add(rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) {
            groups.add(rest)
        }
        return groups.reversed().joinToString(",") + "," + lastThree
    }
}
