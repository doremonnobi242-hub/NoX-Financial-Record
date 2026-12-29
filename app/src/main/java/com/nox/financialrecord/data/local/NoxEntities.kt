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
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
    val isVisible: Boolean = true,
    val cardSize: String = WalletCardSizes.NORMAL,
    val isCustom: Boolean = false,
    val subtitle: String = ""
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
    val status: String = "COMPLETED",
    val receiptPath: String? = null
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

@Entity(
    tableName = "udhar_entries",
    indices = [
        Index(value = ["status"]),
        Index(value = ["createdAtMillis"]),
        Index(value = ["personName"])
    ]
)
data class UdharEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val personName: String,
    val direction: String,
    val amountPaise: Long,
    val reason: String,
    val note: String = "",
    val splitGroupId: String? = null,
    val walletKey: String? = null,
    val status: String = UdharStatuses.OPEN,
    val createdAtMillis: Long,
    val settledAtMillis: Long? = null,
    val linkedTransactionId: Long? = null
)

object WalletCardSizes {
    const val COMPACT = "COMPACT"
    const val NORMAL = "NORMAL"
    const val LARGE = "LARGE"
}

object UdharDirections {
    const val GIVEN = "GIVEN"   // Maine diya (mujhe lena hai)
    const val TAKEN = "TAKEN"   // Maine liya (mujhe dena hai)
}

object UdharStatuses {
    const val OPEN = "OPEN"
    const val SETTLED = "SETTLED"
}

object MetaKeys {
    const val OPENING_SETUP_DONE = "opening_setup_done"
    const val CURRENCY_SYMBOL = "currency_symbol"
    const val MONTHLY_BUDGET_PAISE = "monthly_budget_paise"
    const val SAVINGS_GOAL_PAISE = "savings_goal_paise"
    const val LOW_BALANCE_WARNING_PAISE = "low_balance_warning_paise"

    // v2.0 Optional Security, Widget & Home UI Controls
    const val APP_LOCK_ENABLED = "app_lock_enabled"
    const val BIOMETRIC_ENABLED = "biometric_enabled"
    const val WIDGET_DEFAULT_WALLET = "widget_default_wallet"
    const val SHOW_HERO_TOTAL_CARD = "show_hero_total_card"
    const val SHOW_QUICK_ACTIONS = "show_quick_actions"
    const val SHOW_RECENT_ACTIVITY = "show_recent_activity"
    const val HOME_SECTION_ORDER = "home_section_order"
}

object TagTypes {
    const val INCOME_SOURCE = "INCOME_SOURCE"
    const val SPEND_CATEGORY = "SPEND_CATEGORY"
}
