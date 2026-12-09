package com.nox.financialrecord.ui.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nox.financialrecord.ui.dashboard.WalletType
import com.nox.financialrecord.ui.theme.*

@Composable
fun WalletSelectorRow(
    selectedWallet: WalletType,
    accentColor: Color,
    onWalletSelected: (WalletType) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Select Wallet", style = MaterialTheme.typography.labelLarge, color = NoxTextSecondary)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WalletType.entries.forEach { wallet ->
                val isSelected = wallet == selectedWallet
                val shortLabel = when (wallet) {
                    WalletType.CURRENT -> "Current"
                    WalletType.MY_BALANCE -> "My Balance"
                    WalletType.SAVINGS -> "Savings"
                }
                Surface(
                    onClick = { onWalletSelected(wallet) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) accentColor.copy(alpha = 0.18f) else NoxCardElevated,
                    border = BorderStroke(1.dp, if (isSelected) accentColor else NoxBorderSubtle)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) accentColor else NoxTextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TagPickerRow(
    label: String,
    tags: List<String>,
    selectedTag: String,
    accentColor: Color,
    onTagSelected: (String) -> Unit,
    onAddCustomClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = NoxTextSecondary)
            Surface(
                onClick = onAddCustomClick,
                shape = RoundedCornerShape(50),
                color = NoxCardElevated,
                border = BorderStroke(1.dp, NoxPurpleBorder.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = NoxSoftViolet, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Custom", style = MaterialTheme.typography.labelMedium, color = NoxSoftViolet)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items = tags, key = { it }) { tag ->
                val isSelected = tag == selectedTag
                Surface(
                    onClick = { onTagSelected(tag) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) accentColor.copy(alpha = 0.18f) else NoxCardElevated,
                    border = BorderStroke(1.dp, if (isSelected) accentColor else NoxBorderSubtle)
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) accentColor else NoxTextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CustomTagDialog(
    mode: TransactionFormMode,
    errorMessage: String?,
    onClearError: () -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var tagName by remember { mutableStateOf("") }
    val title = if (mode == TransactionFormMode.ADD) "New Income Source" else "New Spend Category"
    val hint = if (mode == TransactionFormMode.ADD) "e.g. Tuition, Bonus" else "e.g. Gym, Books"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = NoxCardSurface,
            border = BorderStroke(1.dp, NoxPurpleBorder.copy(alpha = 0.8f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = NoxTextPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = tagName,
                    onValueChange = {
                        tagName = it
                        onClearError()
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(hint, color = NoxTextMuted) },
                    shape = RoundedCornerShape(14.dp),
                    colors = noxTextFieldColors()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = NoxSpendRed)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NoxBorderSubtle)
                    ) {
                        Text("Cancel", color = NoxTextSecondary)
                    }
                    Button(
                        onClick = { onConfirm(tagName) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NoxElectricPurple, contentColor = NoxTextPrimary)
                    ) {
                        Text("Add")
                    }
                }
            }
        }
    }
}

@Composable
fun noxTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NoxElectricPurple,
    unfocusedBorderColor = NoxBorderSubtle,
    focusedContainerColor = NoxCardElevated,
    unfocusedContainerColor = NoxCardElevated,
    focusedTextColor = NoxTextPrimary,
    unfocusedTextColor = NoxTextPrimary,
    focusedLabelColor = NoxSoftViolet,
    unfocusedLabelColor = NoxTextSecondary,
    cursorColor = NoxElectricPurple
)
