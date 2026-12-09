package com.nox.financialrecord.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.local.MoneyParseResult
import com.nox.financialrecord.data.local.MoneyParser
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.data.repository.HistoryRepository
import com.nox.financialrecord.data.repository.TransactionActionResult
import com.nox.financialrecord.ui.dashboard.TransactionType
import com.nox.financialrecord.ui.dashboard.WalletType
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

enum class HistoryPeriod(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    WEEK("7 Days"),
    MONTH("This Month")
}

data class HistoryFilters(
    val query: String = "",
    val wallet: WalletType? = null,
    val type: TransactionType? = null,
    val period: HistoryPeriod = HistoryPeriod.ALL
)

data class HistoryUiState(
    val transactions: List<TransactionEntity> = emptyList(),
    val filters: HistoryFilters = HistoryFilters(),
    val totalAddedPaise: Long = 0L,
    val totalSpentPaise: Long = 0L,
    val totalTransferPaise: Long = 0L,
    val isProcessing: Boolean = false
)

class HistoryViewModel(
    private val repository: HistoryRepository
) : ViewModel() {

    private val filtersFlow = MutableStateFlow(HistoryFilters())
    private val isProcessingFlow = MutableStateFlow(false)

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.observeAllTransactions(),
        filtersFlow,
        isProcessingFlow
    ) { allTx, filters, processing ->
        val minTime = periodStartMillis(filters.period)
        val q = filters.query.trim().lowercase()

        val filtered = allTx.filter { tx ->
            val matchWallet = filters.wallet == null ||
                tx.sourceWallet == filters.wallet.name ||
                tx.destinationWallet == filters.wallet.name
            val matchType = filters.type == null || tx.type == filters.type.name
            val matchTime = tx.timestampMillis >= minTime
            val matchQuery = q.isEmpty() ||
                tx.reason.lowercase().contains(q) ||
                tx.categoryOrSource.lowercase().contains(q) ||
                tx.note.lowercase().contains(q)
            matchWallet && matchType && matchTime && matchQuery
        }

        HistoryUiState(
            transactions = filtered,
            filters = filters,
            totalAddedPaise = filtered.filter { it.type == TransactionType.ADD.name }.sumOf { it.amountPaise },
            totalSpentPaise = filtered.filter { it.type == TransactionType.SPEND.name }.sumOf { it.amountPaise },
            totalTransferPaise = filtered.filter { it.type == TransactionType.TRANSFER.name }.sumOf { it.amountPaise },
            isProcessing = processing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun openWithWallet(wallet: WalletType?) {
        filtersFlow.value = HistoryFilters(wallet = wallet)
    }

    fun updateQuery(query: String) = filtersFlow.update { it.copy(query = query) }
    fun selectWallet(wallet: WalletType?) = filtersFlow.update { it.copy(wallet = wallet) }
    fun selectType(type: TransactionType?) = filtersFlow.update { it.copy(type = type) }
    fun selectPeriod(period: HistoryPeriod) = filtersFlow.update { it.copy(period = period) }
    fun clearFilters() { filtersFlow.value = HistoryFilters() }

    fun loadTransactionById(id: Long, onLoaded: (TransactionEntity?) -> Unit) {
        viewModelScope.launch { onLoaded(repository.getTransactionById(id)) }
    }

    fun updateTransaction(
        id: Long,
        amountInput: String,
        categoryOrSource: String,
        reason: String,
        note: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (isProcessingFlow.value) return
        val amountPaise = when (val parsed = MoneyParser.parseRupeesToPaise(amountInput, allowZero = false)) {
            is MoneyParseResult.Success -> parsed.paise
            is MoneyParseResult.Error -> { onError(parsed.message); return }
        }
        viewModelScope.launch {
            isProcessingFlow.value = true
            try {
                when (val res = repository.updateTransaction(id, amountPaise, categoryOrSource, reason, note)) {
                    is TransactionActionResult.Success -> onSuccess("Transaction updated & balances recalculated")
                    is TransactionActionResult.Error -> onError(res.message)
                }
            } finally {
                isProcessingFlow.value = false
            }
        }
    }

    fun deleteTransaction(
        id: Long,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (isProcessingFlow.value) return
        viewModelScope.launch {
            isProcessingFlow.value = true
            try {
                when (val res = repository.deleteTransaction(id)) {
                    is TransactionActionResult.Success -> onSuccess("Transaction deleted & balances updated")
                    is TransactionActionResult.Error -> onError(res.message)
                }
            } finally {
                isProcessingFlow.value = false
            }
        }
    }

    private fun periodStartMillis(period: HistoryPeriod): Long {
        if (period == HistoryPeriod.ALL) return 0L
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (period) {
            HistoryPeriod.TODAY -> Unit
            HistoryPeriod.WEEK -> cal.add(Calendar.DAY_OF_YEAR, -6)
            HistoryPeriod.MONTH -> cal.set(Calendar.DAY_OF_MONTH, 1)
            HistoryPeriod.ALL -> Unit
        }
        return cal.timeInMillis
    }
}

class HistoryViewModelFactory(
    private val repository: HistoryRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
            return HistoryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
