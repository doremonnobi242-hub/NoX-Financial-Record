package com.nox.financialrecord.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.local.MoneyParseResult
import com.nox.financialrecord.data.local.MoneyParser
import com.nox.financialrecord.data.repository.TransactionActionResult
import com.nox.financialrecord.data.repository.TransferRepository
import com.nox.financialrecord.ui.dashboard.WalletType
import com.nox.financialrecord.ui.dashboard.formatInr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TransferViewModel(
    private val repository: TransferRepository
) : ViewModel() {

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    fun submitTransfer(
        fromWallet: WalletType,
        toWallet: WalletType,
        amountInput: String,
        reason: String,
        note: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isSubmitting.value) return

        if (fromWallet == toWallet) {
            onError("Same wallet mein transfer nahi kar sakte")
            return
        }

        val amountPaise = when (val parsed = MoneyParser.parseRupeesToPaise(amountInput, allowZero = false)) {
            is MoneyParseResult.Success -> parsed.paise
            is MoneyParseResult.Error -> {
                onError(parsed.message)
                return
            }
        }

        val cleanReason = reason.trim()
        if (cleanReason.isEmpty()) {
            onError("Reason likhna zaroori hai")
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                when (
                    val result = repository.transferMoney(
                        fromWallet = fromWallet,
                        toWallet = toWallet,
                        amountPaise = amountPaise,
                        reason = cleanReason,
                        note = note
                    )
                ) {
                    is TransactionActionResult.Success -> {
                        val formatted = formatInr(amountPaise)
                        onSuccess("$formatted transferred: ${fromWallet.displayName} → ${toWallet.displayName}")
                    }
                    is TransactionActionResult.Error -> onError(result.message)
                }
            } catch (e: Exception) {
                onError(e.message ?: "Transfer save nahi ho paya")
            } finally {
                _isSubmitting.value = false
            }
        }
    }
}

class TransferViewModelFactory(
    private val repository: TransferRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TransferViewModel::class.java)) {
            return TransferViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
