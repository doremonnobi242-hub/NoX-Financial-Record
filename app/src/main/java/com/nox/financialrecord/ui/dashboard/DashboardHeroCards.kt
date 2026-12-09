package com.nox.financialrecord.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.theme.NoxBorderSubtle
import com.nox.financialrecord.ui.theme.NoxCardSurface
import com.nox.financialrecord.ui.theme.NoxDeepPurpleGlow
import com.nox.financialrecord.ui.theme.NoxElectricPurple
import com.nox.financialrecord.ui.theme.NoxGlassSheen
import com.nox.financialrecord.ui.theme.NoxIncomeGreen
import com.nox.financialrecord.ui.theme.NoxPurpleBorder
import com.nox.financialrecord.ui.theme.NoxSoftViolet
import com.nox.financialrecord.ui.theme.NoxSpendRed
import com.nox.financialrecord.ui.theme.NoxTextPrimary
import com.nox.financialrecord.ui.theme.NoxTextSecondary
import com.nox.financialrecord.ui.theme.NoxTransferCyan
import com.nox.financialrecord.ui.theme.NoxViolet

@Composable
fun TotalMoneyHeroCard(
    totalMoneyPaise: Long,
    isCurrentUnlocked: Boolean,
    onToggleCurrentVisibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val heroGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF281557), NoxDeepPurpleGlow, NoxCardSurface)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(heroGradient)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        NoxElectricPurple.copy(alpha = 0.7f),
                        NoxPurpleBorder.copy(alpha = 0.45f),
                        NoxGlassSheen
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
            .padding(22.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL MONEY (ALL 3 WALLETS)",
                    style = MaterialTheme.typography.labelMedium,
                    color = NoxSoftViolet
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NoxElectricPurple.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, NoxViolet.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "OFFLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = NoxViolet,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = isCurrentUnlocked,
                label = "TotalBalanceVisibility"
            ) { unlocked ->
                Text(
                    text = if (unlocked) formatInr(totalMoneyPaise) else "₹ ••••••",
                    style = MaterialTheme.typography.displaySmall,
                    color = NoxTextPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleCurrentVisibility)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isCurrentUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = NoxViolet,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isCurrentUnlocked) {
                        "Current Balance unlocked • Transfers not double-counted"
                    } else {
                        "Tap Eye on Current Balance to reveal exact total"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = NoxTextSecondary
                )
            }
        }
    }
}

@Composable
fun QuickActionBar(
    onAddClick: () -> Unit,
    onSpendClick: () -> Unit,
    onTransferClick: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionButton("ADD", Icons.Rounded.Add, NoxIncomeGreen, onAddClick, Modifier.weight(1f))
        QuickActionButton("SPEND", Icons.Rounded.Remove, NoxSpendRed, onSpendClick, Modifier.weight(1f))
        QuickActionButton("Transfer", Icons.Rounded.SwapHoriz, NoxTransferCyan, onTransferClick, Modifier.weight(1f))
        QuickActionButton("History", Icons.Rounded.History, NoxViolet, onHistoryClick, Modifier.weight(1f))
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, NoxBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = NoxTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
