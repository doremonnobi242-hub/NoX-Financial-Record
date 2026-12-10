package com.nox.financialrecord.ui.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nox.financialrecord.ui.theme.*

@Composable
fun PinUnlockDialog(
    isProcessing: Boolean,
    lockoutSeconds: Long,
    errorMessage: String?,
    onClearError: () -> Unit,
    onUnlock: (pin: String) -> Unit,
    onRecover: (recoveryPin: String, newPin: String, confirmNewPin: String) -> Unit,
    onDismiss: () -> Unit
) {
    var recoveryMode by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var recoveryPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmNewPin by remember { mutableStateOf("") }

    val isLockedOut = lockoutSeconds > 0L
    val inputsEnabled = !isProcessing && !isLockedOut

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
                Text(
                    text = if (recoveryMode) "Reset Vault PIN" else "Unlock Current Balance",
                    style = MaterialTheme.typography.titleLarge,
                    color = NoxTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (recoveryMode) {
                        "Recovery PIN verify karke naya Primary PIN set karo."
                    } else {
                        "Current Balance aur Total Money dekhne ke liye apna PIN enter karo."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NoxTextSecondary
                )

                if (isLockedOut) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = NoxSpendRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NoxSpendRed.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Too many wrong attempts. ${lockoutSeconds}s baad try karo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NoxSpendRed,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (!recoveryMode) {
                    NoxPinInputField(
                        label = "Enter Vault PIN",
                        value = pinInput,
                        enabled = inputsEnabled,
                        onValueChange = { pinInput = it; onClearError() }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        TextButton(
                            onClick = {
                                recoveryMode = true
                                pinInput = ""
                                onClearError()
                            },
                            enabled = !isProcessing
                        ) {
                            Text("Forgot PIN?", color = NoxSoftViolet)
                        }
                    }
                } else {
                    NoxPinInputField(
                        label = "Recovery PIN",
                        value = recoveryPin,
                        enabled = inputsEnabled,
                        onValueChange = { recoveryPin = it; onClearError() }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    NoxPinInputField(
                        label = "New Primary PIN (4–6 digits)",
                        value = newPin,
                        enabled = inputsEnabled,
                        onValueChange = { newPin = it; onClearError() }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    NoxPinInputField(
                        label = "Confirm New PIN",
                        value = confirmNewPin,
                        enabled = inputsEnabled,
                        onValueChange = { confirmNewPin = it; onClearError() }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        TextButton(
                            onClick = {
                                recoveryMode = false
                                recoveryPin = ""
                                newPin = ""
                                confirmNewPin = ""
                                onClearError()
                            },
                            enabled = !isProcessing
                        ) {
                            Text("Back to PIN", color = NoxSoftViolet)
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank() && !isLockedOut) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = NoxSpendRed)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NoxBorderSubtle)
                    ) { Text("Cancel", color = NoxTextSecondary) }

                    Button(
                        onClick = {
                            if (recoveryMode) onRecover(recoveryPin, newPin, confirmNewPin)
                            else onUnlock(pinInput)
                        },
                        enabled = inputsEnabled,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NoxElectricPurple,
                            contentColor = NoxTextPrimary
                        )
                    ) {
                        val btnText = when {
                            isProcessing -> "Checking..."
                            isLockedOut -> "${lockoutSeconds}s"
                            recoveryMode -> "Reset PIN"
                            else -> "Unlock"
                        }
                        Text(btnText)
                    }
                }
            }
        }
    }
}
