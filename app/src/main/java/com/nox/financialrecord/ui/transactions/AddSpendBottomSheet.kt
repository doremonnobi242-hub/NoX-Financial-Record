package com.nox.financialrecord.ui.transactions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.dashboard.WalletType
import com.nox.financialrecord.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSpendBottomSheet(
    mode: TransactionFormMode,
    initialWallet: WalletType?,
    viewModel: TransactionFormViewModel,
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit
) {
    val tags by if (mode == TransactionFormMode.ADD) {
        viewModel.incomeSources.collectAsState()
    } else {
        viewModel.spendCategories.collectAsState()
    }
    val isSubmitting by viewModel.isSubmitting.collectAsState()

    var selectedWallet by remember(initialWallet) { mutableStateOf(initialWallet ?: WalletType.MY_BALANCE) }
    var amountInput by remember { mutableStateOf("") }
    var selectedTag by remember(mode) { mutableStateOf(tags.firstOrNull() ?: "Other") }
    var reason by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var showCustomTagDialog by remember { mutableStateOf(false) }
    var customTagError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tags) {
        if (tags.isNotEmpty() && selectedTag !in tags) {
            selectedTag = tags.first()
        }
    }

    val isAdd = mode == TransactionFormMode.ADD
    val accentColor = if (isAdd) NoxIncomeGreen else NoxSpendRed
    val tagLabel = if (isAdd) "Income Source" else "Spend Category"
    val reasonHint = if (isAdd) "e.g. Monthly pocket money, Freelance work" else "e.g. Lunch with friends, Bus ticket"
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        containerColor = NoxCardSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = NoxBorderSubtle) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(mode.title, style = MaterialTheme.typography.titleLarge, color = NoxTextPrimary)
                Text("Auto Timestamp", style = MaterialTheme.typography.labelMedium, color = accentColor)
            }

            Spacer(modifier = Modifier.height(16.dp))

            WalletSelectorRow(
                selectedWallet = selectedWallet,
                accentColor = accentColor,
                onWalletSelected = {
                    selectedWallet = it
                    formError = null
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = amountInput,
                onValueChange = {
                    amountInput = it
                    formError = null
                },
                enabled = !isSubmitting,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Amount (₹) *") },
                placeholder = { Text("0.00", color = NoxTextMuted) },
                prefix = { Text("₹ ", color = accentColor, fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = noxTextFieldColors()
            )

            Spacer(modifier = Modifier.height(14.dp))

            TagPickerRow(
                label = tagLabel,
                tags = tags,
                selectedTag = selectedTag,
                accentColor = accentColor,
                onTagSelected = {
                    selectedTag = it
                    formError = null
                },
                onAddCustomClick = {
                    customTagError = null
                    showCustomTagDialog = true
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = reason,
                onValueChange = {
                    reason = it
                    formError = null
                },
                enabled = !isSubmitting,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Reason (Mandatory) *") },
                placeholder = { Text(reasonHint, color = NoxTextMuted) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                colors = noxTextFieldColors()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                enabled = !isSubmitting,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Note (Optional)") },
                placeholder = { Text("Extra details agar zaroorat ho...", color = NoxTextMuted) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                colors = noxTextFieldColors()
            )

            if (!formError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(formError!!, style = MaterialTheme.typography.bodyMedium, color = NoxSpendRed)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    viewModel.submitTransaction(
                        mode = mode,
                        wallet = selectedWallet,
                        amountInput = amountInput,
                        categoryOrSource = selectedTag,
                        reason = reason,
                        note = note,
                        onSuccess = onSuccess,
                        onError = { err -> formError = err }
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = if (isAdd) NoxPureBlack else NoxTextPrimary
                )
            ) {
                Text(
                    text = if (isSubmitting) "Saving..." else if (isAdd) "Save Income" else "Save Expense",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showCustomTagDialog) {
        CustomTagDialog(
            mode = mode,
            errorMessage = customTagError,
            onClearError = { customTagError = null },
            onConfirm = { newName ->
                viewModel.addCustomTag(
                    mode = mode,
                    rawName = newName,
                    onSuccess = { saved ->
                        selectedTag = saved
                        showCustomTagDialog = false
                        customTagError = null
                    },
                    onError = { err -> customTagError = err }
                )
            },
            onDismiss = { showCustomTagDialog = false }
        )
    }
}
