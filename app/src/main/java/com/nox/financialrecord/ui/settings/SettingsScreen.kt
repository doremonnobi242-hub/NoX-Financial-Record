package com.nox.financialrecord.ui.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.data.repository.BackupPreview
import com.nox.financialrecord.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(
                contentResolver = context.contentResolver,
                uri = uri,
                onComplete = onShowMessage
            )
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectRestoreUri(
                contentResolver = context.contentResolver,
                uri = uri,
                onError = onShowMessage
            )
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { SettingsTopHeader(onBack = onBack) }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsCountCard("Wallets", state.walletCount.toString(), NoxTransferCyan, Modifier.weight(1f))
                    SettingsCountCard("Transactions", state.transactionCount.toString(), NoxSoftViolet, Modifier.weight(1f))
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = NoxCardSurface,
                    border = BorderStroke(1.dp, NoxBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Offline Backup & Restore",
                            style = MaterialTheme.typography.titleMedium,
                            color = NoxTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Apne saare wallets, transactions, aur custom tags ko ek local JSON file mein save ya restore karo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NoxTextSecondary
                        )

                        if (state.isBusy) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = NoxElectricPurple,
                                trackColor = NoxBorderSubtle
                            )
                        }

                        Button(
                            onClick = { exportLauncher.launch(viewModel.buildDefaultBackupFileName()) },
                            enabled = !state.isBusy,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NoxElectricPurple,
                                contentColor = NoxTextPrimary
                            )
                        ) {
                            Text("Export Offline Backup (.json)", fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                            enabled = !state.isBusy,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NoxPurpleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NoxTextPrimary)
                        ) {
                            Text("Restore from Backup (.json)", fontWeight = FontWeight.SemiBold)
                        }

                        Text(
                            text = "Security Note: Vault PIN aur Recovery PIN backup file mein export nahi hote — wo phone ke Android Keystore mein hi rehte hain.",
                            style = MaterialTheme.typography.labelSmall,
                            color = NoxTextMuted
                        )
                    }
                }
            }

            state.lastStatusMessage?.let { msg ->
                item {
                    val accent = if (state.isLastStatusError) NoxSpendRed else NoxIncomeGreen
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = NoxTextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = NoxCardSurface,
                    border = BorderStroke(1.dp, NoxBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "App & Privacy Info",
                            style = MaterialTheme.typography.titleMedium,
                            color = NoxTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        InfoRow("App", "NoX Financial Record")
                        InfoRow("Storage", "Offline Local Room DB")
                        InfoRow("Vault Protection", "Android Keystore PIN")
                        InfoRow("Backup Format", "NoX JSON v1")
                    }
                }
            }
        }
    }

    state.pendingRestorePreview?.let { preview ->
        RestoreConfirmDialog(
            preview = preview,
            onConfirm = { viewModel.confirmPendingRestore(onShowMessage) },
            onDismiss = { viewModel.cancelPendingRestore() }
        )
    }
}

@Composable
private fun SettingsTopHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onBack),
            shape = RoundedCornerShape(12.dp),
            color = NoxCardSurface,
            border = BorderStroke(1.dp, NoxBorderSubtle)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("←", style = MaterialTheme.typography.titleMedium, color = NoxTextPrimary, fontWeight = FontWeight.Bold)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Settings & Backup", style = MaterialTheme.typography.titleLarge, color = NoxTextPrimary, fontWeight = FontWeight.Bold)
            Text("Offline storage & local data control", style = MaterialTheme.typography.bodySmall, color = NoxTextSecondary)
        }
    }
}

@Composable
private fun SettingsCountCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, NoxBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = NoxTextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = NoxTextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = NoxTextPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RestoreConfirmDialog(
    preview: BackupPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateLabel = if (preview.exportedAtMillis > 0L) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(preview.exportedAtMillis))
    } else {
        "Unknown"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NoxCardSurface,
        title = {
            Text("Confirm Offline Restore", color = NoxTextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Backup verified! File details:", style = MaterialTheme.typography.bodySmall, color = NoxTextSecondary)
                Text("• Exported: $dateLabel", style = MaterialTheme.typography.bodySmall, color = NoxTextPrimary)
                Text("• Wallets: ${preview.walletCount}", style = MaterialTheme.typography.bodySmall, color = NoxTextPrimary)
                Text("• Transactions: ${preview.transactionCount}", style = MaterialTheme.typography.bodySmall, color = NoxTextPrimary)
                Text("• Custom Tags: ${preview.customTagCount}", style = MaterialTheme.typography.bodySmall, color = NoxTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Warning: Phone mein abhi jo local wallets aur transactions hain, wo is backup se replace ho jayenge.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NoxSpendRed
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = NoxSpendRed, contentColor = NoxTextPrimary)
            ) {
                Text("Restore Now", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NoxTextSecondary)
            }
        }
    )
}
