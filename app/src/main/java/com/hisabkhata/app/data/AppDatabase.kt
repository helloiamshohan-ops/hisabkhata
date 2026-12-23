package com.hisabkhata.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Schema v1. Future schema changes MUST add explicit Migrations here;
 * destructive fallback is intentionally NOT enabled so financial data
 * is never silently wiped on upgrade.
 */
@Database(
    entities = [
        Shop::class, Person::class, Category::class,
        LedgerTransaction::class, TransactionItem::class,
        Reminder::class, AuditLog::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shopDao(): ShopDao
    abstract fun personDao(): PersonDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun reminderDao(): ReminderDao
    abstract fun auditDao(): AuditDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hisabkhata.db"
                ).build().also { instance = it }
            }
    }
}
