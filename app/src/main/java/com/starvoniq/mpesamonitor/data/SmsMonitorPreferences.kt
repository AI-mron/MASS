package com.starvoniq.mpesamonitor.data
import android.content.Context

class SmsMonitorPreferences(context: Context) {
 private val prefs = context.getSharedPreferences("mpesa_monitor_settings", Context.MODE_PRIVATE)
 fun getSender(): MonitoredSender? {
  val number = prefs.getString("sender_number", null)?.takeIf { it.isNotBlank() } ?: return null
  return MonitoredSender(prefs.getString("sender_name", "").orEmpty(), number)
 }
 fun saveSender(sender: MonitoredSender) {
  prefs.edit().putString("sender_name", sender.name).putString("sender_number", sender.number).apply()
 }
}
