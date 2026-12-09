package com.nox.financialrecord.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.ui.dashboard.*
import com.nox.financialrecord.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    transaction: TransactionEntity,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onEditClick: (TransactionEntity) -> Unit,
    onDeleteConfirm: (Long) -> Unit
) {
    var confirmDelete by remember(transaction.id) { mutableStateOf(false) }
    val txType = runCatching { TransactionType.valueOf(transaction.type) }.getOrDefault(TransactionType.SPEND)
    val (accent, prefix) = when (txType) {
        TransactionType.ADD -> NoxIncomeGreen to "+"
        TransactionType.SPEND -> NoxSpendRed to "-"
        TransactionType.TRANSFER -> NoxTransferCyan to ""
        TransactionType.OPENING -> NoxViolet to ""
    }
    val fromText = when (txType) {
        TransactionType.ADD -> transaction.categoryOrSource
        TransactionType.SPEND -> walletDisplayName(transaction.sourceWallet)
        TransactionType.TRANSFER -> walletDisplayName(transaction.sourceWallet)
        TransactionType.OPENING -> "Initial Setup"
    }
    val toText = when (txType) {
        TransactionType.ADD -> walletDisplayName(transaction.destinationWallet)
        TransactionType.SPEND -> transaction.categoryOrSource
        TransactionType.TRANSFER -> walletDisplayName(transaction.destinationWallet)
        TransactionType.OPENING -> walletDisplayName(transaction.destinationWallet)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        sheetState = sheetState,
        containerColor = NoxCardSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = NoxBorderSubtle) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = txType.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text("Entry #${transaction.id} • ${transaction.status}", style = MaterialTheme.typography.labelMedium, color = NoxTextMuted)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("$prefix${formatInr(transaction.amountPaise)}", style = MaterialTheme.typography.displaySmall, color = accent, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NoxCardElevated,
                border = BorderStroke(1.dp, NoxBorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailRow("From", fromText)
                    DetailRow("To", toText)
                    DetailRow("Reason", transaction.reason)
                    DetailRow("Category / Source", transaction.categoryOrSource)
                    DetailRow("Date & Time", formatTimestamp(transaction.timestampMillis))
                    if (transaction.note.isNotBlank()) DetailRow("Note", transaction.note)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (txType == TransactionType.OPENING) {
                Text("Opening balance entry is locked to protect starting ledger.", style = MaterialTheme.typography.bodyMedium, color = NoxTextSecondary)
            } else if (confirmDelete) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = NoxSpendRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NoxSpendRed.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Delete this transaction? Wallet balance automatically recalculate hoga.", style = MaterialTheme.typography.bodyMedium, color = NoxTextPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { confirmDelete = false },
                                enabled = !isProcessing,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, NoxBorderSubtle)
                            ) { Text("Cancel", color = NoxTextSecondary) }
                            Button(
                                onClick = { onDeleteConfirm(transaction.id) },
                                enabled = !isProcessing,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NoxSpendRed)
                            ) { Text(if (isProcessing) "Deleting..." else "Confirm Delete") }
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NoxSpendRed.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.Delete, null, tint = NoxSpendRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete", color = NoxSpendRed)
                    }
                    Button(
                        onClick = { onEditClick(transaction) },
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NoxElectricPurple)
                    ) {
                        Icon(Icons.Rounded.Edit, null, tint = NoxTextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit", color = NoxTextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = NoxTextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = NoxTextPrimary)
    }
}

private fun walletDisplayName(key: String?): String {
    if (key.isNullOrBlank()) return "Wallet"
    return runCatching { WalletType.valueOf(key).displayName }.getOrDefault(key)
}
