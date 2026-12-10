package com.nox.financialrecord.ui.dashboard

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

enum class WalletType(
    val displayName: String,
    val subtitle: String
) {
    CURRENT(
        displayName = "Current Balance",
        subtitle = "PIN-protected regular money"
    ),
    MY_BALANCE(
        displayName = "My Balance",
        subtitle = "Personal daily tracking"
    ),
    SAVINGS(
        displayName = "Savings",
        subtitle = "Dedicated savings vault"
    )
}

enum class TransactionType(val label: String) {
    ADD("ADD"),
    SPEND("SPEND"),
    TRANSFER("TRANSFER"),
    OPENING("OPENING")
}

data class RecentTransactionUi(
    val id: Long,
    val type: TransactionType,
    val amountPaise: Long,
    val reason: String,
    val categoryOrSource: String,
    val walletSummary: String,
    val timestampMillis: Long
)

data class LowBalanceAlertItem(
    val walletName: String,
    val balancePaise: Long
)

data class DashboardAlertsUi(
    val monthlyBudgetPaise: Long = 0L,
    val monthlySpentPaise: Long = 0L,
    val savingsGoalPaise: Long = 0L,
    val savingsBalancePaise: Long = 0L,
    val lowBalanceThresholdPaise: Long = 0L,
    val lowBalanceAlerts: List<LowBalanceAlertItem> = emptyList()
) {
    val hasMonthlyBudget: Boolean
        get() = monthlyBudgetPaise > 0L

    val hasSavingsGoal: Boolean
        get() = savingsGoalPaise > 0L

    val hasLowBalanceAlerts: Boolean
        get() = lowBalanceThresholdPaise > 0L && lowBalanceAlerts.isNotEmpty()

    val hasAnyVisibleSection: Boolean
        get() = hasMonthlyBudget || hasSavingsGoal || hasLowBalanceAlerts
}

data class DashboardUiState(
    val currentBalancePaise: Long = 0L,
    val myBalancePaise: Long = 0L,
    val savingsBalancePaise: Long = 0L,
    val isCurrentBalanceUnlocked: Boolean = false,
    val recentTransactions: List<RecentTransactionUi> = emptyList(),
    val alerts: DashboardAlertsUi = DashboardAlertsUi()
) {
    val totalMoneyPaise: Long
        get() = currentBalancePaise + myBalancePaise + savingsBalancePaise
}

/**
 * Formats an exact amount stored in paise (Long) into Indian Rupee notation
 * without any floating-point arithmetic.
 */
fun formatInr(paise: Long): String {
    val isNegative = paise < 0L
    val absPaise = if (paise == Long.MIN_VALUE) Long.MAX_VALUE else abs(paise)
    val rupees = absPaise / 100L
    val remPaise = absPaise % 100L

    val formattedRupees = formatIndianNumber(rupees)
    val sign = if (isNegative) "-" else ""
    return if (remPaise == 0L) {
        "${sign}₹$formattedRupees"
    } else {
        val paiseStr = remPaise.toString().padStart(2, '0')
        "${sign}₹$formattedRupees.$paiseStr"
    }
}

private fun formatIndianNumber(number: Long): String {
    val digits = number.toString()
    if (digits.length <= 3) return digits

    val lastThree = digits.takeLast(3)
    val remaining = digits.dropLast(3)
    val grouped = StringBuilder()

    var index = remaining.length
    while (index > 0) {
        val start = maxOf(0, index - 2)
        if (grouped.isNotEmpty()) {
            grouped.insert(0, ',')
        }
        grouped.insert(0, remaining.substring(start, index))
        index = start
    }
    return "$grouped,$lastThree"
}

/**
 * Formats real-time transaction timestamp (epoch millis) into readable date and time.
 * Example: 09 Dec 2026 • 05:35 PM
 */
fun formatTimestamp(timestampMillis: Long): String {
    val instant = Instant.ofEpochMilli(timestampMillis)
    val zoned = instant.atZone(ZoneId.systemDefault())
    val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy • hh:mm a", Locale.ENGLISH)
    return zoned.format(formatter)
}
