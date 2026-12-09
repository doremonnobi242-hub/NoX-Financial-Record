package com.nox.financialrecord.data.repository

import androidx.room.withTransaction
import com.nox.financialrecord.data.local.NoxDatabase
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.ui.dashboard.TransactionType
import com.nox.financialrecord.ui.dashboard.WalletType
import com.nox.financialrecord.ui.dashboard.formatInr
import java.util.UUID

class TransferRepository(
    private val database: NoxDatabase
) {
    private val dao = database.noxDao()

    suspend fun transferMoney(
        fromWallet: WalletType,
        toWallet: WalletType,
        amountPaise: Long,
        reason: String,
        note: String = ""
    ): TransactionActionResult {
        val cleanReason = reason.trim()
        val cleanNote = note.trim()

        if (fromWallet == toWallet) {
            return TransactionActionResult.Error("Same wallet mein transfer nahi kar sakte")
        }
        if (amountPaise <= 0L) {
            return TransactionActionResult.Error("Amount ₹0 se zyada hona chahiye")
        }
        if (cleanReason.isEmpty()) {
            return TransactionActionResult.Error("Reason likhna zaroori hai")
        }

        val now = System.currentTimeMillis()
        val groupId = UUID.randomUUID().toString()

        return database.withTransaction {
            val source = dao.getWalletByKey(fromWallet.name)
                ?: return@withTransaction TransactionActionResult.Error("Source wallet nahi mila")
            dao.getWalletByKey(toWallet.name)
                ?: return@withTransaction TransactionActionResult.Error("Destination wallet nahi mila")

            if (amountPaise > source.balancePaise) {
                val errorText = if (fromWallet == WalletType.CURRENT) {
                    "Current Balance mein itna balance nahi hai"
                } else {
                    "${fromWallet.displayName} mein itna balance nahi hai (Available: ${formatInr(source.balancePaise)})"
                }
                return@withTransaction TransactionActionResult.Error(errorText)
            }

            val insertedId = dao.insertTransaction(
                TransactionEntity(
                    type = TransactionType.TRANSFER.name,
                    amountPaise = amountPaise,
                    sourceWallet = fromWallet.name,
                    destinationWallet = toWallet.name,
                    categoryOrSource = "Self Transfer",
                    reason = cleanReason,
                    note = cleanNote,
                    timestampMillis = now,
                    transferGroupId = groupId
                )
            )

            dao.recalculateWalletBalance(fromWallet.name, now)
            dao.recalculateWalletBalance(toWallet.name, now)
            TransactionActionResult.Success(insertedId)
        }
    }
}
