package com.nox.financialrecord.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.dashboard.TransactionType
import com.nox.financialrecord.ui.dashboard.WalletType
import com.nox.financialrecord.ui.dashboard.formatInr
import com.nox.financialrecord.ui.theme.*
import com.nox.financialrecord.ui.transactions.noxTextFieldColors

@Composable
fun HistoryFilterSection(
    filters: HistoryFilters,
    onQueryChange: (String) -> Unit,
    onPeriodSelected: (HistoryPeriod) -> Unit,
    onWalletSelected: (WalletType?) -> Unit,
    onTypeSelected: (TransactionType?) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = filters.query,
            onValueChange = onQueryChange,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search reason, category, note...", color = NoxTextMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = NoxTextSecondary) },
            trailingIcon = {
                if (filters.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, "Clear search", tint = NoxTextSecondary)
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = noxTextFieldColors()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(HistoryPeriod.entries) { period ->
                FilterChipItem(
                    label = period.label,
                    selected = filters.period == period,
                    accent = NoxElectricPurple,
                    onClick = { onPeriodSelected(period) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChipItem("All Wallets", filters.wallet == null, NoxViolet) {
                    onWalletSelected(null)
                }
            }
            items(WalletType.entries) { wallet ->
                val shortName = when (wallet) {
                    WalletType.CURRENT -> "Current"
                    WalletType.MY_BALANCE -> "My Balance"
                    WalletType.SAVINGS -> "Savings"
                }
                FilterChipItem(shortName, filters.wallet == wallet, NoxViolet) {
                    onWalletSelected(wallet)
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChipItem("All Types", filters.type == null, NoxSoftViolet) { onTypeSelected(null) } }
            item { FilterChipItem("ADD", filters.type == TransactionType.ADD, NoxIncomeGreen) { onTypeSelected(TransactionType.ADD) } }
            item { FilterChipItem("SPEND", filters.type == TransactionType.SPEND, NoxSpendRed) { onTypeSelected(TransactionType.SPEND) } }
            item { FilterChipItem("Transfer", filters.type == TransactionType.TRANSFER, NoxTransferCyan) { onTypeSelected(TransactionType.TRANSFER) } }
        }
    }
}

@Composable
fun HistorySummaryStrip(
    totalAddedPaise: Long,
    totalSpentPaise: Long,
    totalTransferPaise: Long
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryStatBox("Added", formatInr(totalAddedPaise), NoxIncomeGreen, Modifier.weight(1f))
        SummaryStatBox("Spent", formatInr(totalSpentPaise), NoxSpendRed, Modifier.weight(1f))
        SummaryStatBox("Transfer", formatInr(totalTransferPaise), NoxTransferCyan, Modifier.weight(1f))
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, NoxBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = NoxTextSecondary)
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else NoxCardElevated,
        border = BorderStroke(1.dp, if (selected) accent else NoxBorderSubtle)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) accent else NoxTextPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
