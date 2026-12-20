package com.starvoniq.mpesamonitor.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null,
    val actualPassengerCount: Int? = null,
    val unresolvedReason: String? = null,
    @ColumnInfo(defaultValue = "10000") val fareMinor: Long = 10_000L,
    @ColumnInfo(defaultValue = "14") val vehicleCapacity: Int = 14,
    @ColumnInfo(defaultValue = "''") val vehicleLabel: String = ""
)
