package com.starvoniq.mpesamonitor.data
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
 @Query("SELECT * FROM transactions ORDER BY transactionDateTimeMillis DESC, receivedAtMillis DESC")
 fun observeTransactions(): Flow<List<TransactionEntity>>
 @Query("SELECT COUNT(*) FROM transactions")
 fun observeCount(): Flow<Int>
 @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM transactions")
 fun observeTotalMinor(): Flow<Long>
 @Query("SELECT * FROM sms_issues ORDER BY receivedAtMillis DESC")
 fun observeIssues(): Flow<List<SmsIssueEntity>>
 @Insert(onConflict = OnConflictStrategy.IGNORE)
 suspend fun insertTransaction(item: TransactionEntity): Long
 @Insert
 suspend fun insertIssue(item: SmsIssueEntity): Long
}
