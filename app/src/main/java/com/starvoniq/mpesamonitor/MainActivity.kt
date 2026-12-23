package com.starvoniq.mpesamonitor

import android.Manifest
import android.os.Bundle
import android.provider.Telephony
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.starvoniq.mpesamonitor.ui.MonitorHomeScreen
import com.starvoniq.mpesamonitor.ui.theme.MPesaMonitorTheme

class MainActivity : ComponentActivity() {
    private val vm: MonitorViewModel by viewModels()


    private val permissionRequest = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.refreshPermission()
        if (vm.readPermission.value) vm.syncInbox()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vm.refreshPermission()
        setContent {
            MPesaMonitorTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MonitorHomeScreen(
                        vm = vm,
                        onChooseSender = { chooseMpesaSender() },
                        onRequestPermission = { permissionRequest.launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)) }
                    )
                }
            }
        }
    }


    private fun chooseMpesaSender() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Enable SMS access first to find MPESA.", Toast.LENGTH_SHORT).show()
            permissionRequest.launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS))
            return
        }

        val senders = linkedSetOf<String>()
        contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.ADDRESS),
            null,
            null,
            null
        )?.use { cursor ->
            val addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            if (addressIndex >= 0) {
                while (cursor.moveToNext()) {
                    cursor.getString(addressIndex)?.trim()?.takeIf { it.isNotEmpty() }?.let(senders::add)
                }
            }
        }

        val mpesaSender = senders.firstOrNull { it.equals("MPESA", ignoreCase = true) }
        if (mpesaSender == null) {
            Toast.makeText(this, "No MPESA messages found in your SMS inbox.", Toast.LENGTH_LONG).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Select SMS sender")
            .setItems(arrayOf(mpesaSender)) { _, which ->
                if (which == 0) {
                    vm.setSender(mpesaSender, mpesaSender)
                    vm.syncInbox()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        vm.refreshPermission()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED) vm.syncInbox()
    }
}
