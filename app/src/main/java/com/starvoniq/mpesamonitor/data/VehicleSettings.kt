package com.starvoniq.mpesamonitor.data
import android.content.Context

data class VehicleSettings(
    val vehicleName: String,
    val registration: String,
    val capacity: Int,
    val fareMinor: Long
)

class VehicleSettingsPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("vehicle_trip_settings", Context.MODE_PRIVATE)
    fun get() = VehicleSettings(
        vehicleName = prefs.getString("vehicle_name", "").orEmpty(),
        registration = prefs.getString("registration", "").orEmpty(),
        capacity = prefs.getInt("capacity", 14),
        fareMinor = prefs.getLong("fare_minor", 10_000L)
    )
    fun save(settings: VehicleSettings) {
        prefs.edit()
            .putString("vehicle_name", settings.vehicleName.trim())
            .putString("registration", settings.registration.trim())
            .putInt("capacity", settings.capacity.coerceAtLeast(1))
            .putLong("fare_minor", settings.fareMinor.coerceAtLeast(1L))
            .apply()
    }
}
