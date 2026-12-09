package com.nox.financialrecord.data.local

import kotlin.math.abs

sealed class MoneyParseResult {
    data class Success(val paise: Long) : MoneyParseResult()
    data class Error(val message: String) : MoneyParseResult()
}

object MoneyParser {
    private val validAmountRegex = Regex("^\\d*(\\.\\d*)?$")

    /**
     * Parses a user-entered Rupee amount string into exact paise (Long)
     * without using Float or Double.
     */
    fun parseRupeesToPaise(
        input: String,
        allowZero: Boolean = false
    ): MoneyParseResult {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) {
            return MoneyParseResult.Error("Amount enter karo")
        }
        if (cleaned.startsWith("-")) {
            return MoneyParseResult.Error("Negative amount allowed nahi hai")
        }
        if (!validAmountRegex.matches(cleaned) || cleaned == ".") {
            return MoneyParseResult.Error("Valid number enter karo (jaise 500 ya 12.50)")
        }

        val parts = cleaned.split(".")
        val rupeesStr = parts[0].ifEmpty { "0" }.trimStart('0').ifEmpty { "0" }
        val paiseRaw = if (parts.size > 1) parts[1] else ""

        if (paiseRaw.length > 2) {
            return MoneyParseResult.Error("Decimal ke baad max 2 digits (paise) allowed hain")
        }
        if (rupeesStr.length > 11) {
            return MoneyParseResult.Error("Amount limit se zyada hai")
        }

        val rupees = rupeesStr.toLongOrNull()
            ?: return MoneyParseResult.Error("Invalid amount")
        val paisePart = paiseRaw.padEnd(2, '0').toLongOrNull()
            ?: return MoneyParseResult.Error("Invalid paise value")

        val totalPaise = (rupees * 100L) + paisePart
        if (!allowZero && totalPaise <= 0L) {
            return MoneyParseResult.Error("Amount ₹0 se zyada hona chahiye")
        }
        return MoneyParseResult.Success(totalPaise)
    }

    /**
     * Converts stored paise back into a clean editable text string (e.g. 50000L -> "500", 1250L -> "12.50").
     */
    fun paiseToInputString(paise: Long): String {
        val safePaise = if (paise == Long.MIN_VALUE) Long.MAX_VALUE else abs(paise)
        val rupees = safePaise / 100L
        val remPaise = safePaise % 100L
        return if (remPaise == 0L) {
            rupees.toString()
        } else {
            "$rupees.${remPaise.toString().padStart(2, '0')}"
        }
    }
}
