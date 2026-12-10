package com.nox.financialrecord.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.data.local.TagTypes
import com.nox.financialrecord.data.repository.BackupPreview
import com.nox.financialrecord.data.repository.FinancialLimits
import com.nox.financialrecord.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun RestoreConfirmDialog(
    preview: BackupPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateLabel = if (preview.exportedAtMillis > 0L) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(preview.exportedAtMillis))
    } else {
        "Unknown"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NoxCardSurface,
        title = { Text("Confirm Offline Restore", color = NoxTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Backup verified! File details:", style = MaterialTheme.typography.bodySmall, color = NoxTextSecondary)
                Text("• Exported: $dateLabel", style = MaterialTheme.typography.bodySmall, color = NoxTextPrimary)
                Text("• Wallets: ${preview.walletCount}", style = MaterialTheme.typography.bodySmall, color = NoxTextPrimary)
                Text("• Transactions: ${preview.transactionCount}", style = MaterialTheme.typography.bodySmall, color = NoxTextPrimary)
                Text("• Custom Tags: ${preview.customTagCount}", style = MaterialTheme.typography.bodySmall, color = NoxTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Warning: Phone mein abhi jo local wallets aur transactions hain, wo is backup se replace ho jayenge.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NoxSpendRed
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = NoxSpendRed, contentColor = NoxTextPrimary)
            ) {
                Text("Restore Now", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NoxTextSecondary)
            }
        }
    )
}

@Composable
internal fun FinancialLimitsDialog(
    currentLimits: FinancialLimits,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var budget by remember(currentLimits) { mutableStateOf(paiseToEditableRupees(currentLimits.monthlyBudgetPaise)) }
    var goal by remember(currentLimits) { mutableStateOf(paiseToEditableRupees(currentLimits.savingsGoalPaise)) }
    var lowBalance by remember(currentLimits) { mutableStateOf(paiseToEditableRupees(currentLimits.lowBalanceWarningPaise)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NoxCardSurface,
        title = { Text("Budgets & Alerts", color = NoxTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Blank ya 0 rakhne par wo limit/alert off rahega.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NoxTextSecondary
                )
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it; onClearError() },
                    label = { Text("Monthly Spend Budget (₹)") },
                    placeholder = { Text("e.g. 5000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = noxDialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it; onClearError() },
                    label = { Text("Savings Goal (₹)") },
                    placeholder = { Text("e.g. 20000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = noxDialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lowBalance,
                    onValueChange = { lowBalance = it; onClearError() },
                    label = { Text("Low-Balance Warning (₹)") },
                    placeholder = { Text("e.g. 500") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = noxDialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, style = MaterialTheme.typography.labelSmall, color = NoxSpendRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(budget, goal, lowBalance) },
                colors = ButtonDefaults.buttonColors(containerColor = NoxElectricPurple, contentColor = NoxTextPrimary)
            ) {
                Text("Save Limits", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NoxTextSecondary)
            }
        }
    )
}

@Composable
internal fun AddCustomTagDialog(
    tagType: String,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isIncome = tagType == TagTypes.INCOME_SOURCE
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NoxCardSurface,
        title = {
            Text(
                text = if (isIncome) "Add Income Source" else "Add Spend Category",
                color = NoxTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 30) { name = it; onClearError() } },
                    label = { Text(if (isIncome) "Source Name" else "Category Name") },
                    placeholder = { Text(if (isIncome) "e.g. Freelance, Dividend" else "e.g. Gym, College") },
                    singleLine = true,
                    colors = noxDialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, style = MaterialTheme.typography.labelSmall, color = NoxSpendRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name) },
                colors = ButtonDefaults.buttonColors(containerColor = NoxElectricPurple, contentColor = NoxTextPrimary)
            ) {
                Text("Add", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NoxTextSecondary)
            }
        }
    )
}

@Composable
internal fun ChangeVaultPinDialog(
    errorMessage: String?,
    onClearError: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NoxCardSurface,
        title = { Text("Change Vault PIN", color = NoxTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Naya PIN 4–6 digits ka hona chahiye aur Recovery PIN se alag hona chahiye.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NoxTextSecondary
                )
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it.filter(Char::isDigit).take(6); onClearError() },
                    label = { Text("Current Vault PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = noxDialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter(Char::isDigit).take(6); onClearError() },
                    label = { Text("New Vault PIN (4-6 digits)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = noxDialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter(Char::isDigit).take(6); onClearError() },
                    label = { Text("Confirm New PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = noxDialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, style = MaterialTheme.typography.labelSmall, color = NoxSpendRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(currentPin, newPin, confirmPin) },
                colors = ButtonDefaults.buttonColors(containerColor = NoxElectricPurple, contentColor = NoxTextPrimary)
            ) {
                Text("Update PIN", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NoxTextSecondary)
            }
        }
    )
}

@Composable
private fun noxDialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NoxElectricPurple,
    unfocusedBorderColor = NoxBorderSubtle,
    focusedLabelColor = NoxSoftViolet,
    unfocusedLabelColor = NoxTextSecondary,
    focusedTextColor = NoxTextPrimary,
    unfocusedTextColor = NoxTextPrimary,
    cursorColor = NoxElectricPurple
)

private fun paiseToEditableRupees(paise: Long): String {
    if (paise <= 0L) return ""
    val rupees = paise / 100L
    val rem = paise % 100L
    return if (rem == 0L) rupees.toString() else "$rupees.${rem.toString().padStart(2, '0')}"
}
