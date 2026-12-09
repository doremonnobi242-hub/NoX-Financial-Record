package com.nox.financialrecord.data.repository

import androidx.room.withTransaction
import com.nox.financialrecord.data.local.NoxDatabase
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.ui.dashboard.TransactionType
import kotlinx.coroutines.flow.Flow

private class BalanceGuardException(message: String) : RuntimeException(message)

class HistoryRepository(
    private val database: NoxDatabase
) {
    private val dao = database.noxDao()

    fun observeAllTransactions(): Flow<List<TransactionEntity>> =
        dao.observeAllTransactions()

    suspend fun getTransactionById(id: Long): TransactionEntity? =
        dao.getTransactionById(id)

    suspend fun updateTransaction(
        id: Long,
        amountPaise: Long,
        categoryOrSource: String,
        reason: String,
        note: String
    ): TransactionActionResult {
        val cleanReason = reason.trim()
        val cleanNote = note.trim()
        if (amountPaise <= 0L) {
            return TransactionActionResult.Error("Amount ₹0 se zyada hona chahiye")
        }
        if (cleanReason.isEmpty()) {
            return TransactionActionResult.Error("Reason likhna zaroori hai")
        }

        val now = System.currentTimeMillis()
        return try {
            database.withTransaction {
                val existing = dao.getTransactionById(id)
                    ?: throw BalanceGuardException("Transaction nahi mila")

                if (existing.type == TransactionType.OPENING.name) {
                    throw BalanceGuardException("Opening balance yahan se edit nahi ho sakta")
                }

                val finalTag = if (existing.type == TransactionType.TRANSFER.name) {
                    "Self Transfer"
                } else {
                    categoryOrSource.trim().ifEmpty { existing.categoryOrSource }
                }

                dao.updateTransaction(
                    existing.copy(
                        amountPaise = amountPaise,
                        categoryOrSource = finalTag,
                        reason = cleanReason,
                        note = cleanNote
                    )
                )
                dao.recalculateAllWalletBalances(now)
                ensureNoNegativeWallets("Edit")
            }
            TransactionActionResult.Success(id)
        } catch (e: BalanceGuardException) {
            TransactionActionResult.Error(e.message ?: "Edit cancel ho gaya")
        }
    }

    suspend fun deleteTransaction(id: Long): TransactionActionResult {
        val now = System.currentTimeMillis()
        return try {
            database.withTransaction {
                val existing = dao.getTransactionById(id)
                    ?: throw BalanceGuardException("Transaction nahi mila")

                if (existing.type == TransactionType.OPENING.name) {
                    throw BalanceGuardException("Opening balance delete nahi kar sakte")
                }

                dao.deleteTransactionById(id)
                dao.recalculateAllWalletBalances(now)
                ensureNoNegativeWallets("Delete")
            }
            TransactionActionResult.Success(id)
        } catch (e: BalanceGuardException) {
            TransactionActionResult.Error(e.message ?: "Delete cancel ho gaya")
        }
    }

    private suspend fun ensureNoNegativeWallets(action: String) {
        val negativeWallet = dao.getAllWalletsOnce().firstOrNull { it.balancePaise < 0L }
        if (negativeWallet != null) {
            throw BalanceGuardException(
                "$action nahi ho sakta: ${negativeWallet.displayName} negative ho jayega"
            )
        }
    }
}
