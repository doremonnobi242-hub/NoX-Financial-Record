package com.nox.financialrecord

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nox.financialrecord.data.local.NoxDatabase
import com.nox.financialrecord.data.repository.NoxRepository
import com.nox.financialrecord.data.repository.TransactionRepository
import com.nox.financialrecord.data.repository.TransferRepository
import com.nox.financialrecord.ui.dashboard.*
import com.nox.financialrecord.ui.theme.NoXFinancialRecordTheme
import com.nox.financialrecord.ui.transactions.*
import kotlinx.coroutines.launch

private data class ActiveTransactionSheet(
    val mode: TransactionFormMode,
    val initialWallet: WalletType?
)

private data class ActiveTransferSheet(
    val initialFromWallet: WalletType?
)

class MainActivity : ComponentActivity() {

    private lateinit var dashboardViewModel: DashboardViewModel
    private lateinit var transactionFormViewModel: TransactionFormViewModel
    private lateinit var transferViewModel: TransferViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = NoxDatabase.getInstance(applicationContext)
        dashboardViewModel = ViewModelProvider(
            this,
            DashboardViewModelFactory(NoxRepository(database))
        )[DashboardViewModel::class.java]
        transactionFormViewModel = ViewModelProvider(
            this,
            TransactionFormViewModelFactory(TransactionRepository(database))
        )[TransactionFormViewModel::class.java]
        transferViewModel = ViewModelProvider(
            this,
            TransferViewModelFactory(TransferRepository(database))
        )[TransferViewModel::class.java]

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            NoXFinancialRecordTheme {
                NoXDashboardHost(
                    dashboardViewModel = dashboardViewModel,
                    transactionFormViewModel = transactionFormViewModel,
                    transferViewModel = transferViewModel
                )
            }
        }
    }
}

@Composable
private fun NoXDashboardHost(
    dashboardViewModel: DashboardViewModel,
    transactionFormViewModel: TransactionFormViewModel,
    transferViewModel: TransferViewModel
) {
    val hostState by dashboardViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var openingError by remember { mutableStateOf<String?>(null) }
    var activeSheet by remember { mutableStateOf<ActiveTransactionSheet?>(null) }
    var activeTransferSheet by remember { mutableStateOf<ActiveTransferSheet?>(null) }

    // Auto-hide Current Balance when app moves to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                dashboardViewModel.lockCurrentBalance()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun showInfo(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    DashboardScreen(
        state = hostState.dashboard,
        snackbarHostState = snackbarHostState,
        onToggleCurrentVisibility = {
            val unlocked = dashboardViewModel.toggleCurrentBalanceVisibility()
            val status = if (unlocked) {
                "Current Balance visible (PIN lock Phase 7 mein add hoga)"
            } else {
                "Current Balance hidden"
            }
            showInfo(status)
        },
        onAddClick = { wallet ->
            activeSheet = ActiveTransactionSheet(TransactionFormMode.ADD, wallet)
        },
        onSpendClick = { wallet ->
            activeSheet = ActiveTransactionSheet(TransactionFormMode.SPEND, wallet)
        },
        onTransferClick = { wallet ->
            activeTransferSheet = ActiveTransferSheet(wallet)
        },
        onHistoryClick = { wallet ->
            val target = wallet?.displayName ?: "All Wallets"
            showInfo("$target History — Phase 6 mein active hoga")
        },
        onTransactionClick = { tx ->
            showInfo("Transaction #${tx.id} detail — Phase 6 mein active hoga")
        },
        onReportsClick = {
            showInfo("Reports & Charts — Phase 8 mein active hoga")
        },
        onSettingsClick = {
            showInfo("Backup & Settings — Phase 9 & 10 mein active hoga")
        }
    )

    activeSheet?.let { sheet ->
        AddSpendBottomSheet(
            mode = sheet.mode,
            initialWallet = sheet.initialWallet,
            viewModel = transactionFormViewModel,
            onDismiss = { activeSheet = null },
            onSuccess = { message ->
                activeSheet = null
                showInfo(message)
            }
        )
    }

    activeTransferSheet?.let { sheet ->
        SelfTransferBottomSheet(
            initialFromWallet = sheet.initialFromWallet,
            viewModel = transferViewModel,
            onDismiss = { activeTransferSheet = null },
            onSuccess = { message ->
                activeTransferSheet = null
                showInfo(message)
            }
        )
    }

    if (hostState.showOpeningSetupDialog) {
        OpeningBalanceDialog(
            isSaving = hostState.isSavingOpening,
            errorMessage = openingError,
            onClearError = { openingError = null },
            onSave = { currentInput, myInput, savingsInput ->
                dashboardViewModel.saveOpeningBalances(
                    currentInput = currentInput,
                    myBalanceInput = myInput,
                    savingsInput = savingsInput,
                    onSuccess = {
                        openingError = null
                        showInfo("Opening balances saved offline!")
                    },
                    onError = { err -> openingError = err }
                )
            },
            onSkip = {
                dashboardViewModel.skipOpeningSetup {
                    openingError = null
                    showInfo("Wallets ₹0 se start ho gaye!")
                }
            }
        )
    }
}
