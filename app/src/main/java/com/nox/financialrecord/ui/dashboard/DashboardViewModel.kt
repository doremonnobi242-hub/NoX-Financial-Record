package com.nox.financialrecord.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.local.MoneyParseResult
import com.nox.financialrecord.data.local.MoneyParser
import com.nox.financialrecord.data.local.NoxDao
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.data.repository.FinancialLimits
import com.nox.financialrecord.data.repository.NoxRepository
import com.nox.financialrecord.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

data class DashboardHostUiState(
    val dashboard: DashboardUiState = DashboardUiState(),
    val showOpeningSetupDialog: Boolean = false,
    val isSavingOpening: Boolean = false
)

class DashboardViewModel(
    private val repository: NoxRepository,
    private val settingsRepository: SettingsRepository,
    private val noxDao: NoxDao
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
        noxDao.observeAllTransactions(),
        settingsRepository.observeFinancialLimits(),
        isCurrentUnlocked
    ) { wallets, recentTx, allTx, limits, unlocked ->
        val balanceMap = wallets.associate { it.walletKey to it.balancePaise }
        val currentPaise = balanceMap[WalletType.CURRENT.name] ?: 0L
        val myPaise = balanceMap[WalletType.MY_BALANCE.name] ?: 0L
        val savingsPaise = balanceMap[WalletType.SAVINGS.name] ?: 0L

        val alerts = buildDashboardAlerts(
            currentPaise = currentPaise,
            myPaise = myPaise,
            savingsPaise = savingsPaise,
            isCurrentUnlocked = unlocked,
            allTransactions = allTx,
            limits = limits
        )

        DashboardUiState(
            currentBalancePaise = currentPaise,
            myBalancePaise = myPaise,
            savingsBalancePaise = savingsPaise,
            isCurrentBalanceUnlocked = unlocked,
            recentTransactions = recentTx,
            alerts = alerts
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

    private fun buildDashboardAlerts(
        currentPaise: Long,
        myPaise: Long,
        savingsPaise: Long,
        isCurrentUnlocked: Boolean,
        allTransactions: List<TransactionEntity>,
        limits: FinancialLimits
    ): DashboardAlertsUi {
        val zone = ZoneId.systemDefault()
        val currentMonth = YearMonth.now(zone)

        var monthlySpentPaise = 0L
        if (limits.monthlyBudgetPaise > 0L) {
            for (tx in allTransactions) {
                if (tx.type == TransactionType.SPEND.name && tx.status == "COMPLETED") {
                    val txMonth = YearMonth.from(Instant.ofEpochMilli(tx.timestampMillis).atZone(zone))
                    if (txMonth == currentMonth) {
                        monthlySpentPaise += tx.amountPaise.coerceAtLeast(0L)
                    }
                }
            }
        }

        val lowAlerts = if (limits.lowBalanceWarningPaise > 0L) {
            buildList {
                if (isCurrentUnlocked && currentPaise < limits.lowBalanceWarningPaise) {
                    add(LowBalanceAlertItem(WalletType.CURRENT.displayName, currentPaise))
                }
                if (myPaise < limits.lowBalanceWarningPaise) {
                    add(LowBalanceAlertItem(WalletType.MY_BALANCE.displayName, myPaise))
                }
                if (savingsPaise < limits.lowBalanceWarningPaise) {
                    add(LowBalanceAlertItem(WalletType.SAVINGS.displayName, savingsPaise))
                }
            }
        } else {
            emptyList()
        }

        return DashboardAlertsUi(
            monthlyBudgetPaise = limits.monthlyBudgetPaise,
            monthlySpentPaise = monthlySpentPaise,
            savingsGoalPaise = limits.savingsGoalPaise,
            savingsBalancePaise = savingsPaise,
            lowBalanceThresholdPaise = limits.lowBalanceWarningPaise,
            lowBalanceAlerts = lowAlerts
        )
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
    private val repository: NoxRepository,
    private val settingsRepository: SettingsRepository,
    private val noxDao: NoxDao
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            return DashboardViewModel(repository, settingsRepository, noxDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
