package com.nox.financialrecord

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.nox.financialrecord.data.local.NoxDatabase
import com.nox.financialrecord.data.repository.BackupRepository
import com.nox.financialrecord.data.repository.HistoryRepository
import com.nox.financialrecord.data.repository.NoxRepository
import com.nox.financialrecord.data.repository.SettingsRepository
import com.nox.financialrecord.data.repository.TransactionRepository
import com.nox.financialrecord.data.repository.TransferRepository
import com.nox.financialrecord.data.security.PinSecurityRepository
import com.nox.financialrecord.data.security.VaultCryptoStore
import com.nox.financialrecord.ui.NoXAppHost
import com.nox.financialrecord.ui.dashboard.DashboardViewModel
import com.nox.financialrecord.ui.dashboard.DashboardViewModelFactory
import com.nox.financialrecord.ui.history.HistoryViewModel
import com.nox.financialrecord.ui.history.HistoryViewModelFactory
import com.nox.financialrecord.ui.reports.ReportsViewModel
import com.nox.financialrecord.ui.reports.ReportsViewModelFactory
import com.nox.financialrecord.ui.security.VaultPinViewModel
import com.nox.financialrecord.ui.security.VaultPinViewModelFactory
import com.nox.financialrecord.ui.settings.SettingsViewModel
import com.nox.financialrecord.ui.settings.SettingsViewModelFactory
import com.nox.financialrecord.ui.theme.NoXFinancialRecordTheme
import com.nox.financialrecord.ui.transactions.TransactionFormViewModel
import com.nox.financialrecord.ui.transactions.TransactionFormViewModelFactory
import com.nox.financialrecord.ui.transactions.TransferViewModel
import com.nox.financialrecord.ui.transactions.TransferViewModelFactory

class MainActivity : ComponentActivity() {

    private lateinit var dashboardViewModel: DashboardViewModel
    private lateinit var transactionFormViewModel: TransactionFormViewModel
    private lateinit var transferViewModel: TransferViewModel
    private lateinit var historyViewModel: HistoryViewModel
    private lateinit var vaultPinViewModel: VaultPinViewModel
    private lateinit var reportsViewModel: ReportsViewModel
    private lateinit var settingsViewModel: SettingsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = NoxDatabase.getInstance(applicationContext)
        val historyRepository = HistoryRepository(database)
        val settingsRepository = SettingsRepository(database)
        val pinSecurityRepository = PinSecurityRepository(VaultCryptoStore(applicationContext))

        dashboardViewModel = ViewModelProvider(
            this,
            DashboardViewModelFactory(
                repository = NoxRepository(database),
                settingsRepository = settingsRepository,
                noxDao = database.noxDao()
            )
        )[DashboardViewModel::class.java]
        transactionFormViewModel = ViewModelProvider(
            this,
            TransactionFormViewModelFactory(TransactionRepository(database))
        )[TransactionFormViewModel::class.java]
        transferViewModel = ViewModelProvider(
            this,
            TransferViewModelFactory(TransferRepository(database))
        )[TransferViewModel::class.java]
        historyViewModel = ViewModelProvider(
            this,
            HistoryViewModelFactory(historyRepository)
        )[HistoryViewModel::class.java]
        vaultPinViewModel = ViewModelProvider(
            this,
            VaultPinViewModelFactory(pinSecurityRepository)
        )[VaultPinViewModel::class.java]
        reportsViewModel = ViewModelProvider(
            this,
            ReportsViewModelFactory(historyRepository)
        )[ReportsViewModel::class.java]
        settingsViewModel = ViewModelProvider(
            this,
            SettingsViewModelFactory(
                backupRepository = BackupRepository(database),
                settingsRepository = settingsRepository,
                pinSecurityRepository = pinSecurityRepository
            )
        )[SettingsViewModel::class.java]

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            NoXFinancialRecordTheme {
                NoXAppHost(
                    dashboardViewModel = dashboardViewModel,
                    transactionFormViewModel = transactionFormViewModel,
                    transferViewModel = transferViewModel,
                    historyViewModel = historyViewModel,
                    vaultPinViewModel = vaultPinViewModel,
                    reportsViewModel = reportsViewModel,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }
}
