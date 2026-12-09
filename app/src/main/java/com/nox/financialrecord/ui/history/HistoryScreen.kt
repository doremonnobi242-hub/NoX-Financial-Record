package com.nox.financialrecord.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.data.repository.toRecentUi
import com.nox.financialrecord.ui.dashboard.TransactionType
import com.nox.financialrecord.ui.dashboard.formatInr
import com.nox.financialrecord.ui.dashboard.formatTimestamp
import com.nox.financialrecord.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsState()
    val hasActiveFilter = state.filters.query.isNotEmpty() ||
        state.filters.wallet != null ||
        state.filters.type != null ||
        state.filters.period != HistoryPeriod.ALL

    Scaffold(
        containerColor = NoxPureBlack,
        topBar = {
            TopAppBar(
                title = { Text("Transaction History", color = NoxTextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = NoxTextPrimary)
                    }
                },
                actions = {
                    if (hasActiveFilter) {
                        TextButton(onClick = { viewModel.clearFilters() }) {
                            Text("Reset", color = NoxSoftViolet)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NoxPureBlack)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                HistoryFilterSection(
                    filters = state.filters,
                    onQueryChange = viewModel::updateQuery,
                    onPeriodSelected = viewModel::selectPeriod,
                    onWalletSelected = viewModel::selectWallet,
                    onTypeSelected = viewModel::selectType
                )
            }
            item {
                HistorySummaryStrip(
                    totalAddedPaise = state.totalAddedPaise,
                    totalSpentPaise = state.totalSpentPaise,
                    totalTransferPaise = state.totalTransferPaise
                )
            }
            if (state.transactions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = NoxCardSurface,
                        border = BorderStroke(1.dp, NoxBorderSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No transactions found", style = MaterialTheme.typography.titleMedium, color = NoxTextPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Filter change karo ya nayi entry add karo.", style = MaterialTheme.typography.bodyMedium, color = NoxTextSecondary)
                        }
                    }
                }
            } else {
                items(items = state.transactions, key = { it.id }) { tx ->
                    HistoryTransactionRow(tx = tx, onClick = { onTransactionClick(tx) })
                }
            }
        }
    }
}

@Composable
private fun HistoryTransactionRow(
    tx: TransactionEntity,
    onClick: () -> Unit
) {
    val ui = tx.toRecentUi()
    val (accent, prefix) = when (ui.type) {
        TransactionType.ADD -> NoxIncomeGreen to "+"
        TransactionType.SPEND -> NoxSpendRed to "-"
        TransactionType.TRANSFER -> NoxTransferCyan to ""
        TransactionType.OPENING -> NoxViolet to ""
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, NoxBorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = ui.type.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ui.reason,
                    style = MaterialTheme.typography.bodyLarge,
                    color = NoxTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${ui.walletSummary} • ${ui.categoryOrSource}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NoxTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatTimestamp(ui.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = NoxTextMuted
                )
            }
            Text(
                text = "$prefix${formatInr(ui.amountPaise)}",
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
