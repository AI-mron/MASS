package com.starvoniq.mpesamonitor.data
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities=[TransactionEntity::class, SmsIssueEntity::class], version=1, exportSchema=false)
abstract class MonitorDatabase : RoomDatabase() {
 abstract fun transactionDao(): TransactionDao
 companion object {
  @Volatile private var INSTANCE: MonitorDatabase? = null
  fun getInstance(context: Context): MonitorDatabase = INSTANCE ?: synchronized(this) {
   INSTANCE ?: Room.databaseBuilder(context.applicationContext, MonitorDatabase::class.java, "mpesa_monitor.db")
    .build().also { INSTANCE = it }
  }
 }
}
