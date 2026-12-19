package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [BankAccountEntity::class, QrHistoryEntity::class, CachedBankEntity::class],
    version = 2,
    exportSchema = false
)
abstract class QrNhanhDatabase : RoomDatabase() {
    abstract fun bankAccountDao(): BankAccountDao
    abstract fun qrHistoryDao(): QrHistoryDao
    abstract fun cachedBankDao(): CachedBankDao

    companion object {
        @Volatile
        private var instance: QrNhanhDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE bank_accounts ADD COLUMN bankLogoUrl TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE qr_history ADD COLUMN bankLogoUrl TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cached_banks (
                        bin TEXT NOT NULL PRIMARY KEY,
                        code TEXT NOT NULL,
                        shortName TEXT NOT NULL,
                        fullName TEXT NOT NULL,
                        logoUrl TEXT NOT NULL,
                        transferSupported INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): QrNhanhDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QrNhanhDatabase::class.java,
                    "qr_nhanh_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
