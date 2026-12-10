package com.nox.financialrecord.ui.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.data.local.CustomTagEntity
import com.nox.financialrecord.data.local.TagTypes
import com.nox.financialrecord.ui.dashboard.formatInr
import com.nox.financialrecord.ui.theme.*

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    var showLimitsDialog by remember { mutableStateOf(false) }
    var limitsError by remember { mutableStateOf<String?>(null) }
    var activeTagDialogType by remember { mutableStateOf<String?>(null) }
    var tagError by remember { mutableStateOf<String?>(null) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshPinStatus()
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(context.contentResolver, uri, onShowMessage)
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToUri(context.contentResolver, uri, onShowMessage)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectRestoreUri(context.contentResolver, uri, onShowMessage)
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
                SettingsCard(title = "Budgets & Alerts") {
                    Text(
                        text = "Dashboard par monthly spend progress, savings goal aur low-balance warning track karne ke liye limits set karo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NoxTextSecondary
                    )
                    InfoRow("Monthly Spend Budget", formatLimitLabel(state.limits.monthlyBudgetPaise))
                    InfoRow("Savings Goal", formatLimitLabel(state.limits.savingsGoalPaise))
                    InfoRow("Low-Balance Warning", formatLimitLabel(state.limits.lowBalanceWarningPaise))
                    OutlinedButton(
                        onClick = { limitsError = null; showLimitsDialog = true },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NoxPurpleBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NoxTextPrimary)
                    ) {
                        Text("Edit Budgets & Alerts", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            item {
                SettingsCard(title = "Custom Categories & Sources") {
                    Text(
                        text = "Apni custom spend categories aur income sources add ya remove karo — ye Add/Spend sheet mein turant dikhengi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NoxTextSecondary
                    )
                    TagGroupSection(
                        title = "Spend Categories",
                        tags = state.customSpendCategories,
                        accent = NoxSpendRed,
                        onAddClick = { tagError = null; activeTagDialogType = TagTypes.SPEND_CATEGORY },
                        onDeleteClick = { tag -> viewModel.deleteCustomTag(tag.id, onShowMessage) }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TagGroupSection(
                        title = "Income Sources",
                        tags = state.customIncomeSources,
                        accent = NoxIncomeGreen,
                        onAddClick = { tagError = null; activeTagDialogType = TagTypes.INCOME_SOURCE },
                        onDeleteClick = { tag -> viewModel.deleteCustomTag(tag.id, onShowMessage) }
                    )
                }
            }

            item {
                SettingsCard(title = "Vault Security") {
                    InfoRow(
                        label = "Vault PIN Status",
                        value = if (state.isPinConfigured) "Active (Keystore)" else "Not Set"
                    )
                    OutlinedButton(
                        onClick = { pinError = null; showChangePinDialog = true },
                        enabled = state.isPinConfigured && !state.isBusy,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NoxPurpleBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NoxTextPrimary)
                    ) {
                        Text("Change Vault PIN", fontWeight = FontWeight.SemiBold)
                    }
                    if (!state.isPinConfigured) {
                        Text(
                            text = "Pehle Dashboard par Current Balance unlock karke apna Vault PIN setup karo.",
                            style = MaterialTheme.typography.labelSmall,
                            color = NoxTextMuted
                        )
                    }
                }
            }

            item {
                SettingsCard(title = "Offline Backup & Export") {
                    Text(
                        text = "Full backup (.json) se poora data restore hota hai, aur CSV (.csv) Excel ya Google Sheets mein kholne ke liye hai.",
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
                        onClick = { exportBackupLauncher.launch(viewModel.buildDefaultBackupFileName()) },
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
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NoxPurpleBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NoxTextPrimary)
                    ) {
                        Text("Restore from Backup (.json)", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = { exportCsvLauncher.launch(viewModel.buildDefaultCsvFileName()) },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NoxTransferCyan.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NoxTransferCyan)
                    ) {
                        Text("Export Ledger to CSV (.csv)", fontWeight = FontWeight.SemiBold)
                    }

                    Text(
                        text = "Security Note: Vault PIN aur Recovery PIN backup ya CSV file mein export nahi hote.",
                        style = MaterialTheme.typography.labelSmall,
                        color = NoxTextMuted
                    )
                }
            }

            item {
                SettingsCard(title = "App & Privacy Info") {
                    InfoRow("App", "NoX Financial Record")
                    InfoRow("Storage", "Offline Local Room DB")
                    InfoRow("Vault Protection", "Android Keystore PIN")
                    InfoRow("Export Formats", "NoX JSON v1 & CSV")
                }
            }
        }
    }

    if (showLimitsDialog) {
        FinancialLimitsDialog(
            currentLimits = state.limits,
            errorMessage = limitsError,
            onClearError = { limitsError = null },
            onSave = { budget, goal, low ->
                viewModel.saveFinancialLimits(
                    monthlyBudgetInput = budget,
                    savingsGoalInput = goal,
                    lowBalanceInput = low,
                    onSuccess = { msg ->
                        showLimitsDialog = false
                        limitsError = null
                        onShowMessage(msg)
                    },
                    onError = { err -> limitsError = err }
                )
            },
            onDismiss = { showLimitsDialog = false; limitsError = null }
        )
    }

    activeTagDialogType?.let { tagType ->
        AddCustomTagDialog(
            tagType = tagType,
            errorMessage = tagError,
            onClearError = { tagError = null },
            onSave = { name ->
                viewModel.addCustomTag(
                    tagType = tagType,
                    rawName = name,
                    onSuccess = { msg ->
                        activeTagDialogType = null
                        tagError = null
                        onShowMessage(msg)
                    },
                    onError = { err -> tagError = err }
                )
            },
            onDismiss = { activeTagDialogType = null; tagError = null }
        )
    }

    if (showChangePinDialog) {
        ChangeVaultPinDialog(
            errorMessage = pinError,
            onClearError = { pinError = null },
            onSave = { current, newPin, confirm ->
                viewModel.changeVaultPin(
                    currentPin = current,
                    newPin = newPin,
                    confirmPin = confirm,
                    onSuccess = { msg ->
                        showChangePinDialog = false
                        pinError = null
                        onShowMessage(msg)
                    },
                    onError = { err -> pinError = err }
                )
            },
            onDismiss = { showChangePinDialog = false; pinError = null }
        )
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
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = NoxTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

@Composable
private fun TagGroupSection(
    title: String,
    tags: List<CustomTagEntity>,
    accent: Color,
    onAddClick: () -> Unit,
    onDeleteClick: (CustomTagEntity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = NoxTextPrimary, fontWeight = FontWeight.Medium)
            Surface(
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onAddClick),
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "+ Add",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        if (tags.isEmpty()) {
            Text(
                text = "Abhi koi custom tag nahi hai.",
                style = MaterialTheme.typography.labelSmall,
                color = NoxTextMuted
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, NoxBorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(tag.name, style = MaterialTheme.typography.labelMedium, color = NoxTextPrimary)
                            Text(
                                text = "×",
                                style = MaterialTheme.typography.titleSmall,
                                color = NoxSpendRed,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onDeleteClick(tag) }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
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
            Text("Limits, custom tags, vault PIN & exports", style = MaterialTheme.typography.bodySmall, color = NoxTextSecondary)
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

private fun formatLimitLabel(amountPaise: Long): String =
    if (amountPaise > 0L) formatInr(amountPaise) else "Off"
