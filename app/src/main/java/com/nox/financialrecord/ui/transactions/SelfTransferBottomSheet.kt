package com.nox.financialrecord.ui.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.dashboard.WalletType
import com.nox.financialrecord.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelfTransferBottomSheet(
    initialFromWallet: WalletType?,
    viewModel: TransferViewModel,
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit
) {
    val isSubmitting by viewModel.isSubmitting.collectAsState()
    val startFrom = initialFromWallet ?: WalletType.MY_BALANCE
    val startTo = if (startFrom == WalletType.SAVINGS) WalletType.MY_BALANCE else WalletType.SAVINGS

    var fromWallet by remember(initialFromWallet) { mutableStateOf(startFrom) }
    var toWallet by remember(initialFromWallet) { mutableStateOf(startTo) }
    var amountInput by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        containerColor = NoxCardSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = NoxBorderSubtle) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Self Transfer", style = MaterialTheme.typography.titleLarge, color = NoxTextPrimary)
                Text("No Double Count", style = MaterialTheme.typography.labelMedium, color = NoxTransferCyan)
            }

            Spacer(modifier = Modifier.height(16.dp))

            TransferWalletRow(
                label = "From Wallet",
                selectedWallet = fromWallet,
                onSelect = { picked ->
                    if (picked == toWallet) toWallet = fromWallet
                    fromWallet = picked
                    formError = null
                }
            )

            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = {
                        val temp = fromWallet
                        fromWallet = toWallet
                        toWallet = temp
                        formError = null
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(NoxCardElevated)
                ) {
                    Icon(Icons.Rounded.SwapVert, "Swap wallets", tint = NoxTransferCyan, modifier = Modifier.size(20.dp))
                }
            }

            TransferWalletRow(
                label = "To Wallet",
                selectedWallet = toWallet,
                onSelect = { picked ->
                    if (picked == fromWallet) fromWallet = toWallet
                    toWallet = picked
                    formError = null
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = amountInput,
                onValueChange = { amountInput = it; formError = null },
                enabled = !isSubmitting,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Transfer Amount (₹) *") },
                placeholder = { Text("0.00", color = NoxTextMuted) },
                prefix = { Text("₹ ", color = NoxTransferCyan, fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = noxTextFieldColors()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it; formError = null },
                enabled = !isSubmitting,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Reason (Mandatory) *") },
                placeholder = { Text("e.g. Monthly savings, Pocket money top-up", color = NoxTextMuted) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                colors = noxTextFieldColors()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                enabled = !isSubmitting,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Note (Optional)") },
                placeholder = { Text("Extra details agar zaroorat ho...", color = NoxTextMuted) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                colors = noxTextFieldColors()
            )

            if (!formError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(formError!!, style = MaterialTheme.typography.bodyMedium, color = NoxSpendRed)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    viewModel.submitTransfer(
                        fromWallet = fromWallet,
                        toWallet = toWallet,
                        amountInput = amountInput,
                        reason = reason,
                        note = note,
                        onSuccess = onSuccess,
                        onError = { err -> formError = err }
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NoxTransferCyan,
                    contentColor = NoxPureBlack
                )
            ) {
                Text(
                    text = if (isSubmitting) "Transferring..." else "Transfer Money",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TransferWalletRow(
    label: String,
    selectedWallet: WalletType,
    onSelect: (WalletType) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = NoxTextSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WalletType.entries.forEach { wallet ->
                val isSelected = wallet == selectedWallet
                val shortName = when (wallet) {
                    WalletType.CURRENT -> "Current"
                    WalletType.MY_BALANCE -> "My Balance"
                    WalletType.SAVINGS -> "Savings"
                }
                Surface(
                    onClick = { onSelect(wallet) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) NoxTransferCyan.copy(alpha = 0.16f) else NoxCardElevated,
                    border = BorderStroke(1.dp, if (isSelected) NoxTransferCyan else NoxBorderSubtle)
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = shortName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) NoxTransferCyan else NoxTextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
