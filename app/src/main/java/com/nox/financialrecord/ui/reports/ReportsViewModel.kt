package com.nox.financialrecord.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.repository.HistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class ReportsViewModel(
    historyRepository: HistoryRepository
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(ReportPeriod.THIS_MONTH)

    val uiState: StateFlow<ReportsUiState> = combine(
        historyRepository.observeAllTransactions(),
        selectedPeriod
    ) { transactions, period ->
        computeReportsState(transactions = transactions, period = period)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ReportsUiState()
        )

    fun selectPeriod(period: ReportPeriod) {
        selectedPeriod.value = period
    }
}

class ReportsViewModelFactory(
    private val historyRepository: HistoryRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReportsViewModel::class.java)) {
            return ReportsViewModel(historyRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
