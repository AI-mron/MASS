package com.starvoniq.mpesamonitor

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.starvoniq.mpesamonitor.data.CashEntryEntity
import com.starvoniq.mpesamonitor.data.MonitorDatabase
import com.starvoniq.mpesamonitor.data.MonitoredSender
import com.starvoniq.mpesamonitor.data.SmsMonitorPreferences
import com.starvoniq.mpesamonitor.data.TripEntity
import com.starvoniq.mpesamonitor.data.VehicleSettings
import com.starvoniq.mpesamonitor.data.VehicleSettingsPreferences
import com.starvoniq.mpesamonitor.sms.SmsInboxSync
import com.starvoniq.mpesamonitor.sms.SmsSyncResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MonitorViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = MonitorDatabase.getInstance(app).transactionDao()
    private val prefs = SmsMonitorPreferences(app)
    private val vehiclePrefs = VehicleSettingsPreferences(app)

    val transactions = dao.observeTransactions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val count = dao.observeCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val totalMinor = dao.observeTotalMinor().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
    val issues = dao.observeIssues().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trips = dao.observeTrips().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activeTrip = dao.observeActiveTrip().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val cashEntries = dao.observeAllCashEntries().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _sender = MutableStateFlow(prefs.getSender())
    val sender: StateFlow<MonitoredSender?> = _sender
    private val _permission = MutableStateFlow(false)
    val permission: StateFlow<Boolean> = _permission
    private val _readPermission = MutableStateFlow(false)
    val readPermission: StateFlow<Boolean> = _readPermission
    private val _settings = MutableStateFlow(vehiclePrefs.get())
    val settings: StateFlow<VehicleSettings> = _settings
    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing
    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage

    fun setSender(name: String, number: String) {
        if (number.isNotBlank()) {
            val selected = MonitoredSender(name, number)
            prefs.saveSender(selected)
            _sender.value = selected
        }
    }

    fun refreshPermission() {
        val context = getApplication<Application>()
        _permission.value = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        _readPermission.value = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
    }

    fun saveSettings(settings: VehicleSettings) {
        vehiclePrefs.save(settings)
        _settings.value = vehiclePrefs.get()
    }

    fun startTrip() {
        viewModelScope.launch {
            if (dao.getActiveTrip() == null) {
                val current = _settings.value
                val label = listOf(current.vehicleName, current.registration).filter { it.isNotBlank() }.joinToString(" · ")
                dao.insertTrip(TripEntity(
                    startedAtMillis = System.currentTimeMillis(),
                    fareMinor = current.fareMinor,
                    vehicleCapacity = current.capacity,
                    vehicleLabel = label
                ))
                syncInbox()
            }
        }
    }

    fun addCash(passengers: Int, amountMinor: Long, note: String) {
        viewModelScope.launch {
            val trip = dao.getActiveTrip() ?: return@launch
            if (passengers > 0 && amountMinor >= 0L) {
                dao.insertCashEntry(CashEntryEntity(tripId = trip.id, passengerCount = passengers, amountMinor = amountMinor, createdAtMillis = System.currentTimeMillis(), note = note.trim()))
            }
        }
    }

    fun closeTrip(actualPassengers: Int, reason: String?) {
        viewModelScope.launch {
            // Wait for any periodic/manual sync to finish, then perform a final pass before closing.
            while (_syncing.value) delay(100)
            _syncing.value = true
            try {
                if (_readPermission.value) {
                    val result = SmsInboxSync(getApplication()).sync()
                    if (!result.permissionMissing) {
                        _syncMessage.value = "Final check: added ${result.imported} new payment(s) before trip closure."
                    }
                }
                val trip = dao.getActiveTrip() ?: return@launch
                dao.closeTrip(trip.id, System.currentTimeMillis(), actualPassengers.coerceAtLeast(0), reason?.trim()?.takeIf { it.isNotBlank() })
            } finally {
                _syncing.value = false
            }
        }
    }

    fun adjustPayment(reference: String, passengers: Int) {
        viewModelScope.launch {
            val transaction = dao.findTransaction(reference) ?: return@launch
            val fare = transaction.fareMinor
            val expected = passengers.toLong().coerceAtLeast(0L) * fare
            val status = when {
                passengers <= 0 || fare <= 0L -> "UNDERPAID"
                transaction.amountMinor < expected -> "UNDERPAID"
                transaction.amountMinor == expected -> "EXACT"
                transaction.amountMinor % fare != 0L -> "PARTIAL"
                else -> "OVERPAID"
            }
            dao.adjustTransaction(reference, passengers.coerceAtLeast(0), status)
        }
    }

    fun syncInbox() {
        if (_syncing.value) return
        _syncing.value = true
        viewModelScope.launch {
            try {
                val result: SmsSyncResult = SmsInboxSync(getApplication()).sync()
                _syncMessage.value = when {
                    result.permissionMissing -> "Allow SMS reading to recover messages from the inbox."
                    result.scanned == 0 -> "No matching M-Pesa messages found since this trip started."
                    else -> buildString {
                        append("Checked ${result.scanned} message(s): ")
                        append("${result.imported} new payment(s) added")
                        if (result.linkedExisting > 0) append(", ${result.linkedExisting} previously saved payment(s) linked to this trip")
                        if (result.alreadyLinked > 0) append(", ${result.alreadyLinked} already linked")
                        if (result.parseFailures > 0) append(", ${result.parseFailures} could not be parsed (see Messages needing review)")
                        append(".")
                    }
                }
            } catch (e: Exception) {
                _syncMessage.value = "Could not sync SMS messages: ${e.message ?: "unknown error"}"
            } finally {
                _syncing.value = false
            }
        }
    }

    fun clearSyncMessage() { _syncMessage.value = null }
}
