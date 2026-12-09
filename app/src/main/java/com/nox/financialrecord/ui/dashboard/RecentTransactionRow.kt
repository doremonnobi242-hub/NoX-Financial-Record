package com.nox.financialrecord.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.theme.NoxBorderSubtle
import com.nox.financialrecord.ui.theme.NoxCardElevated
import com.nox.financialrecord.ui.theme.NoxCardSurface
import com.nox.financialrecord.ui.theme.NoxIncomeGreen
import com.nox.financialrecord.ui.theme.NoxSpendRed
import com.nox.financialrecord.ui.theme.NoxTextMuted
import com.nox.financialrecord.ui.theme.NoxTextPrimary
import com.nox.financialrecord.ui.theme.NoxTextSecondary
import com.nox.financialrecord.ui.theme.NoxTransferCyan
import com.nox.financialrecord.ui.theme.NoxViolet

@Composable
fun RecentTransactionRow(
    transaction: RecentTransactionUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, tintColor, amountPrefix) = when (transaction.type) {
        TransactionType.ADD -> Triple(Icons.Rounded.ArrowDownward, NoxIncomeGreen, "+")
        TransactionType.SPEND -> Triple(Icons.Rounded.ArrowUpward, NoxSpendRed, "-")
        TransactionType.TRANSFER -> Triple(Icons.Rounded.SwapHoriz, NoxTransferCyan, "")
        TransactionType.OPENING -> Triple(Icons.Rounded.AccountBalanceWallet, NoxViolet, "")
    }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, NoxBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tintColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = transaction.type.label,
                    tint = tintColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.reason,
                    style = MaterialTheme.typography.bodyLarge,
                    color = NoxTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${transaction.categoryOrSource} • ${transaction.walletSummary}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NoxTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatTimestamp(transaction.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = NoxTextMuted
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "$amountPrefix${formatInr(transaction.amountPaise)}",
                style = MaterialTheme.typography.titleMedium,
                color = tintColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun EmptyTransactionsCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, NoxBorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NoxCardElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = NoxViolet,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No transactions yet",
                style = MaterialTheme.typography.titleMedium,
                color = NoxTextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Use ADD, SPEND or Transfer to record every rupee.",
                style = MaterialTheme.typography.bodyMedium,
                color = NoxTextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
