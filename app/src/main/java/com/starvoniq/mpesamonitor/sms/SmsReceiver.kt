package com.starvoniq.mpesamonitor.sms
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.starvoniq.mpesamonitor.data.SmsMonitorPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isNullOrEmpty()) return
        val origin = parts.firstOrNull()?.originatingAddress.orEmpty()
        val sender = SmsMonitorPreferences(context).getSender() ?: return
        if (!PhoneNumberMatcher.matches(sender.number, origin)) return
        val body = parts.joinToString("") { it.messageBody.orEmpty() }
        if (body.isBlank()) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                PaymentIngestion(context).ingest(origin, body, System.currentTimeMillis())
            } catch (error: Exception) {
                Log.e("MpesSmsReceiver", "SMS processing failed", error)
            } finally {
                pending.finish()
            }
        }
    }
}
