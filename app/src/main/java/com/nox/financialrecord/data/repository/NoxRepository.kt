package com.nox.financialrecord.data.repository

import androidx.room.withTransaction
import com.nox.financialrecord.data.local.AppMetaEntity
import com.nox.financialrecord.data.local.MetaKeys
import com.nox.financialrecord.data.local.NoxDatabase
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.data.local.WalletEntity
import com.nox.financialrecord.ui.dashboard.RecentTransactionUi
import com.nox.financialrecord.ui.dashboard.TransactionType
import com.nox.financialrecord.ui.dashboard.WalletType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NoxRepository(
    private val database: NoxDatabase
) {
    private val dao = database.noxDao()

    val walletsFlow: Flow<List<WalletEntity>> = dao.observeAllWallets()

    val isOpeningSetupDoneFlow: Flow<Boolean> =
        dao.observeMetaValue(MetaKeys.OPENING_SETUP_DONE).map { it == "true" }

    fun observeRecentTransactions(limit: Int = 10): Flow<List<RecentTransactionUi>> =
        dao.observeRecentTransactions(limit).map { list ->
            list.map { it.toRecentUi() }
        }

    suspend fun ensureDefaultWalletsExist() {
        val now = System.currentTimeMillis()
        val defaults = listOf(
            WalletEntity(WalletType.CURRENT.name, WalletType.CURRENT.displayName, 0L, 0L, now),
            WalletEntity(WalletType.MY_BALANCE.name, WalletType.MY_BALANCE.displayName, 0L, 0L, now),
            WalletEntity(WalletType.SAVINGS.name, WalletType.SAVINGS.displayName, 0L, 0L, now)
        )
        dao.insertWalletsIfAbsent(defaults)
        if (dao.getMetaValue(MetaKeys.CURRENCY_SYMBOL) == null) {
            dao.upsertMeta(AppMetaEntity(MetaKeys.CURRENCY_SYMBOL, "₹"))
        }
    }

    suspend fun saveOpeningBalances(
        currentPaise: Long,
        myBalancePaise: Long,
        savingsPaise: Long
    ) {
        require(currentPaise >= 0L && myBalancePaise >= 0L && savingsPaise >= 0L) {
            "Opening balances cannot be negative"
        }

        val now = System.currentTimeMillis()
        database.withTransaction {
            val entries = listOf(
                WalletType.CURRENT to currentPaise,
                WalletType.MY_BALANCE to myBalancePaise,
                WalletType.SAVINGS to savingsPaise
            )

            for ((walletType, openingPaise) in entries) {
                dao.upsertWallet(
                    WalletEntity(
                        walletKey = walletType.name,
                        displayName = walletType.displayName,
                        openingBalancePaise = openingPaise,
                        balancePaise = openingPaise,
                        updatedAtMillis = now
                    )
                )

                if (openingPaise > 0L) {
                    dao.insertTransaction(
                        TransactionEntity(
                            type = TransactionType.OPENING.name,
                            amountPaise = openingPaise,
                            sourceWallet = null,
                            destinationWallet = walletType.name,
                            categoryOrSource = "Opening Balance",
                            reason = "Initial ${walletType.displayName} setup",
                            note = "Starting balance (not counted as income)",
                            timestampMillis = now
                        )
                    )
                }
            }

            dao.recalculateAllWalletBalances(now)
            dao.upsertMeta(AppMetaEntity(MetaKeys.OPENING_SETUP_DONE, "true"))
        }
    }

    suspend fun skipOpeningSetup() {
        database.withTransaction {
            ensureDefaultWalletsExist()
            dao.upsertMeta(AppMetaEntity(MetaKeys.OPENING_SETUP_DONE, "true"))
        }
    }
}

fun TransactionEntity.toRecentUi(): RecentTransactionUi {
    val txType = runCatching { TransactionType.valueOf(type) }
        .getOrDefault(TransactionType.SPEND)

    val walletSummary = when (txType) {
        TransactionType.ADD -> walletLabel(destinationWallet)
        TransactionType.SPEND -> walletLabel(sourceWallet)
        TransactionType.TRANSFER -> "${walletLabel(sourceWallet)} → ${walletLabel(destinationWallet)}"
        TransactionType.OPENING -> walletLabel(destinationWallet)
    }

    return RecentTransactionUi(
        id = id,
        type = txType,
        amountPaise = amountPaise,
        reason = reason,
        categoryOrSource = categoryOrSource,
        walletSummary = walletSummary,
        timestampMillis = timestampMillis
    )
}

private fun walletLabel(walletKey: String?): String {
    if (walletKey.isNullOrBlank()) return "Wallet"
    return runCatching { WalletType.valueOf(walletKey).displayName }
        .getOrDefault(walletKey)
}
