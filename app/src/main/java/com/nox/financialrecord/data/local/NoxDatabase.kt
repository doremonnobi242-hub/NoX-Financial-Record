package com.nox.financialrecord.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WalletEntity::class,
        TransactionEntity::class,
        AppMetaEntity::class,
        CustomTagEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NoxDatabase : RoomDatabase() {

    abstract fun noxDao(): NoxDao

    companion object {
        private const val DATABASE_NAME = "nox_financial_record.db"

        @Volatile
        private var INSTANCE: NoxDatabase? = null

        fun getInstance(context: Context): NoxDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NoxDatabase::class.java,
                    DATABASE_NAME
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
