package com.nox.financialrecord.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.local.MoneyParseResult
import com.nox.financialrecord.data.local.MoneyParser
import com.nox.financialrecord.data.repository.NoxRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardHostUiState(
    val dashboard: DashboardUiState = DashboardUiState(),
    val showOpeningSetupDialog: Boolean = false,
    val isSavingOpening: Boolean = false
)

class DashboardViewModel(
    private val repository: NoxRepository
) : ViewModel() {

    private val isCurrentUnlocked = MutableStateFlow(false)
    private val isInitialized = MutableStateFlow(false)
    private val isSavingOpening = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.ensureDefaultWalletsExist()
            isInitialized.value = true
        }
    }

    private val baseDataFlow = combine(
        repository.walletsFlow,
        repository.observeRecentTransactions(limit = 10),
        isCurrentUnlocked
    ) { wallets, recentTx, unlocked ->
        val balanceMap = wallets.associate { it.walletKey to it.balancePaise }
        DashboardUiState(
            currentBalancePaise = balanceMap[WalletType.CURRENT.name] ?: 0L,
            myBalancePaise = balanceMap[WalletType.MY_BALANCE.name] ?: 0L,
            savingsBalancePaise = balanceMap[WalletType.SAVINGS.name] ?: 0L,
            isCurrentBalanceUnlocked = unlocked,
            recentTransactions = recentTx
        )
    }

    val uiState: StateFlow<DashboardHostUiState> = combine(
        baseDataFlow,
        repository.isOpeningSetupDoneFlow,
        isInitialized,
        isSavingOpening
    ) { dashboardState, openingDone, initialized, saving ->
        DashboardHostUiState(
            dashboard = dashboardState,
            showOpeningSetupDialog = initialized && !openingDone,
            isSavingOpening = saving
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardHostUiState()
    )

    fun toggleCurrentBalanceVisibility(): Boolean {
        val next = !isCurrentUnlocked.value
        isCurrentUnlocked.value = next
        return next
    }

    fun lockCurrentBalance() {
        isCurrentUnlocked.value = false
    }

    fun saveOpeningBalances(
        currentInput: String,
        myBalanceInput: String,
        savingsInput: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val currentPaise = parseOptionalOpening(currentInput, "Current Balance", onError) ?: return
        val myBalancePaise = parseOptionalOpening(myBalanceInput, "My Balance", onError) ?: return
        val savingsPaise = parseOptionalOpening(savingsInput, "Savings", onError) ?: return

        viewModelScope.launch {
            isSavingOpening.value = true
            try {
                repository.saveOpeningBalances(
                    currentPaise = currentPaise,
                    myBalancePaise = myBalancePaise,
                    savingsPaise = savingsPaise
                )
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Opening balance save nahi ho paya")
            } finally {
                isSavingOpening.value = false
            }
        }
    }

    fun skipOpeningSetup(onDone: () -> Unit) {
        viewModelScope.launch {
            isSavingOpening.value = true
            try {
                repository.skipOpeningSetup()
                onDone()
            } finally {
                isSavingOpening.value = false
            }
        }
    }

    private fun parseOptionalOpening(
        raw: String,
        label: String,
        onError: (String) -> Unit
    ): Long? {
        if (raw.isBlank()) return 0L
        return when (val result = MoneyParser.parseRupeesToPaise(raw, allowZero = true)) {
            is MoneyParseResult.Success -> result.paise
            is MoneyParseResult.Error -> {
                onError("$label: ${result.message}")
                null
            }
        }
    }
}

class DashboardViewModelFactory(
    private val repository: NoxRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            return DashboardViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
