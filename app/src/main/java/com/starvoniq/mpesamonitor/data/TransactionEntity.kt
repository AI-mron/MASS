package com.starvoniq.mpesamonitor.data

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
    val passengerCount: Int = 0,
    val paymentStatus: String = "UNASSIGNED",
    val manuallyAdjusted: Boolean = false,
    val fareMinor: Long = 0L
)
