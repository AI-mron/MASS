package com.starvoniq.mpesamonitor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
   val cols = arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER)
   contentResolver.query(uri, cols, null, null, null)?.use { c: Cursor ->
    if (c.moveToFirst()) {
     val ni = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
     val pi = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
     if (ni >= 0 && pi >= 0) vm.setSender(c.getString(ni).orEmpty(), c.getString(pi).orEmpty())
    }
   }
   vm.refreshPermission()
  }
 }
 private val permissionRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshPermission() }

 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  vm.refreshPermission()
  setContent {
   MPesaMonitorTheme {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
     MonitorHomeScreen(vm, onChooseSender = {
      contactPicker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
     }, onRequestPermission = {
      if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED) vm.refreshPermission()
      else permissionRequest.launch(Manifest.permission.RECEIVE_SMS)
     })
    }
   }
  }
 }
 override fun onResume() { super.onResume(); vm.refreshPermission() }
}
