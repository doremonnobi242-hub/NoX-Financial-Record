package com.nox.financialrecord.ui.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.security.PinActionResult
import com.nox.financialrecord.data.security.PinSecurityRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VaultPinUiState(
    val isPinConfigured: Boolean = false,
    val isProcessing: Boolean = false,
    val lockoutSeconds: Long = 0L
)

class VaultPinViewModel(
    private val repository: PinSecurityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        VaultPinUiState(
            isPinConfigured = repository.isPinConfigured(),
            lockoutSeconds = repository.remainingLockoutSeconds()
        )
    )
    val uiState: StateFlow<VaultPinUiState> = _uiState.asStateFlow()

    private var lockoutJob: Job? = null

    init {
        if (_uiState.value.lockoutSeconds > 0L) startLockoutCountdown()
    }

    fun refreshStatus() {
        val remaining = repository.remainingLockoutSeconds()
        _uiState.update {
            it.copy(isPinConfigured = repository.isPinConfigured(), lockoutSeconds = remaining)
        }
        if (remaining > 0L) startLockoutCountdown()
    }

    fun setupPins(
        primaryPin: String,
        confirmPin: String,
        recoveryPin: String,
        confirmRecoveryPin: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) = runPinAction(
        action = { repository.setupPins(primaryPin, confirmPin, recoveryPin, confirmRecoveryPin) },
        markConfiguredOnSuccess = true,
        onSuccess = onSuccess,
        onError = onError
    )

    fun verifyPin(
        candidatePin: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) = runPinAction(
        action = { repository.verifyPrimaryPin(candidatePin) },
        markConfiguredOnSuccess = false,
        onSuccess = onSuccess,
        onError = onError
    )

    fun resetWithRecovery(
        recoveryPin: String,
        newPin: String,
        confirmNewPin: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) = runPinAction(
        action = { repository.resetPinWithRecovery(recoveryPin, newPin, confirmNewPin) },
        markConfiguredOnSuccess = true,
        onSuccess = onSuccess,
        onError = onError
    )

    private fun runPinAction(
        action: () -> PinActionResult,
        markConfiguredOnSuccess: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            try {
                val result = withContext(Dispatchers.Default) { action() }
                when (result) {
                    is PinActionResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isPinConfigured = if (markConfiguredOnSuccess) true else it.isPinConfigured,
                                lockoutSeconds = 0L
                            )
                        }
                        onSuccess()
                    }
                    is PinActionResult.Error -> onError(result.message)
                    is PinActionResult.LockedOut -> {
                        _uiState.update { it.copy(lockoutSeconds = result.remainingSeconds) }
                        startLockoutCountdown()
                        onError("Bohot zyada galat attempts! ${result.remainingSeconds}s baad try karo")
                    }
                }
            } catch (e: Exception) {
                onError(e.message ?: "Security error, dobara try karo")
            } finally {
                _uiState.update { it.copy(isProcessing = false) }
            }
        }
    }

    private fun startLockoutCountdown() {
        lockoutJob?.cancel()
        lockoutJob = viewModelScope.launch {
            while (true) {
                val remaining = repository.remainingLockoutSeconds()
                _uiState.update { it.copy(lockoutSeconds = remaining) }
                if (remaining <= 0L) break
                delay(1_000L)
            }
        }
    }
}

class VaultPinViewModelFactory(
    private val repository: PinSecurityRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VaultPinViewModel::class.java)) {
            return VaultPinViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
