package com.nox.financialrecord.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WalletEntity::class,
        TransactionEntity::class,
        AppMetaEntity::class,
        CustomTagEntity::class,
        UdharEntryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class NoxDatabase : RoomDatabase() {

    abstract fun noxDao(): NoxDao

    companion object {
        private const val DATABASE_NAME = "nox_financial_record.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add wallet customization columns safely without touching existing balances
                db.execSQL("ALTER TABLE wallets ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE wallets ADD COLUMN isVisible INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE wallets ADD COLUMN cardSize TEXT NOT NULL DEFAULT 'NORMAL'")
                db.execSQL("ALTER TABLE wallets ADD COLUMN isCustom INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE wallets ADD COLUMN subtitle TEXT NOT NULL DEFAULT ''")

                // Preserve default display order and subtitles for existing v1.0 wallets
                db.execSQL(
                    "UPDATE wallets SET sortOrder = 0, subtitle = 'PIN-protected regular money' " +
                        "WHERE walletKey = 'CURRENT'"
                )
                db.execSQL(
                    "UPDATE wallets SET sortOrder = 1, subtitle = 'Personal daily tracking' " +
                        "WHERE walletKey = 'MY_BALANCE'"
                )
                db.execSQL(
                    "UPDATE wallets SET sortOrder = 2, subtitle = 'Dedicated savings vault' " +
                        "WHERE walletKey = 'SAVINGS'"
                )

                // 2. Add optional local receipt/bill path to existing transactions
                db.execSQL("ALTER TABLE transactions ADD COLUMN receiptPath TEXT")

                // 3. Create Udhar & Split table with Room-matching indices
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `udhar_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `personName` TEXT NOT NULL,
                        `direction` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `splitGroupId` TEXT,
                        `walletKey` TEXT,
                        `status` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `settledAtMillis` INTEGER,
                        `linkedTransactionId` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_udhar_entries_status` ON `udhar_entries` (`status`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_udhar_entries_createdAtMillis` ON `udhar_entries` (`createdAtMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_udhar_entries_personName` ON `udhar_entries` (`personName`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: NoxDatabase? = null

        fun getInstance(context: Context): NoxDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NoxDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
