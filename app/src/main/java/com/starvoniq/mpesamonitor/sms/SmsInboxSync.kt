package com.starvoniq.mpesamonitor.sms
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.starvoniq.mpesamonitor.data.MonitorDatabase
import com.starvoniq.mpesamonitor.data.SmsMonitorPreferences

data class SmsSyncResult(val scanned: Int, val imported: Int, val permissionMissing: Boolean = false)

class SmsInboxSync(private val context: Context) {
    suspend fun sync(): SmsSyncResult {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            return SmsSyncResult(0, 0, permissionMissing = true)
        }
        val dao = MonitorDatabase.getInstance(context).transactionDao()
        val trip = dao.getActiveTrip() ?: return SmsSyncResult(0, 0)
        val sender = SmsMonitorPreferences(context).getSender() ?: return SmsSyncResult(0, 0)
        val ingestion = PaymentIngestion(context)
        var scanned = 0
        var imported = 0
        val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            "${Telephony.Sms.DATE} >= ?",
            arrayOf(trip.startedAtMillis.toString()),
            "${Telephony.Sms.DATE} ASC"
        )?.use { cursor ->
            val addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIndex = cursor.getColumnIndex(Telephony.Sms.DATE)
            if (addressIndex < 0 || bodyIndex < 0 || dateIndex < 0) return@use
            while (cursor.moveToNext()) {
                val address = cursor.getString(addressIndex).orEmpty()
                val body = cursor.getString(bodyIndex).orEmpty()
                val receivedAt = cursor.getLong(dateIndex)
                if (!PhoneNumberMatcher.matches(sender.number, address)) continue
                scanned++
                val parsed = MpesSmsParser.parse(body)
                if (parsed !is SmsParseResult.Success || parsed.transaction.transactionDateTimeMillis < trip.startedAtMillis) continue
                val payment = parsed.transaction
                val existing = dao.findTransaction(payment.reference)
                if (existing == null) {
                    if (ingestion.ingest(address, body, receivedAt)) imported++
                } else if (existing.tripId == null) {
                    val assessment = FarePaymentCalculator.assess(payment.amountMinor, trip.fareMinor)
                    dao.assignTransactionToTrip(
                        reference = payment.reference,
                        tripId = trip.id,
                        passengers = assessment.passengerCount,
                        status = assessment.status,
                        fareMinor = trip.fareMinor
                    )
                    imported++
                }
            }
        }
        return SmsSyncResult(scanned, imported)
    }
}
