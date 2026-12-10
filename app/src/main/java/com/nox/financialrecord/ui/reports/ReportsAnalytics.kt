package com.nox.financialrecord.ui.reports

import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.data.repository.toRecentUi
import com.nox.financialrecord.ui.dashboard.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod(val label: String) {
    LAST_7_DAYS("7 Days"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time")
}

data class CategorySlice(
    val name: String,
    val amountPaise: Long,
    val percent: Float,
    val count: Int
)

data class TrendBar(
    val label: String,
    val addedPaise: Long,
    val spentPaise: Long
)

data class ReportsUiState(
    val period: ReportPeriod = ReportPeriod.THIS_MONTH,
    val totalAddedPaise: Long = 0L,
    val totalSpentPaise: Long = 0L,
    val totalTransferPaise: Long = 0L,
    val netFlowPaise: Long = 0L,
    val savingsRatePercent: Int = 0,
    val transactionCount: Int = 0,
    val spendBreakdown: List<CategorySlice> = emptyList(),
    val incomeBreakdown: List<CategorySlice> = emptyList(),
    val trendBars: List<TrendBar> = emptyList()
)

private data class ReportEntry(
    val type: TransactionType,
    val amountPaise: Long,
    val tag: String,
    val timestampMillis: Long
)

fun computeReportsState(
    transactions: List<TransactionEntity>,
    period: ReportPeriod,
    nowMillis: Long = System.currentTimeMillis()
): ReportsUiState {
    val allEntries = transactions.map { tx ->
        val ui = tx.toRecentUi()
        ReportEntry(
            type = ui.type,
            amountPaise = ui.amountPaise,
            tag = ui.categoryOrSource.trim().ifBlank { "Other" },
            timestampMillis = ui.timestampMillis
        )
    }
    val minTime = periodStartMillis(period, nowMillis)
    val filtered = allEntries.filter { it.timestampMillis >= minTime }

    val addEntries = filtered.filter { it.type == TransactionType.ADD }
    val spendEntries = filtered.filter { it.type == TransactionType.SPEND }
    val transferEntries = filtered.filter { it.type == TransactionType.TRANSFER }

    val totalAdded = addEntries.sumOf { it.amountPaise }
    val totalSpent = spendEntries.sumOf { it.amountPaise }
    val totalTransfer = transferEntries.sumOf { it.amountPaise }
    val netFlow = totalAdded - totalSpent
    val savingsRate = if (totalAdded > 0L) {
        ((netFlow.toDouble() / totalAdded.toDouble()) * 100.0).toInt().coerceIn(-999, 100)
    } else {
        0
    }

    return ReportsUiState(
        period = period,
        totalAddedPaise = totalAdded,
        totalSpentPaise = totalSpent,
        totalTransferPaise = totalTransfer,
        netFlowPaise = netFlow,
        savingsRatePercent = savingsRate,
        transactionCount = addEntries.size + spendEntries.size + transferEntries.size,
        spendBreakdown = buildSlices(spendEntries, totalSpent),
        incomeBreakdown = buildSlices(addEntries, totalAdded),
        trendBars = buildTrendBars(filtered, period, nowMillis)
    )
}

private fun buildSlices(entries: List<ReportEntry>, totalPaise: Long): List<CategorySlice> {
    if (entries.isEmpty() || totalPaise <= 0L) return emptyList()
    return entries
        .groupBy { it.tag }
        .map { (name, list) ->
            val sum = list.sumOf { it.amountPaise }
            CategorySlice(
                name = name,
                amountPaise = sum,
                percent = (sum.toFloat() / totalPaise.toFloat()) * 100f,
                count = list.size
            )
        }
        .sortedByDescending { it.amountPaise }
}

private fun periodStartMillis(period: ReportPeriod, nowMillis: Long): Long {
    if (period == ReportPeriod.ALL_TIME) return 0L
    val cal = startOfDayCalendar(nowMillis)
    when (period) {
        ReportPeriod.LAST_7_DAYS -> cal.add(Calendar.DAY_OF_YEAR, -6)
        ReportPeriod.THIS_MONTH -> cal.set(Calendar.DAY_OF_MONTH, 1)
        ReportPeriod.THIS_YEAR -> cal.set(Calendar.DAY_OF_YEAR, 1)
        ReportPeriod.ALL_TIME -> Unit
    }
    return cal.timeInMillis
}

private fun buildTrendBars(
    entries: List<ReportEntry>,
    period: ReportPeriod,
    nowMillis: Long
): List<TrendBar> = when (period) {
    ReportPeriod.LAST_7_DAYS -> buildDailyBars(entries, nowMillis)
    ReportPeriod.THIS_MONTH -> buildMonthWeekBars(entries, nowMillis)
    ReportPeriod.THIS_YEAR, ReportPeriod.ALL_TIME -> buildSixMonthBars(entries, nowMillis)
}

private fun buildDailyBars(entries: List<ReportEntry>, nowMillis: Long): List<TrendBar> {
    val dayFormat = SimpleDateFormat("EEE", Locale.ENGLISH)
    return (6 downTo 0).map { offset ->
        val cal = startOfDayCalendar(nowMillis).apply { add(Calendar.DAY_OF_YEAR, -offset) }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val end = cal.timeInMillis
        makeBar(dayFormat.format(Date(start)), entries, start, end)
    }
}

private fun buildMonthWeekBars(entries: List<ReportEntry>, nowMillis: Long): List<TrendBar> {
    val monthStart = startOfDayCalendar(nowMillis).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val maxDay = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)
    val ranges = listOf(1..7, 8..14, 15..21, 22..maxDay)
    return ranges.mapIndexed { idx, dayRange ->
        val start = (monthStart.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayRange.first) }.timeInMillis
        val end = (monthStart.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, dayRange.last)
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        makeBar("W${idx + 1}", entries, start, end)
    }
}

private fun buildSixMonthBars(entries: List<ReportEntry>, nowMillis: Long): List<TrendBar> {
    val monthFormat = SimpleDateFormat("MMM", Locale.ENGLISH)
    return (5 downTo 0).map { offset ->
        val cal = startOfDayCalendar(nowMillis).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -offset)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val end = cal.timeInMillis
        makeBar(monthFormat.format(Date(start)), entries, start, end)
    }
}

private fun startOfDayCalendar(nowMillis: Long): Calendar = Calendar.getInstance().apply {
    timeInMillis = nowMillis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}

private fun makeBar(label: String, entries: List<ReportEntry>, start: Long, end: Long): TrendBar {
    var added = 0L
    var spent = 0L
    for (item in entries) {
        if (item.timestampMillis >= start && item.timestampMillis < end) {
            when (item.type) {
                TransactionType.ADD -> added += item.amountPaise
                TransactionType.SPEND -> spent += item.amountPaise
                else -> Unit
            }
        }
    }
    return TrendBar(label = label, addedPaise = added, spentPaise = spent)
}
