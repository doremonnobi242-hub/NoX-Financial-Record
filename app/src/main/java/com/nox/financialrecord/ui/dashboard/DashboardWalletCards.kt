package com.nox.financialrecord.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.theme.NoxBorderSubtle
import com.nox.financialrecord.ui.theme.NoxCardElevated
import com.nox.financialrecord.ui.theme.NoxCardSurface
import com.nox.financialrecord.ui.theme.NoxElectricPurple
import com.nox.financialrecord.ui.theme.NoxIncomeGreen
import com.nox.financialrecord.ui.theme.NoxPurpleBorder
import com.nox.financialrecord.ui.theme.NoxSavingsAmber
import com.nox.financialrecord.ui.theme.NoxSoftViolet
import com.nox.financialrecord.ui.theme.NoxSpendRed
import com.nox.financialrecord.ui.theme.NoxTextMuted
import com.nox.financialrecord.ui.theme.NoxTextPrimary
import com.nox.financialrecord.ui.theme.NoxTextSecondary
import com.nox.financialrecord.ui.theme.NoxTransferCyan
import com.nox.financialrecord.ui.theme.NoxViolet

@Composable
fun CurrentBalanceWalletCard(
    balancePaise: Long,
    isUnlocked: Boolean,
    onToggleVisibility: () -> Unit,
    onAddClick: () -> Unit,
    onSpendClick: () -> Unit,
    onTransferClick: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WalletCardShell(
        walletType = WalletType.CURRENT,
        icon = Icons.Rounded.AccountBalanceWallet,
        accentColor = NoxElectricPurple,
        balanceText = if (isUnlocked) formatInr(balancePaise) else "₹ ••••••",
        isProtected = true,
        isUnlocked = isUnlocked,
        onToggleVisibility = onToggleVisibility,
        onAddClick = onAddClick,
        onSpendClick = onSpendClick,
        onTransferClick = onTransferClick,
        onHistoryClick = onHistoryClick,
        modifier = modifier
    )
}

@Composable
fun StandardWalletCard(
    walletType: WalletType,
    balancePaise: Long,
    onAddClick: () -> Unit,
    onSpendClick: () -> Unit,
    onTransferClick: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, accentColor) = when (walletType) {
        WalletType.MY_BALANCE -> Icons.Rounded.Payments to NoxViolet
        WalletType.SAVINGS -> Icons.Rounded.Savings to NoxSavingsAmber
        WalletType.CURRENT -> Icons.Rounded.AccountBalanceWallet to NoxElectricPurple
    }

    WalletCardShell(
        walletType = walletType,
        icon = icon,
        accentColor = accentColor,
        balanceText = formatInr(balancePaise),
        isProtected = false,
        isUnlocked = true,
        onToggleVisibility = null,
        onAddClick = onAddClick,
        onSpendClick = onSpendClick,
        onTransferClick = onTransferClick,
        onHistoryClick = onHistoryClick,
        modifier = modifier
    )
}

@Composable
private fun WalletCardShell(
    walletType: WalletType,
    icon: ImageVector,
    accentColor: Color,
    balanceText: String,
    isProtected: Boolean,
    isUnlocked: Boolean,
    onToggleVisibility: (() -> Unit)?,
    onAddClick: () -> Unit,
    onSpendClick: () -> Unit,
    onTransferClick: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onHistoryClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, if (isProtected) NoxPurpleBorder.copy(alpha = 0.7f) else NoxBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, walletType.displayName, tint = accentColor, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(walletType.displayName, style = MaterialTheme.typography.titleMedium, color = NoxTextPrimary)
                        Text(walletType.subtitle, style = MaterialTheme.typography.labelMedium, color = NoxTextSecondary)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isProtected && onToggleVisibility != null) {
                        IconButton(
                            onClick = onToggleVisibility,
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(NoxCardElevated)
                        ) {
                            Icon(
                                imageVector = if (isUnlocked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (isUnlocked) "Hide balance" else "Show balance",
                                tint = NoxSoftViolet,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(NoxCardElevated)
                        ) {
                            Icon(Icons.Rounded.MoreVert, "Wallet options", tint = NoxTextSecondary, modifier = Modifier.size(19.dp))
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(NoxCardElevated)
                        ) {
                            WalletMenuOption("Add Money", Icons.Rounded.Add, NoxIncomeGreen) {
                                menuExpanded = false; onAddClick()
                            }
                            WalletMenuOption("Spend Money", Icons.Rounded.Remove, NoxSpendRed) {
                                menuExpanded = false; onSpendClick()
                            }
                            WalletMenuOption("Self Transfer", Icons.Rounded.SwapHoriz, NoxTransferCyan) {
                                menuExpanded = false; onTransferClick()
                            }
                            WalletMenuOption("View History", Icons.Rounded.History, NoxViolet) {
                                menuExpanded = false; onHistoryClick()
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                AnimatedContent(targetState = balanceText, label = "WalletBalanceValue") { displayAmount ->
                    Text(displayAmount, style = MaterialTheme.typography.headlineMedium, color = NoxTextPrimary)
                }
                Text("Tap for history ›", style = MaterialTheme.typography.labelSmall, color = NoxTextMuted)
            }
        }
    }
}

@Composable
private fun WalletMenuOption(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.bodyMedium, color = NoxTextPrimary) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp)) },
        onClick = onClick
    )
}
