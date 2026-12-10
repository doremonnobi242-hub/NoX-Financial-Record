package com.nox.financialrecord.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.ui.dashboard.*
import com.nox.financialrecord.ui.history.*
import com.nox.financialrecord.ui.security.VaultPinDialogs
import com.nox.financialrecord.ui.security.VaultPinViewModel
import com.nox.financialrecord.ui.transactions.*
import kotlinx.coroutines.launch

private data class ActiveTransactionSheet(val mode: TransactionFormMode, val initialWallet: WalletType?)
private data class ActiveTransferSheet(val initialFromWallet: WalletType?)

@Composable
fun NoXAppHost(
    dashboardViewModel: DashboardViewModel,
    transactionFormViewModel: TransactionFormViewModel,
    transferViewModel: TransferViewModel,
    historyViewModel: HistoryViewModel,
    vaultPinViewModel: VaultPinViewModel
) {
    val hostState by dashboardViewModel.uiState.collectAsState()
    val historyState by historyViewModel.uiState.collectAsState()
    val incomeSources by transactionFormViewModel.incomeSources.collectAsState()
    val spendCategories by transactionFormViewModel.spendCategories.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var showHistory by remember { mutableStateOf(false) }
    var isVaultUnlocked by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showPinUnlock by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var openingError by remember { mutableStateOf<String?>(null) }
    var activeSheet by remember { mutableStateOf<ActiveTransactionSheet?>(null) }
    var activeTransfer by remember { mutableStateOf<ActiveTransferSheet?>(null) }
    var selectedTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var editError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        dashboardViewModel.lockCurrentBalance()
        isVaultUnlocked = false
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                dashboardViewModel.lockCurrentBalance()
                isVaultUnlocked = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun showInfo(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (showHistory) {
            HistoryScreen(
                viewModel = historyViewModel,
                onBack = { showHistory = false },
                onTransactionClick = { selectedTx = it }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(8.dp)
            )
        } else {
            DashboardScreen(
                state = hostState.dashboard,
                snackbarHostState = snackbarHostState,
                onToggleCurrentVisibility = {
                    if (isVaultUnlocked) {
                        dashboardViewModel.lockCurrentBalance()
                        isVaultUnlocked = false
                        showInfo("Current Balance hidden")
                    } else {
                        vaultPinViewModel.refreshStatus()
                        pinError = null
                        if (vaultPinViewModel.uiState.value.isPinConfigured) showPinUnlock = true else showPinSetup = true
                    }
                },
                onAddClick = { activeSheet = ActiveTransactionSheet(TransactionFormMode.ADD, it) },
                onSpendClick = { activeSheet = ActiveTransactionSheet(TransactionFormMode.SPEND, it) },
                onTransferClick = { activeTransfer = ActiveTransferSheet(it) },
                onHistoryClick = { wallet -> historyViewModel.openWithWallet(wallet); showHistory = true },
                onTransactionClick = { tx ->
                    historyViewModel.loadTransactionById(tx.id) { loaded ->
                        if (loaded != null) selectedTx = loaded else showInfo("Transaction nahi mila")
                    }
                },
                onReportsClick = { showInfo("Reports & Charts — Phase 8 mein active hoga") },
                onSettingsClick = { showInfo("Backup & Settings — Phase 9 & 10 mein active hoga") }
            )
        }
    }

    VaultPinDialogs(
        viewModel = vaultPinViewModel,
        showSetup = showPinSetup,
        showUnlock = showPinUnlock,
        errorMessage = pinError,
        onErrorChange = { pinError = it },
        onDismissAll = { showPinSetup = false; showPinUnlock = false },
        onUnlocked = { msg ->
            dashboardViewModel.lockCurrentBalance()
            isVaultUnlocked = dashboardViewModel.toggleCurrentBalanceVisibility()
            showInfo(msg)
        }
    )

    activeSheet?.let { sheet ->
        AddSpendBottomSheet(
            mode = sheet.mode,
            initialWallet = sheet.initialWallet,
            viewModel = transactionFormViewModel,
            onDismiss = { activeSheet = null },
            onSuccess = { msg -> activeSheet = null; showInfo(msg) }
        )
    }

    activeTransfer?.let { sheet ->
        SelfTransferBottomSheet(
            initialFromWallet = sheet.initialFromWallet,
            viewModel = transferViewModel,
            onDismiss = { activeTransfer = null },
            onSuccess = { msg -> activeTransfer = null; showInfo(msg) }
        )
    }

    selectedTx?.let { tx ->
        TransactionDetailSheet(
            transaction = tx,
            isProcessing = historyState.isProcessing,
            onDismiss = { selectedTx = null },
            onEditClick = { target -> selectedTx = null; editError = null; editingTx = target },
            onDeleteConfirm = { id ->
                historyViewModel.deleteTransaction(
                    id = id,
                    onSuccess = { msg -> selectedTx = null; showInfo(msg) },
                    onError = { err -> selectedTx = null; showInfo(err) }
                )
            }
        )
    }

    editingTx?.let { tx ->
        EditTransactionDialog(
            transaction = tx,
            availableTags = if (tx.type == TransactionType.ADD.name) incomeSources else spendCategories,
            isSaving = historyState.isProcessing,
            errorMessage = editError,
            onClearError = { editError = null },
            onSave = { amt, tag, reason, note ->
                historyViewModel.updateTransaction(
                    id = tx.id, amountInput = amt, categoryOrSource = tag, reason = reason, note = note,
                    onSuccess = { msg -> editingTx = null; editError = null; showInfo(msg) },
                    onError = { err -> editError = err }
                )
            },
            onDismiss = { editingTx = null; editError = null }
        )
    }

    if (hostState.showOpeningSetupDialog) {
        OpeningBalanceDialog(
            isSaving = hostState.isSavingOpening,
            errorMessage = openingError,
            onClearError = { openingError = null },
            onSave = { curr, my, sav ->
                dashboardViewModel.saveOpeningBalances(
                    currentInput = curr, myBalanceInput = my, savingsInput = sav,
                    onSuccess = { openingError = null; showInfo("Opening balances saved offline!") },
                    onError = { err -> openingError = err }
                )
            },
            onSkip = {
                dashboardViewModel.skipOpeningSetup { openingError = null; showInfo("Wallets ₹0 se start ho gaye!") }
            }
        )
    }
}
