package com.starvoniq.mpesamonitor.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.starvoniq.mpesamonitor.data.MonitorDatabase
import com.starvoniq.mpesamonitor.data.SmsIssueEntity
import com.starvoniq.mpesamonitor.data.SmsMonitorPreferences
import com.starvoniq.mpesamonitor.data.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsReceiver:BroadcastReceiver() {
 override fun onReceive(context:Context,intent:Intent) {
  if(intent.action!=Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
  val parts=Telephony.Sms.Intents.getMessagesFromIntent(intent)
  if(parts.isNullOrEmpty()) return
  val origin=parts.firstOrNull()?.originatingAddress.orEmpty()
  val selected=SmsMonitorPreferences(context).getSender() ?: return
  if(!PhoneNumberMatcher.matches(selected.number,origin)) return
  val body=parts.joinToString("") { it.messageBody.orEmpty() }
  if(body.isBlank()) return
  val pending=goAsync()
  CoroutineScope(SupervisorJob()+Dispatchers.IO).launch {
   try {
    val dao=MonitorDatabase.getInstance(context).transactionDao()
    when(val parsed=MpesSmsParser.parse(body)) {
     is SmsParseResult.Success -> {
      val p=parsed.transaction
      dao.insertTransaction(TransactionEntity(p.reference,p.senderName,p.maskedPhone,p.amountMinor,p.transactionDateTimeMillis,origin,body,System.currentTimeMillis()))
     }
     is SmsParseResult.Failure -> dao.insertIssue(SmsIssueEntity(originatingAddress=origin,originalSms=body,reason=parsed.reason,receivedAtMillis=System.currentTimeMillis()))
    }
   } catch(e:Exception) { Log.e("MpesSmsReceiver","SMS processing failed",e) }
   finally { pending.finish() }
  }
 }
}
