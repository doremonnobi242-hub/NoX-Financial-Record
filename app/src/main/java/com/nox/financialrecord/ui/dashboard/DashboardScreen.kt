package com.nox.financialrecord.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.theme.NoxCardElevated
import com.nox.financialrecord.ui.theme.NoxDeepPurpleGlow
import com.nox.financialrecord.ui.theme.NoxPureBlack
import com.nox.financialrecord.ui.theme.NoxSoftViolet
import com.nox.financialrecord.ui.theme.NoxTextPrimary
import com.nox.financialrecord.ui.theme.NoxTextSecondary
import com.nox.financialrecord.ui.theme.NoxViolet

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    snackbarHostState: SnackbarHostState,
    onToggleCurrentVisibility: () -> Unit,
    onAddClick: (WalletType?) -> Unit,
    onSpendClick: (WalletType?) -> Unit,
    onTransferClick: (WalletType?) -> Unit,
    onHistoryClick: (WalletType?) -> Unit,
    onTransactionClick: (RecentTransactionUi) -> Unit,
    onReportsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val backgroundBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to NoxDeepPurpleGlow.copy(alpha = 0.7f),
            0.28f to NoxPureBlack,
            1.0f to NoxPureBlack
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NoxCardElevated,
                        contentColor = NoxTextPrimary,
                        actionColor = NoxSoftViolet
                    )
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "header") {
                    DashboardHeader(
                        onReportsClick = onReportsClick,
                        onSettingsClick = onSettingsClick
                    )
                }

                item(key = "hero") {
                    TotalMoneyHeroCard(
                        totalMoneyPaise = state.totalMoneyPaise,
                        isCurrentUnlocked = state.isCurrentBalanceUnlocked,
                        onToggleCurrentVisibility = onToggleCurrentVisibility
                    )
                }

                item(key = "quick_actions") {
                    QuickActionBar(
                        onAddClick = { onAddClick(null) },
                        onSpendClick = { onSpendClick(null) },
                        onTransferClick = { onTransferClick(null) },
                        onHistoryClick = { onHistoryClick(null) }
                    )
                }

                if (state.alerts.hasAnyVisibleSection) {
                    item(key = "alerts") {
                        DashboardAlertsSection(
                            alerts = state.alerts,
                            onManageLimitsClick = onSettingsClick
                        )
                    }
                }

                item(key = "wallets_title") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Wallets", style = MaterialTheme.typography.titleLarge, color = NoxTextPrimary)
                        Text("3 Independent", style = MaterialTheme.typography.labelMedium, color = NoxSoftViolet)
                    }
                }

                item(key = "wallet_current") {
                    CurrentBalanceWalletCard(
                        balancePaise = state.currentBalancePaise,
                        isUnlocked = state.isCurrentBalanceUnlocked,
                        onToggleVisibility = onToggleCurrentVisibility,
                        onAddClick = { onAddClick(WalletType.CURRENT) },
                        onSpendClick = { onSpendClick(WalletType.CURRENT) },
                        onTransferClick = { onTransferClick(WalletType.CURRENT) },
                        onHistoryClick = { onHistoryClick(WalletType.CURRENT) }
                    )
                }

                item(key = "wallet_my") {
                    StandardWalletCard(
                        walletType = WalletType.MY_BALANCE,
                        balancePaise = state.myBalancePaise,
                        onAddClick = { onAddClick(WalletType.MY_BALANCE) },
                        onSpendClick = { onSpendClick(WalletType.MY_BALANCE) },
                        onTransferClick = { onTransferClick(WalletType.MY_BALANCE) },
                        onHistoryClick = { onHistoryClick(WalletType.MY_BALANCE) }
                    )
                }

                item(key = "wallet_savings") {
                    StandardWalletCard(
                        walletType = WalletType.SAVINGS,
                        balancePaise = state.savingsBalancePaise,
                        onAddClick = { onAddClick(WalletType.SAVINGS) },
                        onSpendClick = { onSpendClick(WalletType.SAVINGS) },
                        onTransferClick = { onTransferClick(WalletType.SAVINGS) },
                        onHistoryClick = { onHistoryClick(WalletType.SAVINGS) }
                    )
                }

                item(key = "recent_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Activity", style = MaterialTheme.typography.titleLarge, color = NoxTextPrimary)
                        TextButton(onClick = { onHistoryClick(null) }) {
                            Text("View All", style = MaterialTheme.typography.labelLarge, color = NoxViolet)
                        }
                    }
                }

                if (state.recentTransactions.isEmpty()) {
                    item(key = "empty_recent") { EmptyTransactionsCard() }
                } else {
                    items(items = state.recentTransactions, key = { it.id }) { tx ->
                        RecentTransactionRow(
                            transaction = tx,
                            onClick = { onTransactionClick(tx) }
                        )
                    }
                }

                item(key = "bottom_space") { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    onReportsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("NoX Financial Record", style = MaterialTheme.typography.titleLarge, color = NoxTextPrimary)
            Text("Personal Bookkeeping • Theme NoX", style = MaterialTheme.typography.labelMedium, color = NoxTextSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = onReportsClick,
                modifier = Modifier.size(40.dp).clip(CircleShape).background(NoxCardElevated)
            ) {
                Icon(Icons.Rounded.BarChart, "Reports", tint = NoxSoftViolet, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(40.dp).clip(CircleShape).background(NoxCardElevated)
            ) {
                Icon(Icons.Rounded.Settings, "Settings", tint = NoxTextSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}
