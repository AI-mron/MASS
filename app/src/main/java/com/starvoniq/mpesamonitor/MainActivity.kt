package com.starvoniq.mpesamonitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.starvoniq.mpesamonitor.ui.MonitorHomeScreen
import com.starvoniq.mpesamonitor.ui.theme.MPesaMonitorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MPesaMonitorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MonitorHomeScreen()
                }
            }
        }
    }
}
