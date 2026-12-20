package com.starvoniq.mpesamonitor

import android.Manifest
import android.content.Intent
import android.database.Cursor
import android.os.Bundle
import android.provider.ContactsContract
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

    private val contactPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri = result.data?.data ?: return@registerForActivityResult
            val columns = arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER)
            contentResolver.query(uri, columns, null, null, null)?.use { cursor: Cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val phoneIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    if (nameIndex >= 0 && phoneIndex >= 0) vm.setSender(cursor.getString(nameIndex).orEmpty(), cursor.getString(phoneIndex).orEmpty())
                }
            }
            vm.refreshPermission()
        }
    }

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
                        onChooseSender = { contactPicker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)) },
                        onRequestPermission = { permissionRequest.launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshPermission()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED) vm.syncInbox()
    }
}
