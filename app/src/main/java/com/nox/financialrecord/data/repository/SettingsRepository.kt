package com.nox.financialrecord.data.repository

import com.nox.financialrecord.data.local.AppMetaEntity
import com.nox.financialrecord.data.local.CustomTagEntity
import com.nox.financialrecord.data.local.MetaKeys
import com.nox.financialrecord.data.local.NoxDatabase
import com.nox.financialrecord.data.local.TagTypes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class FinancialLimits(
    val monthlyBudgetPaise: Long = 0L,
    val savingsGoalPaise: Long = 0L,
    val lowBalanceWarningPaise: Long = 0L
)

sealed class SettingsActionResult {
    data class Success(val message: String) : SettingsActionResult()
    data class Error(val message: String) : SettingsActionResult()
}

sealed class CsvExportResult {
    data class Success(val csvContent: String, val rowCount: Int) : CsvExportResult()
    data class Error(val message: String) : CsvExportResult()
}

class SettingsRepository(
    private val database: NoxDatabase
) {
    private val dao = database.noxDao()

    fun observeFinancialLimits(): Flow<FinancialLimits> = combine(
        dao.observeMetaValue(MetaKeys.MONTHLY_BUDGET_PAISE),
        dao.observeMetaValue(MetaKeys.SAVINGS_GOAL_PAISE),
        dao.observeMetaValue(MetaKeys.LOW_BALANCE_WARNING_PAISE)
    ) { budget, goal, lowBalance ->
        FinancialLimits(
            monthlyBudgetPaise = budget?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
            savingsGoalPaise = goal?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
            lowBalanceWarningPaise = lowBalance?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        )
    }

    suspend fun saveFinancialLimits(
        monthlyBudgetPaise: Long,
        savingsGoalPaise: Long,
        lowBalanceWarningPaise: Long
    ): SettingsActionResult = try {
        dao.upsertMeta(
            AppMetaEntity(
                key = MetaKeys.MONTHLY_BUDGET_PAISE,
                value = monthlyBudgetPaise.coerceAtLeast(0L).toString()
            )
        )
        dao.upsertMeta(
            AppMetaEntity(
                key = MetaKeys.SAVINGS_GOAL_PAISE,
                value = savingsGoalPaise.coerceAtLeast(0L).toString()
            )
        )
        dao.upsertMeta(
            AppMetaEntity(
                key = MetaKeys.LOW_BALANCE_WARNING_PAISE,
                value = lowBalanceWarningPaise.coerceAtLeast(0L).toString()
            )
        )
        SettingsActionResult.Success("Budget & alerts saved!")
    } catch (e: Exception) {
        SettingsActionResult.Error("Limits save nahi ho payi: ${e.message ?: "DB error"}")
    }

    fun observeCustomIncomeSources(): Flow<List<CustomTagEntity>> =
        dao.observeTagsByType(TagTypes.INCOME_SOURCE)

    fun observeCustomSpendCategories(): Flow<List<CustomTagEntity>> =
        dao.observeTagsByType(TagTypes.SPEND_CATEGORY)

    suspend fun addCustomTag(tagType: String, rawName: String): SettingsActionResult {
        val clean = rawName.trim()
        if (clean.isEmpty()) {
            return SettingsActionResult.Error("Naam khaali nahi ho sakta")
        }
        if (clean.length > 30) {
            return SettingsActionResult.Error("Naam max 30 characters ka rakho")
        }
        return try {
            val existing = dao.getAllCustomTagsOnce()
            val duplicate = existing.any {
                it.tagType == tagType && it.name.equals(clean, ignoreCase = true)
            }
            if (duplicate) {
                return SettingsActionResult.Error("'$clean' pehle se added hai")
            }
            dao.insertTag(CustomTagEntity(tagType = tagType, name = clean))
            val label = if (tagType == TagTypes.INCOME_SOURCE) "Income source" else "Spend category"
            SettingsActionResult.Success("$label '$clean' added!")
        } catch (e: Exception) {
            SettingsActionResult.Error("Add nahi ho paya: ${e.message ?: "DB error"}")
        }
    }

    suspend fun deleteCustomTag(id: Long): SettingsActionResult = try {
        dao.deleteTagById(id)
        SettingsActionResult.Success("Tag delete ho gaya")
    } catch (e: Exception) {
        SettingsActionResult.Error("Delete nahi ho paya: ${e.message ?: "DB error"}")
    }

    suspend fun createCsvLedger(): CsvExportResult = try {
        val transactions = dao.getAllTransactionsOnce()
        if (transactions.isEmpty()) {
            CsvExportResult.Error("CSV export ke liye koi transaction nahi hai")
        } else {
            val walletNames = dao.getAllWalletsOnce().associate { it.walletKey to it.displayName }
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
            val timeFmt = SimpleDateFormat("hh:mm a", Locale.ENGLISH)

            val sb = StringBuilder("\uFEFF")
            sb.append("Date,Time,Type,Amount (INR),From Wallet,To Wallet,Category / Source,Reason,Note,Status\n")

            for (tx in transactions) {
                val dateObj = Date(tx.timestampMillis)
                val fromName = tx.sourceWallet?.let { walletNames[it] ?: it }.orEmpty()
                val toName = tx.destinationWallet?.let { walletNames[it] ?: it }.orEmpty()

                sb.append(csvEscape(dateFmt.format(dateObj))).append(',')
                sb.append(csvEscape(timeFmt.format(dateObj))).append(',')
                sb.append(csvEscape(tx.type)).append(',')
                sb.append(formatPaiseDecimal(tx.amountPaise)).append(',')
                sb.append(csvEscape(fromName)).append(',')
                sb.append(csvEscape(toName)).append(',')
                sb.append(csvEscape(tx.categoryOrSource)).append(',')
                sb.append(csvEscape(tx.reason)).append(',')
                sb.append(csvEscape(tx.note)).append(',')
                sb.append(csvEscape(tx.status)).append('\n')
            }

            CsvExportResult.Success(
                csvContent = sb.toString(),
                rowCount = transactions.size
            )
        }
    } catch (e: Exception) {
        CsvExportResult.Error("CSV export fail ho gaya: ${e.message ?: "Unknown error"}")
    }

    private fun formatPaiseDecimal(amountPaise: Long): String {
        val sign = if (amountPaise < 0L) "-" else ""
        val absVal = abs(amountPaise)
        val rupees = absVal / 100L
        val paise = absVal % 100L
        return "$sign$rupees.${paise.toString().padStart(2, '0')}"
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        return if (clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
