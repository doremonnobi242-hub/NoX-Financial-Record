package com.nox.financialrecord.ui.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nox.financialrecord.ui.theme.*
import com.nox.financialrecord.ui.transactions.noxTextFieldColors

@Composable
fun PinSetupDialog(
    isProcessing: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onConfirm: (primary: String, confirm: String, recovery: String, confirmRecovery: String) -> Unit,
    onDismiss: () -> Unit
) {
    var primaryPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var recoveryPin by remember { mutableStateOf("") }
    var confirmRecoveryPin by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!isProcessing) onDismiss() }) {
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
                Text("Setup Vault PIN", style = MaterialTheme.typography.titleLarge, color = NoxTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Current Balance hide/unhide ke liye 4–6 digit Primary PIN aur ek alag Recovery PIN set karo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NoxTextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))

                NoxPinInputField(
                    label = "Primary PIN (4–6 digits)",
                    value = primaryPin,
                    enabled = !isProcessing,
                    onValueChange = { primaryPin = it; onClearError() }
                )
                Spacer(modifier = Modifier.height(10.dp))

                NoxPinInputField(
                    label = "Confirm Primary PIN",
                    value = confirmPin,
                    enabled = !isProcessing,
                    onValueChange = { confirmPin = it; onClearError() }
                )
                Spacer(modifier = Modifier.height(14.dp))

                NoxPinInputField(
                    label = "Recovery PIN (Must be different)",
                    value = recoveryPin,
                    enabled = !isProcessing,
                    onValueChange = { recoveryPin = it; onClearError() }
                )
                Spacer(modifier = Modifier.height(10.dp))

                NoxPinInputField(
                    label = "Confirm Recovery PIN",
                    value = confirmRecoveryPin,
                    enabled = !isProcessing,
                    onValueChange = { confirmRecoveryPin = it; onClearError() }
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = NoxSpendRed)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NoxBorderSubtle)
                    ) { Text("Cancel", color = NoxTextSecondary) }

                    Button(
                        onClick = { onConfirm(primaryPin, confirmPin, recoveryPin, confirmRecoveryPin) },
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NoxElectricPurple, contentColor = NoxTextPrimary)
                    ) { Text(if (isProcessing) "Securing..." else "Save PIN") }
                }
            }
        }
    }
}

@Composable
internal fun NoxPinInputField(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val digitsOnly = raw.filter { it.isDigit() }.take(6)
            onValueChange(digitsOnly)
        },
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text("••••", color = NoxTextMuted) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = RoundedCornerShape(14.dp),
        colors = noxTextFieldColors()
    )
}
