package com.nox.financialrecord.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey
    val walletKey: String,
    val displayName: String,
    val openingBalancePaise: Long = 0L,
    val balancePaise: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestampMillis"]),
        Index(value = ["sourceWallet"]),
        Index(value = ["destinationWallet"]),
        Index(value = ["transferGroupId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val type: String,
    val amountPaise: Long,
    val sourceWallet: String? = null,
    val destinationWallet: String? = null,
    val categoryOrSource: String,
    val reason: String,
    val note: String = "",
    val timestampMillis: Long,
    val transferGroupId: String? = null,
    val status: String = "COMPLETED"
)

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey
    val key: String,
    val value: String
)

@Entity(
    tableName = "custom_tags",
    indices = [Index(value = ["tagType", "name"], unique = true)]
)
data class CustomTagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val tagType: String,
    val name: String
)

object MetaKeys {
    const val OPENING_SETUP_DONE = "opening_setup_done"
    const val CURRENCY_SYMBOL = "currency_symbol"
    const val MONTHLY_BUDGET_PAISE = "monthly_budget_paise"
    const val SAVINGS_GOAL_PAISE = "savings_goal_paise"
    const val LOW_BALANCE_WARNING_PAISE = "low_balance_warning_paise"
}

object TagTypes {
    const val INCOME_SOURCE = "INCOME_SOURCE"
    const val SPEND_CATEGORY = "SPEND_CATEGORY"
}
