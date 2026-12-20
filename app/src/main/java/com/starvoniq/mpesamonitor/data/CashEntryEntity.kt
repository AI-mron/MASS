package com.starvoniq.mpesamonitor.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cash_entries")
data class CashEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val passengerCount: Int,
    val amountMinor: Long,
    val createdAtMillis: Long,
    @ColumnInfo(defaultValue = "''") val note: String = ""
)
