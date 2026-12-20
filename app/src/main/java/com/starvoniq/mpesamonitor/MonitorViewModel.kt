package com.starvoniq.mpesamonitor

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.starvoniq.mpesamonitor.data.MonitorDatabase
import com.starvoniq.mpesamonitor.data.MonitoredSender
import com.starvoniq.mpesamonitor.data.SmsMonitorPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MonitorViewModel(app: Application) : AndroidViewModel(app) {
 private val dao = MonitorDatabase.getInstance(app).transactionDao()
 private val prefs = SmsMonitorPreferences(app)
 val transactions = dao.observeTransactions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
 val count = dao.observeCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
 val totalMinor = dao.observeTotalMinor().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
 val issues = dao.observeIssues().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
 private val _sender = MutableStateFlow(prefs.getSender())
 val sender: StateFlow<MonitoredSender?> = _sender
 private val _permission = MutableStateFlow(false)
 val permission: StateFlow<Boolean> = _permission
 fun setSender(name: String, number: String) { if (number.isNotBlank()) { val s=MonitoredSender(name,number); prefs.saveSender(s); _sender.value=s } }
 fun refreshPermission() { _permission.value = ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED }
}
