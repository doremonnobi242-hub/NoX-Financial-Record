package com.nox.financialrecord.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.ui.dashboard.TransactionType
import com.nox.financialrecord.ui.theme.*
import com.nox.financialrecord.ui.transactions.noxTextFieldColors

@Composable
fun EditTransactionDialog(
    transaction: TransactionEntity,
    availableTags: List<String>,
    isSaving: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSave: (amountInput: String, tag: String, reason: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val txType = runCatching { TransactionType.valueOf(transaction.type) }.getOrDefault(TransactionType.SPEND)
    val isTransfer = txType == TransactionType.TRANSFER
    val accent = when (txType) {
        TransactionType.ADD -> NoxIncomeGreen
        TransactionType.SPEND -> NoxSpendRed
        TransactionType.TRANSFER -> NoxTransferCyan
        TransactionType.OPENING -> NoxViolet
    }

    var amountInput by remember(transaction) { mutableStateOf(paiseToEditString(transaction.amountPaise)) }
    var selectedTag by remember(transaction) { mutableStateOf(transaction.categoryOrSource) }
    var reason by remember(transaction) { mutableStateOf(transaction.reason) }
    var note by remember(transaction) { mutableStateOf(transaction.note) }

    val tagOptions = remember(availableTags, transaction.categoryOrSource) {
        if (transaction.categoryOrSource.isNotBlank() && transaction.categoryOrSource !in availableTags) {
            (listOf(transaction.categoryOrSource) + availableTags).distinct()
        } else {
            availableTags.distinct()
        }
    }

    Dialog(onDismissRequest = { if (!isSaving) onDismiss() }) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = NoxCardSurface,
            border = BorderStroke(1.dp, NoxPurpleBorder.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text("Edit ${txType.label}", style = MaterialTheme.typography.titleLarge, color = NoxTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Balances will recalculate automatically.", style = MaterialTheme.typography.bodySmall, color = NoxTextSecondary)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it; onClearError() },
                    enabled = !isSaving,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Amount (₹) *") },
                    prefix = { Text("₹ ", color = accent, fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = noxTextFieldColors()
                )

                if (!isTransfer && tagOptions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (txType == TransactionType.ADD) "Income Source" else "Spend Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = NoxTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tagOptions, key = { it }) { tag ->
                            val isSelected = tag == selectedTag
                            Surface(
                                onClick = { if (!isSaving) { selectedTag = tag; onClearError() } },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) accent.copy(alpha = 0.18f) else NoxCardElevated,
                                border = BorderStroke(1.dp, if (isSelected) accent else NoxBorderSubtle)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) accent else NoxTextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; onClearError() },
                    enabled = !isSaving,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Reason (Mandatory) *") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(14.dp),
                    colors = noxTextFieldColors()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    enabled = !isSaving,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Note (Optional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(14.dp),
                    colors = noxTextFieldColors()
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = NoxSpendRed)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NoxBorderSubtle)
                    ) { Text("Cancel", color = NoxTextSecondary) }

                    Button(
                        onClick = { onSave(amountInput, selectedTag, reason, note) },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NoxElectricPurple, contentColor = NoxTextPrimary)
                    ) { Text(if (isSaving) "Saving..." else "Save") }
                }
            }
        }
    }
}

private fun paiseToEditString(paise: Long): String {
    val rupees = paise / 100L
    val rem = paise % 100L
    return if (rem == 0L) rupees.toString() else "$rupees.${rem.toString().padStart(2, '0')}"
}
