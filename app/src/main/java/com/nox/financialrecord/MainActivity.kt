package com.nox.financialrecord

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nox.financialrecord.ui.dashboard.DashboardScreen
import com.nox.financialrecord.ui.dashboard.DashboardUiState
import com.nox.financialrecord.ui.theme.NoXFinancialRecordTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            NoXFinancialRecordTheme {
                NoXDashboardHost()
            }
        }
    }
}

@Composable
private fun NoXDashboardHost() {
    var isCurrentUnlocked by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-hide Current Balance when app moves to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                isCurrentUnlocked = false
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

    val uiState = DashboardUiState(
        currentBalancePaise = 0L,
        myBalancePaise = 0L,
        savingsBalancePaise = 0L,
        isCurrentBalanceUnlocked = isCurrentUnlocked,
        recentTransactions = emptyList()
    )

    DashboardScreen(
        state = uiState,
        snackbarHostState = snackbarHostState,
        onToggleCurrentVisibility = {
            isCurrentUnlocked = !isCurrentUnlocked
            val status = if (isCurrentUnlocked) {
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
}
