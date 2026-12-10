package com.nox.financialrecord.ui.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nox.financialrecord.ui.dashboard.formatInr
import com.nox.financialrecord.ui.theme.*
import kotlin.math.roundToInt

private val ChartPalette = listOf(
    NoxSpendRed,
    NoxElectricPurple,
    NoxTransferCyan,
    Color(0xFFFFB020),
    NoxIncomeGreen,
    Color(0xFFFF4D8D),
    NoxSoftViolet
)

fun chartSliceColor(index: Int): Color = ChartPalette[index % ChartPalette.size]

@Composable
fun CategoryDonutCard(
    title: String,
    centerLabel: String,
    totalPaise: Long,
    slices: List<CategorySlice>,
    emptyMessage: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, NoxBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = NoxTextPrimary, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(14.dp))

            if (slices.isEmpty() || totalPaise <= 0L) {
                Text(emptyMessage, style = MaterialTheme.typography.bodyMedium, color = NoxTextSecondary)
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().height(176.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(164.dp)) {
                        val strokePx = 22.dp.toPx()
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                        drawArc(
                            color = NoxBorderSubtle,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx)
                        )

                        var startAngle = -90f
                        val gap = if (slices.size > 1) 1.5f else 0f
                        slices.forEachIndexed { index, slice ->
                            val sweep = (slice.percent / 100f) * 360f
                            if (sweep > 0f) {
                                drawArc(
                                    color = chartSliceColor(index),
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - gap).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(centerLabel, style = MaterialTheme.typography.labelSmall, color = NoxTextSecondary)
                        Text(
                            text = formatInr(totalPaise),
                            style = MaterialTheme.typography.titleMedium,
                            color = NoxTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slices.forEachIndexed { index, slice ->
                        val color = chartSliceColor(index)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${slice.name} (${slice.count})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NoxTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${formatInr(slice.amountPaise)} • ${slice.percent.roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NoxTextSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(NoxBorderSubtle)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((slice.percent / 100f).coerceIn(0.02f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(color)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IncomeVsSpendBarCard(bars: List<TrendBar>) {
    val hasData = bars.any { it.addedPaise > 0L || it.spentPaise > 0L }
    val maxVal = bars.maxOfOrNull { maxOf(it.addedPaise, it.spentPaise) }?.coerceAtLeast(1L) ?: 1L

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = NoxCardSurface,
        border = BorderStroke(1.dp, NoxBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Added vs Spent", style = MaterialTheme.typography.titleMedium, color = NoxTextPrimary, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ChartLegendDot("Added", NoxIncomeGreen)
                    ChartLegendDot("Spent", NoxSpendRed)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (!hasData) {
                Text("Is period mein koi income ya spend entry nahi hai.", style = MaterialTheme.typography.bodyMedium, color = NoxTextSecondary)
            } else {
                Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    val count = bars.size.coerceAtLeast(1)
                    val groupWidth = size.width / count
                    val barWidth = (groupWidth * 0.28f).coerceIn(6.dp.toPx(), 18.dp.toPx())
                    val pairGap = 3.dp.toPx()
                    val topPad = 6.dp.toPx()
                    val usableHeight = size.height - topPad
                    val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                    listOf(topPad, topPad + usableHeight / 2f, size.height - 1.dp.toPx()).forEach { y ->
                        drawLine(
                            color = NoxBorderSubtle.copy(alpha = 0.7f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    bars.forEachIndexed { index, bar ->
                        val centerX = groupWidth * index + groupWidth / 2f
                        if (bar.addedPaise > 0L) {
                            val h = ((bar.addedPaise.toFloat() / maxVal.toFloat()) * usableHeight).coerceAtLeast(4.dp.toPx())
                            drawRoundRect(
                                color = NoxIncomeGreen,
                                topLeft = Offset(centerX - pairGap / 2f - barWidth, size.height - h),
                                size = Size(barWidth, h),
                                cornerRadius = corner
                            )
                        }
                        if (bar.spentPaise > 0L) {
                            val h = ((bar.spentPaise.toFloat() / maxVal.toFloat()) * usableHeight).coerceAtLeast(4.dp.toPx())
                            drawRoundRect(
                                color = NoxSpendRed,
                                topLeft = Offset(centerX + pairGap / 2f, size.height - h),
                                size = Size(barWidth, h),
                                cornerRadius = corner
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    bars.forEach { bar ->
                        Text(
                            text = bar.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = NoxTextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = NoxTextSecondary)
    }
}
