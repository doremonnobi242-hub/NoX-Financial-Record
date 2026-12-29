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

    @Query("SELECT * FROM wallets ORDER BY sortOrder ASC, walletKey ASC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY sortOrder ASC, walletKey ASC")
    suspend fun getAllWalletsOnce(): List<WalletEntity>

    @Query("SELECT * FROM wallets WHERE walletKey = :walletKey LIMIT 1")
    suspend fun getWalletByKey(walletKey: String): WalletEntity?

    @Query("SELECT MAX(sortOrder) FROM wallets")
    suspend fun getMaxWalletSortOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWalletsIfAbsent(wallets: List<WalletEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: WalletEntity)

    @Query("UPDATE wallets SET balancePaise = :balancePaise, updatedAtMillis = :updatedAtMillis WHERE walletKey = :walletKey")
    suspend fun updateWalletBalance(walletKey: String, balancePaise: Long, updatedAtMillis: Long)

    @Query("UPDATE wallets SET sortOrder = :sortOrder, updatedAtMillis = :updatedAtMillis WHERE walletKey = :walletKey")
    suspend fun updateWalletOrder(walletKey: String, sortOrder: Int, updatedAtMillis: Long)

    @Query("UPDATE wallets SET isVisible = :isVisible, updatedAtMillis = :updatedAtMillis WHERE walletKey = :walletKey")
    suspend fun updateWalletVisibility(walletKey: String, isVisible: Boolean, updatedAtMillis: Long)

    @Query("UPDATE wallets SET cardSize = :cardSize, updatedAtMillis = :updatedAtMillis WHERE walletKey = :walletKey")
    suspend fun updateWalletCardSize(walletKey: String, cardSize: String, updatedAtMillis: Long)

    @Query(
        "UPDATE wallets SET displayName = :displayName, subtitle = :subtitle, " +
            "sortOrder = :sortOrder, isVisible = :isVisible, cardSize = :cardSize, " +
            "updatedAtMillis = :updatedAtMillis WHERE walletKey = :walletKey"
    )
    suspend fun updateWalletCustomization(
        walletKey: String,
        displayName: String,
        subtitle: String,
        sortOrder: Int,
        isVisible: Boolean,
        cardSize: String,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM wallets WHERE walletKey = :walletKey AND isCustom = 1")
    suspend fun deleteCustomWalletByKey(walletKey: String)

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

    @Query(
        "SELECT COUNT(*) FROM transactions " +
            "WHERE sourceWallet = :walletKey OR destinationWallet = :walletKey"
    )
    suspend fun getTransactionCountForWallet(walletKey: String): Int

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("UPDATE transactions SET receiptPath = :receiptPath WHERE id = :id")
    suspend fun updateTransactionReceipt(id: Long, receiptPath: String?)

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

    // --- Udhar & Split Tracker ---

    @Query(
        "SELECT * FROM udhar_entries " +
            "ORDER BY CASE WHEN status = 'OPEN' THEN 0 ELSE 1 END ASC, createdAtMillis DESC, id DESC"
    )
    fun observeAllUdharEntries(): Flow<List<UdharEntryEntity>>

    @Query("SELECT * FROM udhar_entries WHERE status = :status ORDER BY createdAtMillis DESC, id DESC")
    fun observeUdharByStatus(status: String): Flow<List<UdharEntryEntity>>

    @Query("SELECT * FROM udhar_entries WHERE id = :id LIMIT 1")
    suspend fun getUdharById(id: Long): UdharEntryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUdharEntry(entry: UdharEntryEntity): Long

    @Update
    suspend fun updateUdharEntry(entry: UdharEntryEntity)

    @Query(
        "UPDATE udhar_entries SET status = 'SETTLED', settledAtMillis = :settledAtMillis, " +
            "linkedTransactionId = :linkedTransactionId WHERE id = :id"
    )
    suspend fun markUdharSettled(id: Long, settledAtMillis: Long, linkedTransactionId: Long?)

    @Query("DELETE FROM udhar_entries WHERE id = :id")
    suspend fun deleteUdharEntryById(id: Long)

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

    @Query("SELECT * FROM udhar_entries ORDER BY createdAtMillis ASC, id ASC")
    suspend fun getAllUdharEntriesOnce(): List<UdharEntryEntity>

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM wallets")
    suspend fun deleteAllWallets()

    @Query("DELETE FROM app_meta")
    suspend fun deleteAllMeta()

    @Query("DELETE FROM custom_tags")
    suspend fun deleteAllCustomTags()

    @Query("DELETE FROM udhar_entries")
    suspend fun deleteAllUdharEntries()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWallets(wallets: List<WalletEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTransactions(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMeta(meta: List<AppMetaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCustomTags(tags: List<CustomTagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllUdharEntries(entries: List<UdharEntryEntity>)
}
