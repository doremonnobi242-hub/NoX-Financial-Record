package com.nox.financialrecord.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.local.MoneyParseResult
import com.nox.financialrecord.data.local.MoneyParser
import com.nox.financialrecord.data.local.TagTypes
import com.nox.financialrecord.data.repository.TransactionActionResult
import com.nox.financialrecord.data.repository.TransactionRepository
import com.nox.financialrecord.ui.dashboard.WalletType
import com.nox.financialrecord.ui.dashboard.formatInr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TransactionFormMode(val title: String) {
    ADD("Add Money"),
    SPEND("Spend Money")
}

class TransactionFormViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    val incomeSources: StateFlow<List<String>> = repository.observeIncomeSources().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionRepository.DEFAULT_INCOME_SOURCES
    )

    val spendCategories: StateFlow<List<String>> = repository.observeSpendCategories().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionRepository.DEFAULT_SPEND_CATEGORIES
    )

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    fun submitTransaction(
        mode: TransactionFormMode,
        wallet: WalletType,
        amountInput: String,
        categoryOrSource: String,
        reason: String,
        note: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isSubmitting.value) return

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
                val result = when (mode) {
                    TransactionFormMode.ADD -> repository.addMoney(
                        wallet = wallet,
                        amountPaise = amountPaise,
                        source = categoryOrSource,
                        reason = cleanReason,
                        note = note
                    )
                    TransactionFormMode.SPEND -> repository.spendMoney(
                        wallet = wallet,
                        amountPaise = amountPaise,
                        category = categoryOrSource,
                        reason = cleanReason,
                        note = note
                    )
                }

                when (result) {
                    is TransactionActionResult.Success -> {
                        val formatted = formatInr(amountPaise)
                        val msg = if (mode == TransactionFormMode.ADD) {
                            "$formatted added to ${wallet.displayName}"
                        } else {
                            "$formatted spent from ${wallet.displayName}"
                        }
                        onSuccess(msg)
                    }
                    is TransactionActionResult.Error -> onError(result.message)
                }
            } catch (e: Exception) {
                onError(e.message ?: "Transaction save nahi ho paya")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun addCustomTag(
        mode: TransactionFormMode,
        rawName: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val tagType = if (mode == TransactionFormMode.ADD) {
            TagTypes.INCOME_SOURCE
        } else {
            TagTypes.SPEND_CATEGORY
        }

        viewModelScope.launch {
            when (val result = repository.addCustomTag(tagType, rawName)) {
                is TransactionActionResult.Success -> onSuccess(rawName.trim())
                is TransactionActionResult.Error -> onError(result.message)
            }
        }
    }
}

class TransactionFormViewModelFactory(
    private val repository: TransactionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TransactionFormViewModel::class.java)) {
            return TransactionFormViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
