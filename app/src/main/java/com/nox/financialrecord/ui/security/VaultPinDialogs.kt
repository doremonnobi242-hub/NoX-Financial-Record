package com.nox.financialrecord.ui.security

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@Composable
fun VaultPinDialogs(
    viewModel: VaultPinViewModel,
    showSetup: Boolean,
    showUnlock: Boolean,
    errorMessage: String?,
    onErrorChange: (String?) -> Unit,
    onDismissAll: () -> Unit,
    onUnlocked: (String) -> Unit
) {
    val pinState by viewModel.uiState.collectAsState()

    if (showSetup) {
        PinSetupDialog(
            isProcessing = pinState.isProcessing,
            errorMessage = errorMessage,
            onClearError = { onErrorChange(null) },
            onConfirm = { primary, confirm, recovery, confirmRecovery ->
                viewModel.setupPins(
                    primaryPin = primary,
                    confirmPin = confirm,
                    recoveryPin = recovery,
                    confirmRecoveryPin = confirmRecovery,
                    onSuccess = {
                        onErrorChange(null)
                        onDismissAll()
                        onUnlocked("Vault PIN set! Current Balance unlocked")
                    },
                    onError = onErrorChange
                )
            },
            onDismiss = {
                onErrorChange(null)
                onDismissAll()
            }
        )
    }

    if (showUnlock) {
        PinUnlockDialog(
            isProcessing = pinState.isProcessing,
            lockoutSeconds = pinState.lockoutSeconds,
            errorMessage = errorMessage,
            onClearError = { onErrorChange(null) },
            onUnlock = { pin ->
                viewModel.verifyPin(
                    candidatePin = pin,
                    onSuccess = {
                        onErrorChange(null)
                        onDismissAll()
                        onUnlocked("Current Balance unlocked")
                    },
                    onError = onErrorChange
                )
            },
            onRecover = { recoveryPin, newPin, confirmNewPin ->
                viewModel.resetWithRecovery(
                    recoveryPin = recoveryPin,
                    newPin = newPin,
                    confirmNewPin = confirmNewPin,
                    onSuccess = {
                        onErrorChange(null)
                        onDismissAll()
                        onUnlocked("PIN reset! Current Balance unlocked")
                    },
                    onError = onErrorChange
                )
            },
            onDismiss = {
                onErrorChange(null)
                onDismissAll()
            }
        )
    }
}
