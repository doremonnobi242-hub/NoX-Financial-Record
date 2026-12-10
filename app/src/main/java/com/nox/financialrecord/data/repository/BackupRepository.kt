package com.nox.financialrecord.data.repository

import androidx.room.withTransaction
import com.nox.financialrecord.data.local.AppMetaEntity
import com.nox.financialrecord.data.local.CustomTagEntity
import com.nox.financialrecord.data.local.NoxDatabase
import com.nox.financialrecord.data.local.TransactionEntity
import com.nox.financialrecord.data.local.WalletEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject

data class BackupRecordCounts(
    val walletCount: Int = 0,
    val transactionCount: Int = 0
)

data class BackupPreview(
    val exportedAtMillis: Long,
    val walletCount: Int,
    val transactionCount: Int,
    val customTagCount: Int
)

sealed class BackupExportResult {
    data class Success(
        val jsonContent: String,
        val walletCount: Int,
        val transactionCount: Int
    ) : BackupExportResult()

    data class Error(val message: String) : BackupExportResult()
}

sealed class BackupInspectResult {
    data class Valid(val preview: BackupPreview) : BackupInspectResult()
    data class Invalid(val message: String) : BackupInspectResult()
}

sealed class BackupRestoreResult {
    data class Success(val walletCount: Int, val transactionCount: Int) : BackupRestoreResult()
    data class Error(val message: String) : BackupRestoreResult()
}

private data class ParsedBackup(
    val exportedAtMillis: Long,
    val wallets: List<WalletEntity>,
    val transactions: List<TransactionEntity>,
    val meta: List<AppMetaEntity>,
    val customTags: List<CustomTagEntity>
)

