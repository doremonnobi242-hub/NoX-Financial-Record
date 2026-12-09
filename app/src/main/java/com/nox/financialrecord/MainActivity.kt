package com.nox.financialrecord

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nox.financialrecord.data.local.NoxDatabase
import com.nox.financialrecord.data.repository.NoxRepository
import com.nox.financialrecord.ui.dashboard.DashboardScreen
import com.nox.financialrecord.ui.dashboard.DashboardViewModel
import com.nox.financialrecord.ui.dashboard.DashboardViewModelFactory
import com.nox.financialrecord.ui.dashboard.OpeningBalanceDialog
import com.nox.financialrecord.ui.theme.NoXFinancialRecordTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var dashboardViewModel: DashboardViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = NoxDatabase.getInstance(applicationContext)
        val repository = NoxRepository(database)
        dashboardViewModel = ViewModelProvider(
            this,
            DashboardViewModelFactory(repository)
        )[DashboardViewModel::class.java]

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            NoXFinancialRecordTheme {
                NoXDashboardHost(viewModel = dashboardViewModel)
            }
        }
    }
}

@Composable
private fun NoXDashboardHost(viewModel: DashboardViewModel) {
    val hostState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var openingError by remember { mutableStateOf<String?>(null) }

    // Auto-hide Current Balance when app moves to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.lockCurrentBalance()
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
            val unlocked = viewModel.toggleCurrentBalanceVisibility()
            val status = if (unlocked) {
                "Current Balance visible (PIN lock Phase 7 mein add hoga)"
            } else {
                "Current Balance hidden"
            }
            showInfo(status)
        },
        onAddClick = { wallet ->
            val target = wallet?.displayName ?: "Any Wallet"
            showInfo("ADD Money ($target) — Phase 4 mein active hoga")
        },
        onSpendClick = { wallet ->
            val target = wallet?.displayName ?: "Any Wallet"
            showInfo("SPEND Money ($target) — Phase 4 mein active hoga")
        },
        onTransferClick = { wallet ->
            val target = wallet?.displayName ?: "Wallets"
            showInfo("Self Transfer ($target) — Phase 5 mein active hoga")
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

    if (hostState.showOpeningSetupDialog) {
        OpeningBalanceDialog(
            isSaving = hostState.isSavingOpening,
            errorMessage = openingError,
            onClearError = { openingError = null },
            onSave = { currentInput, myInput, savingsInput ->
                viewModel.saveOpeningBalances(
                    currentInput = currentInput,
                    myBalanceInput = myInput,
                    savingsInput = savingsInput,
                    onSuccess = {
                        openingError = null
                        showInfo("Opening balances saved offline!")
                    },
                    onError = { err ->
                        openingError = err
                    }
                )
            },
            onSkip = {
                viewModel.skipOpeningSetup {
                    openingError = null
                    showInfo("Wallets ₹0 se start ho gaye!")
                }
            }
        )
    }
}
