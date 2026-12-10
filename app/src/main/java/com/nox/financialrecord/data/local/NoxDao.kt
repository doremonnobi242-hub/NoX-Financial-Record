package com.nox.financialrecord.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoxDao {

    // --- Wallets ---

    @Query("SELECT * FROM wallets ORDER BY walletKey ASC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets")
    suspend fun getAllWalletsOnce(): List<WalletEntity>

    @Query("SELECT * FROM wallets WHERE walletKey = :walletKey LIMIT 1")
    suspend fun getWalletByKey(walletKey: String): WalletEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWalletsIfAbsent(wallets: List<WalletEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: WalletEntity)

    @Query("UPDATE wallets SET balancePaise = :balancePaise, updatedAtMillis = :updatedAtMillis WHERE walletKey = :walletKey")
    suspend fun updateWalletBalance(walletKey: String, balancePaise: Long, updatedAtMillis: Long)

    // --- Transactions ---

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC LIMIT :limit")
    fun observeRecentTransactions(limit: Int): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions " +
            "WHERE sourceWallet = :walletKey OR destinationWallet = :walletKey " +
            "ORDER BY timestampMillis DESC, id DESC"
    )
    fun observeWalletTransactions(walletKey: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    // --- Ledger Reconciliation (Exact Long Paise Math) ---

    @Query(
        "SELECT COALESCE(SUM(amountPaise), 0) FROM transactions " +
            "WHERE destinationWallet = :walletKey " +
            "AND type IN ('ADD', 'TRANSFER') " +
            "AND status = 'COMPLETED'"
    )
    suspend fun getTotalInflowPaise(walletKey: String): Long

    @Query(
        "SELECT COALESCE(SUM(amountPaise), 0) FROM transactions " +
            "WHERE sourceWallet = :walletKey " +
            "AND type IN ('SPEND', 'TRANSFER') " +
            "AND status = 'COMPLETED'"
    )
    suspend fun getTotalOutflowPaise(walletKey: String): Long

    @Transaction
    suspend fun recalculateWalletBalance(walletKey: String, nowMillis: Long) {
        val wallet = getWalletByKey(walletKey) ?: return
        val inflows = getTotalInflowPaise(walletKey)
        val outflows = getTotalOutflowPaise(walletKey)
        val exactBalance = wallet.openingBalancePaise + inflows - outflows
        updateWalletBalance(walletKey, exactBalance, nowMillis)
    }

    @Transaction
    suspend fun recalculateAllWalletBalances(nowMillis: Long) {
        val wallets = getAllWalletsOnce()
        for (wallet in wallets) {
            recalculateWalletBalance(wallet.walletKey, nowMillis)
        }
    }

    // --- App Meta / Settings ---

    @Query("SELECT value FROM app_meta WHERE `key` = :metaKey LIMIT 1")
    fun observeMetaValue(metaKey: String): Flow<String?>

    @Query("SELECT value FROM app_meta WHERE `key` = :metaKey LIMIT 1")
    suspend fun getMetaValue(metaKey: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: AppMetaEntity)

    // --- Custom Income Sources & Expense Categories ---

    @Query("SELECT * FROM custom_tags WHERE tagType = :tagType ORDER BY name ASC")
    fun observeTagsByType(tagType: String): Flow<List<CustomTagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: CustomTagEntity)

    @Query("DELETE FROM custom_tags WHERE id = :id")
    suspend fun deleteTagById(id: Long)

    // --- Backup & Restore Helpers ---

    @Query("SELECT * FROM transactions ORDER BY timestampMillis ASC, id ASC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT * FROM app_meta ORDER BY `key` ASC")
    suspend fun getAllMetaOnce(): List<AppMetaEntity>

    @Query("SELECT * FROM custom_tags ORDER BY id ASC")
    suspend fun getAllCustomTagsOnce(): List<CustomTagEntity>

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM wallets")
    suspend fun deleteAllWallets()

    @Query("DELETE FROM app_meta")
    suspend fun deleteAllMeta()

    @Query("DELETE FROM custom_tags")
    suspend fun deleteAllCustomTags()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWallets(wallets: List<WalletEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTransactions(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMeta(meta: List<AppMetaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCustomTags(tags: List<CustomTagEntity>)
}