class BackupRepository(
    private val database: NoxDatabase
) {
    private val dao = database.noxDao()

    fun observeRecordCounts(): Flow<BackupRecordCounts> = combine(
        dao.observeAllWallets(),
        dao.observeAllTransactions()
    ) { wallets, transactions ->
        BackupRecordCounts(
            walletCount = wallets.size,
            transactionCount = transactions.size
        )
    }

    suspend fun createBackupJson(): BackupExportResult = try {
        val wallets = dao.getAllWalletsOnce()
        val transactions = dao.getAllTransactionsOnce()
        val meta = dao.getAllMetaOnce()
        val tags = dao.getAllCustomTagsOnce()

        val root = JSONObject().apply {
            put("appId", BACKUP_APP_ID)
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAtMillis", System.currentTimeMillis())
            put("wallets", JSONArray().apply {
                wallets.forEach { w ->
                    put(JSONObject().apply {
                        put("walletKey", w.walletKey)
                        put("displayName", w.displayName)
                        put("openingBalancePaise", w.openingBalancePaise)
                        put("balancePaise", w.balancePaise)
                        put("updatedAtMillis", w.updatedAtMillis)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                transactions.forEach { tx ->
                    put(JSONObject().apply {
                        put("id", tx.id)
                        put("type", tx.type)
                        put("amountPaise", tx.amountPaise)
                        put("sourceWallet", tx.sourceWallet ?: JSONObject.NULL)
                        put("destinationWallet", tx.destinationWallet ?: JSONObject.NULL)
                        put("categoryOrSource", tx.categoryOrSource)
                        put("reason", tx.reason)
                        put("note", tx.note)
                        put("timestampMillis", tx.timestampMillis)
                        put("transferGroupId", tx.transferGroupId ?: JSONObject.NULL)
                        put("status", tx.status)
                    })
                }
            })
            put("appMeta", JSONArray().apply {
                meta.forEach { m ->
                    put(JSONObject().apply {
                        put("key", m.key)
                        put("value", m.value)
                    })
                }
            })
            put("customTags", JSONArray().apply {
                tags.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("tagType", t.tagType)
                        put("name", t.name)
                    })
                }
            })
        }

        BackupExportResult.Success(
            jsonContent = root.toString(2),
            walletCount = wallets.size,
            transactionCount = transactions.size
        )
    } catch (e: Exception) {
        BackupExportResult.Error("Backup export fail ho gaya: ${e.message ?: "Unknown error"}")
    }

    fun inspectBackup(rawJson: String): BackupInspectResult = try {
        val parsed = parseBackup(rawJson)
        BackupInspectResult.Valid(
            BackupPreview(
                exportedAtMillis = parsed.exportedAtMillis,
                walletCount = parsed.wallets.size,
                transactionCount = parsed.transactions.size,
                customTagCount = parsed.customTags.size
            )
        )
    } catch (e: IllegalArgumentException) {
        BackupInspectResult.Invalid(e.message ?: "Invalid backup file")
    } catch (_: Exception) {
        BackupInspectResult.Invalid("Ye valid NoX JSON backup file nahi hai")
    }

    suspend fun restoreBackup(rawJson: String): BackupRestoreResult = try {
        val parsed = parseBackup(rawJson)
        val now = System.currentTimeMillis()
        database.withTransaction {
            dao.deleteAllTransactions()
            dao.deleteAllWallets()
            dao.deleteAllMeta()
            dao.deleteAllCustomTags()

            dao.insertAllWallets(parsed.wallets)
            if (parsed.transactions.isNotEmpty()) {
                dao.insertAllTransactions(parsed.transactions)
            }
            if (parsed.meta.isNotEmpty()) {
                dao.insertAllMeta(parsed.meta)
            }
            if (parsed.customTags.isNotEmpty()) {
                dao.insertAllCustomTags(parsed.customTags)
            }
            dao.recalculateAllWalletBalances(now)
        }
        BackupRestoreResult.Success(
            walletCount = parsed.wallets.size,
            transactionCount = parsed.transactions.size
        )
    } catch (e: IllegalArgumentException) {
        BackupRestoreResult.Error(e.message ?: "Backup validation fail ho gaya")
    } catch (e: Exception) {
        BackupRestoreResult.Error("Restore fail ho gaya (purana data safe hai): ${e.message ?: "Invalid JSON"}")
    }

    private fun parseBackup(rawJson: String): ParsedBackup {
        if (rawJson.isBlank()) throw IllegalArgumentException("Selected file khaali hai")

        val root = JSONObject(rawJson)
        if (root.optString("appId") != BACKUP_APP_ID) {
            throw IllegalArgumentException("Ye NoX Financial Record ki backup file nahi hai")
        }
        val version = root.optInt("schemaVersion", -1)
        if (version != BACKUP_SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported backup version: $version")
        }

        val walletsArr = root.optJSONArray("wallets")
            ?: throw IllegalArgumentException("Backup mein wallets data missing hai")
        if (walletsArr.length() == 0) {
            throw IllegalArgumentException("Backup mein koi wallet record nahi mila")
        }

        val wallets = buildList {
            for (i in 0 until walletsArr.length()) {
                val obj = walletsArr.getJSONObject(i)
                val key = obj.optString("walletKey").trim()
                val name = obj.optString("displayName").trim()
                if (key.isEmpty() || name.isEmpty()) {
                    throw IllegalArgumentException("Corrupt wallet entry detected")
                }
                add(
                    WalletEntity(
                        walletKey = key,
                        displayName = name,
                        openingBalancePaise = obj.optLong("openingBalancePaise", 0L),
                        balancePaise = obj.optLong("balancePaise", 0L),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        val transactions = buildList {
            for (i in 0 until txArr.length()) {
                val obj = txArr.getJSONObject(i)
                val type = obj.optString("type").trim()
                val amount = obj.optLong("amountPaise", -1L)
                if (type.isEmpty() || amount < 0L) {
                    throw IllegalArgumentException("Corrupt transaction entry detected")
                }
                add(
                    TransactionEntity(
                        id = obj.optLong("id", 0L),
                        type = type,
                        amountPaise = amount,
                        sourceWallet = obj.optNullableString("sourceWallet"),
                        destinationWallet = obj.optNullableString("destinationWallet"),
                        categoryOrSource = obj.optString("categoryOrSource", "Other"),
                        reason = obj.optString("reason", ""),
                        note = obj.optString("note", ""),
                        timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                        transferGroupId = obj.optNullableString("transferGroupId"),
                        status = obj.optString("status", "COMPLETED")
                    )
                )
            }
        }

        val metaArr = root.optJSONArray("appMeta") ?: JSONArray()
        val meta = buildList {
            for (i in 0 until metaArr.length()) {
                val obj = metaArr.getJSONObject(i)
                val key = obj.optString("key").trim()
                if (key.isNotEmpty()) {
                    add(AppMetaEntity(key = key, value = obj.optString("value", "")))
                }
            }
        }

        val tagsArr = root.optJSONArray("customTags") ?: JSONArray()
        val tags = buildList {
            for (i in 0 until tagsArr.length()) {
                val obj = tagsArr.getJSONObject(i)
                val tagType = obj.optString("tagType").trim()
                val name = obj.optString("name").trim()
                if (tagType.isNotEmpty() && name.isNotEmpty()) {
                    add(
                        CustomTagEntity(
                            id = obj.optLong("id", 0L),
                            tagType = tagType,
                            name = name
                        )
                    )
                }
            }
        }

        return ParsedBackup(
            exportedAtMillis = root.optLong("exportedAtMillis", 0L),
            wallets = wallets,
            transactions = transactions,
            meta = meta,
            customTags = tags
        )
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).ifBlank { null }

    companion object {
        private const val BACKUP_APP_ID = "NoX-Financial-Record"
        private const val BACKUP_SCHEMA_VERSION = 1
    }
}
