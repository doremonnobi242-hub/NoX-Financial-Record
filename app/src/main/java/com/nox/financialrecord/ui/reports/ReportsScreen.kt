package com.nox.financialrecord.ui.reports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.dashboard.formatInr
import com.nox.financialrecord.ui.theme.*
import kotlin.math.abs

@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    BackHandler(onBack = onBack)

    val netColor = when {
        state.netFlowPaise > 0L -> NoxIncomeGreen
        state.netFlowPaise < 0L -> NoxSpendRed
        else -> NoxTextPrimary
    }
    val netPrefix = when {
        state.netFlowPaise > 0L -> "+"
        state.netFlowPaise < 0L -> "-"
        else -> ""
    }
    val savingsColor = when {
        state.savingsRatePercent > 0 -> NoxIncomeGreen
        state.savingsRatePercent < 0 -> NoxSpendRed
        else -> NoxSoftViolet
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { ReportsTopHeader(entryCount = state.transactionCount, onBack = onBack) }

            item { PeriodFilterRow(selected = state.period, onSelect = viewModel::selectPeriod) }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportStatCard("Total Added", formatInr(state.totalAddedPaise), NoxIncomeGreen, Modifier.weight(1f))
                        ReportStatCard("Total Spent", formatInr(state.totalSpentPaise), NoxSpendRed, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportStatCard(
                            label = "Net Cashflow",
                            value = "$netPrefix${formatInr(abs(state.netFlowPaise))}",
                            accent = netColor,
                            modifier = Modifier.weight(1f)
                        )
                        ReportStatCard(
                            label = "Savings Rate",
                            value = if (state.totalAddedPaise > 0L) "${state.savingsRatePercent}%" else "—",
                            accent = savingsColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (state.totalTransferPaise > 0L) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = NoxTransferCyan.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, NoxTransferCyan.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Self Transfers (Excluded)", style = MaterialTheme.typography.bodySmall, color = NoxTextSecondary)
                            Text(formatInr(state.totalTransferPaise), style = MaterialTheme.typography.bodyMedium, color = NoxTransferCyan, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item { IncomeVsSpendBarCard(bars = state.trendBars) }

            item {
                CategoryDonutCard(
                    title = "Spending Breakdown",
                    centerLabel = "Total Spent",
                    totalPaise = state.totalSpentPaise,
                    slices = state.spendBreakdown,
                    emptyMessage = "Is period mein koi spend entry nahi hai."
                )
            }

            item {
                CategoryDonutCard(
                    title = "Income Sources",
                    centerLabel = "Total Added",
                    totalPaise = state.totalAddedPaise,
                    slices = state.incomeBreakdown,
                    emptyMessage = "Is period mein koi income entry nahi hai."
                )
            }
        }
    }
}

@Composable
private fun ReportsTopHeader(entryCount: Int, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onBack),
            shape = RoundedCornerShape(12.dp),
            color = NoxCardSurface,
            border = BorderStroke(1.dp, NoxBorderSubtle)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("←", style = MaterialTheme.typography.titleMedium, color = NoxTextPrimary, fontWeight = FontWeight.Bold)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Reports & Analytics", style = MaterialTheme.typography.titleLarge, color = NoxTextPrimary, fontWeight = FontWeight.Bold)
            Text("$entryCount entries in selected period", style = MaterialTheme.typography.bodySmall, color = NoxTextSecondary)
        }
    }
}

@Composable
private fun PeriodFilterRow(selected: ReportPeriod, onSelect: (ReportPeriod) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReportPeriod.values().forEach { period ->
            val active = period == selected
            Surface(
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onSelect(period) },
                shape = RoundedCornerShape(12.dp),
                color = if (active) NoxElectricPurple else NoxCardSurface,
                border = BorderStroke(1.dp, if (active) NoxPurpleBorder else NoxBorderSubtle)
            ) {
                Text(
                    text = period.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) NoxTextPrimary else NoxTextSecondary,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun ReportStatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, NoxBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = NoxTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
