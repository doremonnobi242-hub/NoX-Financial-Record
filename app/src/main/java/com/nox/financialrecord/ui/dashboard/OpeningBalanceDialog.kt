package com.nox.financialrecord.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nox.financialrecord.ui.theme.NoxBorderSubtle
import com.nox.financialrecord.ui.theme.NoxCardElevated
import com.nox.financialrecord.ui.theme.NoxCardSurface
import com.nox.financialrecord.ui.theme.NoxElectricPurple
import com.nox.financialrecord.ui.theme.NoxPurpleBorder
import com.nox.financialrecord.ui.theme.NoxSoftViolet
import com.nox.financialrecord.ui.theme.NoxSpendRed
import com.nox.financialrecord.ui.theme.NoxTextMuted
import com.nox.financialrecord.ui.theme.NoxTextPrimary
import com.nox.financialrecord.ui.theme.NoxTextSecondary

@Composable
fun OpeningBalanceDialog(
    isSaving: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSave: (currentInput: String, myBalanceInput: String, savingsInput: String) -> Unit,
    onSkip: () -> Unit
) {
    var currentInput by remember { mutableStateOf("") }
    var myBalanceInput by remember { mutableStateOf("") }
    var savingsInput by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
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
                    .padding(22.dp)
            ) {
                Text(
                    text = "Set Opening Balances",
                    style = MaterialTheme.typography.titleLarge,
                    color = NoxTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Starting money enter karo (ye income mein count nahi hoga). Blank chhodne par ₹0 save hoga.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NoxTextSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                OpeningAmountField(
                    label = "Current Balance (PIN-protected)",
                    value = currentInput,
                    enabled = !isSaving,
                    onValueChange = {
                        currentInput = it
                        onClearError()
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))

                OpeningAmountField(
                    label = "My Balance (Daily tracking)",
                    value = myBalanceInput,
                    enabled = !isSaving,
                    onValueChange = {
                        myBalanceInput = it
                        onClearError()
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))

                OpeningAmountField(
                    label = "Savings Vault",
                    value = savingsInput,
                    enabled = !isSaving,
                    onValueChange = {
                        savingsInput = it
                        onClearError()
                    }
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NoxSpendRed
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSkip,
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NoxBorderSubtle)
                    ) {
                        Text("Start at ₹0", color = NoxTextSecondary)
                    }

                    Button(
                        onClick = { onSave(currentInput, myBalanceInput, savingsInput) },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NoxElectricPurple,
                            contentColor = NoxTextPrimary
                        )
                    ) {
                        Text(if (isSaving) "Saving..." else "Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun OpeningAmountField(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text("0", color = NoxTextMuted) },
        prefix = { Text("₹ ", color = NoxSoftViolet) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NoxElectricPurple,
            unfocusedBorderColor = NoxBorderSubtle,
            focusedContainerColor = NoxCardElevated,
            unfocusedContainerColor = NoxCardElevated,
            focusedTextColor = NoxTextPrimary,
            unfocusedTextColor = NoxTextPrimary,
            focusedLabelColor = NoxSoftViolet,
            unfocusedLabelColor = NoxTextSecondary,
            cursorColor = NoxElectricPurple
        )
    )
}
