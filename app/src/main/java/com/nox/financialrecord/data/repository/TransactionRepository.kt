package com.nox.financialrecord.data.repository

import androidx.room.withTransaction
import com.nox.financialrecord.data.local.CustomTagEntity
import com.nox.financialrecord.data.local.NoxDatabase
import com.nox.financialrecord.data.local.TagTypes
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.ui.dashboard.TransactionType
import com.nox.financialrecord.ui.dashboard.WalletType
import com.nox.financialrecord.ui.dashboard.formatInr
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed class TransactionActionResult {
    data class Success(val transactionId: Long) : TransactionActionResult()
    data class Error(val message: String) : TransactionActionResult()
}

class TransactionRepository(
    private val database: NoxDatabase
) {
    private val dao = database.noxDao()

    companion object {
        val DEFAULT_INCOME_SOURCES = listOf(
            "Salary",
            "Pocket Money",
            "Freelance",
            "Gift",
            "Refund",
            "Business",
            "Other"
        )

        val DEFAULT_SPEND_CATEGORIES = listOf(
            "Food",
            "Travel",
            "Shopping",
            "Bills",
            "Recharge",
            "Entertainment",
            "Health",
            "Education",
            "Other"
        )
    }

    fun observeIncomeSources(): Flow<List<String>> =
        dao.observeTagsByType(TagTypes.INCOME_SOURCE).map { customTags ->
            mergeTags(DEFAULT_INCOME_SOURCES, customTags)
        }

    fun observeSpendCategories(): Flow<List<String>> =
        dao.observeTagsByType(TagTypes.SPEND_CATEGORY).map { customTags ->
            mergeTags(DEFAULT_SPEND_CATEGORIES, customTags)
        }

    suspend fun addCustomTag(tagType: String, rawName: String): TransactionActionResult {
        val cleaned = rawName.trim()
        if (cleaned.isEmpty()) {
            return TransactionActionResult.Error("Naam khaali nahi ho sakta")
        }
        if (cleaned.length > 24) {
            return TransactionActionResult.Error("Max 24 characters allowed hain")
        }

        val defaults = if (tagType == TagTypes.INCOME_SOURCE) {
            DEFAULT_INCOME_SOURCES
        } else {
            DEFAULT_SPEND_CATEGORIES
        }
        if (defaults.any { it.equals(cleaned, ignoreCase = true) }) {
            return TransactionActionResult.Error("'$cleaned' pehle se list mein hai")
        }

        dao.insertTag(CustomTagEntity(tagType = tagType, name = cleaned))
        return TransactionActionResult.Success(0L)
    }

    suspend fun addMoney(
        wallet: WalletType,
        amountPaise: Long,
        source: String,
        reason: String,
        note: String = ""
    ): TransactionActionResult {
        val cleanReason = reason.trim()
        val cleanSource = source.trim().ifEmpty { "Other" }
        val cleanNote = note.trim()

        if (amountPaise <= 0L) {
            return TransactionActionResult.Error("Amount ₹0 se zyada hona chahiye")
        }
        if (cleanReason.isEmpty()) {
            return TransactionActionResult.Error("Reason likhna zaroori hai")
        }

        val now = System.currentTimeMillis()
        val txId = database.withTransaction {
            val insertedId = dao.insertTransaction(
                TransactionEntity(
                    type = TransactionType.ADD.name,
                    amountPaise = amountPaise,
                    sourceWallet = null,
                    destinationWallet = wallet.name,
                    categoryOrSource = cleanSource,
                    reason = cleanReason,
                    note = cleanNote,
                    timestampMillis = now
                )
            )
            dao.recalculateWalletBalance(wallet.name, now)
            insertedId
        }
        return TransactionActionResult.Success(txId)
    }

    suspend fun spendMoney(
        wallet: WalletType,
        amountPaise: Long,
        category: String,
        reason: String,
        note: String = ""
    ): TransactionActionResult {
        val cleanReason = reason.trim()
        val cleanCategory = category.trim().ifEmpty { "Other" }
        val cleanNote = note.trim()

        if (amountPaise <= 0L) {
            return TransactionActionResult.Error("Amount ₹0 se zyada hona chahiye")
        }
        if (cleanReason.isEmpty()) {
            return TransactionActionResult.Error("Reason likhna zaroori hai")
        }

        val now = System.currentTimeMillis()
        return database.withTransaction {
            val currentWallet = dao.getWalletByKey(wallet.name)
                ?: return@withTransaction TransactionActionResult.Error("Wallet nahi mila")

            if (amountPaise > currentWallet.balancePaise) {
                val available = formatInr(currentWallet.balancePaise)
                return@withTransaction TransactionActionResult.Error(
                    "${wallet.displayName} mein itna balance nahi hai (Available: $available)"
                )
            }

            val insertedId = dao.insertTransaction(
                TransactionEntity(
                    type = TransactionType.SPEND.name,
                    amountPaise = amountPaise,
                    sourceWallet = wallet.name,
                    destinationWallet = null,
                    categoryOrSource = cleanCategory,
                    reason = cleanReason,
                    note = cleanNote,
                    timestampMillis = now
                )
            )
            dao.recalculateWalletBalance(wallet.name, now)
            TransactionActionResult.Success(insertedId)
        }
    }

    private fun mergeTags(defaults: List<String>, custom: List<CustomTagEntity>): List<String> {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        for (item in defaults + custom.map { it.name }) {
            val key = item.trim().lowercase()
            if (key.isNotEmpty() && seen.add(key)) {
                result.add(item.trim())
            }
        }
        return result
    }
}
