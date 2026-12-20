package com.starvoniq.mpesamonitor.data
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null,
    val actualPassengerCount: Int? = null,
    val unresolvedReason: String? = null,
    val fareMinor: Long = 10_000L,
    val vehicleCapacity: Int = 14,
    val vehicleLabel: String = ""
)
