package com.starvoniq.mpesamonitor.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val reference: String,
    val senderName: String,
    val maskedPhone: String,
    val amountMinor: Long,
    val transactionDateTimeMillis: Long,
    val originatingAddress: String,
    val originalSms: String,
    val receivedAtMillis: Long,
    val tripId: Long? = null,
    @ColumnInfo(defaultValue = "0") val passengerCount: Int = 0,
    @ColumnInfo(defaultValue = "'UNASSIGNED'") val paymentStatus: String = "UNASSIGNED",
    @ColumnInfo(defaultValue = "0") val manuallyAdjusted: Boolean = false,
    @ColumnInfo(defaultValue = "0") val fareMinor: Long = 0L,
    @ColumnInfo(defaultValue = "0") val isConfirmed: Boolean = false
)
