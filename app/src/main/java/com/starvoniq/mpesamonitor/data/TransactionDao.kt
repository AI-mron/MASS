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
    @Query("SELECT * FROM trips ORDER BY startedAtMillis DESC")
    fun observeTrips(): Flow<List<TripEntity>>
    @Query("SELECT * FROM trips WHERE endedAtMillis IS NULL ORDER BY startedAtMillis DESC LIMIT 1")
    fun observeActiveTrip(): Flow<TripEntity?>
    @Query("SELECT * FROM trips WHERE endedAtMillis IS NULL ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun getActiveTrip(): TripEntity?
    @Query("SELECT * FROM transactions WHERE reference = :reference LIMIT 1")
    suspend fun findTransaction(reference: String): TransactionEntity?
    @Query("SELECT * FROM transactions WHERE tripId = :tripId AND maskedPhone = :maskedPhone ORDER BY receivedAtMillis ASC, transactionDateTimeMillis ASC, reference ASC")
    suspend fun getPayerTripTransactions(tripId: Long, maskedPhone: String): List<TransactionEntity>
    @Query("UPDATE transactions SET passengerCount = :passengers, paymentStatus = :status WHERE reference = :reference")
    suspend fun updateCumulativePaymentAssessment(reference: String, passengers: Int, status: String)
    @Query("SELECT * FROM cash_entries ORDER BY createdAtMillis DESC")
    fun observeAllCashEntries(): Flow<List<CashEntryEntity>>
    @Query("SELECT * FROM cash_entries WHERE tripId = :tripId")
    suspend fun getTripCashEntries(tripId: Long): List<CashEntryEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransaction(item: TransactionEntity): Long
    @Insert
    suspend fun insertIssue(item: SmsIssueEntity): Long
    @Insert
    suspend fun insertTrip(item: TripEntity): Long
    @Insert
    suspend fun insertCashEntry(item: CashEntryEntity): Long
    @Query("UPDATE trips SET endedAtMillis = :endedAt, actualPassengerCount = :actualPassengers, unresolvedReason = :reason WHERE id = :tripId")
    suspend fun closeTrip(tripId: Long, endedAt: Long, actualPassengers: Int, reason: String?)
    @Query("UPDATE transactions SET tripId = :tripId, passengerCount = :passengers, paymentStatus = :status, fareMinor = :fareMinor WHERE reference = :reference AND tripId IS NULL")
    suspend fun assignTransactionToTrip(reference: String, tripId: Long, passengers: Int, status: String, fareMinor: Long)

    @Query("UPDATE transactions SET isConfirmed = 1 WHERE reference = :reference")
    suspend fun confirmTransaction(reference: String)
}
