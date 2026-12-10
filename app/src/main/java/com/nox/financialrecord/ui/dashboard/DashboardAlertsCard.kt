package com.nox.financialrecord.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.theme.NoxBorderSubtle
import com.nox.financialrecord.ui.theme.NoxCardSurface
import com.nox.financialrecord.ui.theme.NoxElectricPurple
import com.nox.financialrecord.ui.theme.NoxIncomeGreen
import com.nox.financialrecord.ui.theme.NoxSoftViolet
import com.nox.financialrecord.ui.theme.NoxSpendRed
import com.nox.financialrecord.ui.theme.NoxTextPrimary
import com.nox.financialrecord.ui.theme.NoxTextSecondary
import com.nox.financialrecord.ui.theme.NoxTransferCyan

@Composable
fun DashboardAlertsSection(
    alerts: DashboardAlertsUi,
    onManageLimitsClick: () -> Unit
) {
    if (!alerts.hasAnyVisibleSection) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (alerts.hasLowBalanceAlerts) {
            LowBalanceWarningStrip(
                thresholdPaise = alerts.lowBalanceThresholdPaise,
                items = alerts.lowBalanceAlerts,
                onClick = onManageLimitsClick
            )
        }

        if (alerts.hasMonthlyBudget || alerts.hasSavingsGoal) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = NoxCardSurface,
                border = BorderStroke(1.dp, NoxBorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Budget & Goals",
                            style = MaterialTheme.typography.titleMedium,
                            color = NoxTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelLarge,
                            color = NoxSoftViolet,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onManageLimitsClick)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (alerts.hasMonthlyBudget) {
                        MonthlyBudgetProgressRow(
                            spentPaise = alerts.monthlySpentPaise,
                            budgetPaise = alerts.monthlyBudgetPaise
                        )
                    }

                    if (alerts.hasSavingsGoal) {
                        SavingsGoalProgressRow(
                            savingsPaise = alerts.savingsBalancePaise,
                            goalPaise = alerts.savingsGoalPaise
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LowBalanceWarningStrip(
    thresholdPaise: Long,
    items: List<LowBalanceAlertItem>,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = NoxSpendRed.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, NoxSpendRed.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Low Balance Alert (Limit: ${formatInr(thresholdPaise)})",
                style = MaterialTheme.typography.labelLarge,
                color = NoxSpendRed,
                fontWeight = FontWeight.Bold
            )
            items.forEach { item ->
                Text(
                    text = "• ${item.walletName}: ${formatInr(item.balancePaise)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NoxTextPrimary
                )
            }
        }
    }
}

@Composable
private fun MonthlyBudgetProgressRow(
    spentPaise: Long,
    budgetPaise: Long
) {
    val safeSpent = spentPaise.coerceAtLeast(0L)
    val progress = (safeSpent.toFloat() / budgetPaise.toFloat()).coerceIn(0f, 1f)
    val percent = ((safeSpent * 100L) / budgetPaise).coerceAtMost(999L)
    val isOver = safeSpent > budgetPaise
    val isNear = !isOver && percent >= 80L

    val accent = when {
        isOver -> NoxSpendRed
        isNear -> Color(0xFFFFB74D)
        else -> NoxElectricPurple
    }

    val statusText = when {
        isOver -> "Over by ${formatInr(safeSpent - budgetPaise)}"
        else -> "${formatInr(budgetPaise - safeSpent)} left ($percent%)"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "This Month Spend",
                style = MaterialTheme.typography.labelLarge,
                color = NoxTextPrimary
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }

        NoxProgressBar(progress = progress, fillColor = accent)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Spent: ${formatInr(safeSpent)}",
                style = MaterialTheme.typography.labelSmall,
                color = NoxTextSecondary
            )
            Text(
                text = "Budget: ${formatInr(budgetPaise)}",
                style = MaterialTheme.typography.labelSmall,
                color = NoxTextSecondary
            )
        }
    }
}

@Composable
private fun SavingsGoalProgressRow(
    savingsPaise: Long,
    goalPaise: Long
) {
    val safeSavings = savingsPaise.coerceAtLeast(0L)
    val progress = (safeSavings.toFloat() / goalPaise.toFloat()).coerceIn(0f, 1f)
    val percent = ((safeSavings * 100L) / goalPaise).coerceAtMost(999L)
    val isReached = safeSavings >= goalPaise

    val accent = if (isReached) NoxIncomeGreen else NoxTransferCyan
    val statusText = if (isReached) {
        "Goal Achieved! ($percent%)"
    } else {
        "${formatInr(goalPaise - safeSavings)} to go ($percent%)"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Savings Goal",
                style = MaterialTheme.typography.labelLarge,
                color = NoxTextPrimary
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }

        NoxProgressBar(progress = progress, fillColor = accent)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Saved: ${formatInr(safeSavings)}",
                style = MaterialTheme.typography.labelSmall,
                color = NoxTextSecondary
            )
            Text(
                text = "Target: ${formatInr(goalPaise)}",
                style = MaterialTheme.typography.labelSmall,
                color = NoxTextSecondary
            )
        }
    }
}

@Composable
private fun NoxProgressBar(
    progress: Float,
    fillColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(NoxBorderSubtle)
    ) {
        if (progress > 0f) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(fillColor)
            )
        }
    }
}
