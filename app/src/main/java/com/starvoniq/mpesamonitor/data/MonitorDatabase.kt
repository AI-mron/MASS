package com.starvoniq.mpesamonitor.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TransactionEntity::class, SmsIssueEntity::class, TripEntity::class, CashEntryEntity::class],
    version = 3,
    exportSchema = false
)
abstract class MonitorDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN tripId INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN passengerCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN paymentStatus TEXT NOT NULL DEFAULT 'UNASSIGNED'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN manuallyAdjusted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN fareMinor INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE TABLE IF NOT EXISTS trips (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, startedAtMillis INTEGER NOT NULL, endedAtMillis INTEGER, actualPassengerCount INTEGER, unresolvedReason TEXT, fareMinor INTEGER NOT NULL DEFAULT 10000, vehicleCapacity INTEGER NOT NULL DEFAULT 14, vehicleLabel TEXT NOT NULL DEFAULT '')")
                db.execSQL("CREATE TABLE IF NOT EXISTS cash_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, tripId INTEGER NOT NULL, passengerCount INTEGER NOT NULL, amountMinor INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL, note TEXT NOT NULL DEFAULT '')")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN isConfirmed INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile private var INSTANCE: MonitorDatabase? = null

        fun getInstance(context: Context): MonitorDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, MonitorDatabase::class.java, "mpesa_monitor.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also { INSTANCE = it }
        }
    }
}
