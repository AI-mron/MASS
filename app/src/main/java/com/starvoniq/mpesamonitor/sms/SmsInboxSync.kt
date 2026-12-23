package com.starvoniq.mpesamonitor.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.starvoniq.mpesamonitor.data.MonitorDatabase
import com.starvoniq.mpesamonitor.data.SmsMonitorPreferences

data class SmsSyncResult(
    val scanned: Int,
    val imported: Int,
    val linkedExisting: Int = 0,
    val alreadyLinked: Int = 0,
    val parseFailures: Int = 0,
    val permissionMissing: Boolean = false
)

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
        var linkedExisting = 0
        var alreadyLinked = 0
        var parseFailures = 0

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
                if (!MpesSmsParser.isReceivedMoneyMessage(body)) continue

                scanned++
                when (val parsed = MpesSmsParser.parse(body)) {
                    is SmsParseResult.Failure -> parseFailures++
                    is SmsParseResult.Success -> {
                        // Use the inbox receipt timestamp as the trip boundary. The
                        // timestamp embedded in the receipt may be old or differently
                        // formatted, and must not prevent a newly received SMS being linked.
                        if (receivedAt < trip.startedAtMillis) continue

                        val existing = dao.findTransaction(parsed.transaction.reference)
                        when {
                            existing == null -> {
                                if (ingestion.ingest(address, body, receivedAt)) imported++
                            }
                            existing.tripId == null && existing.receivedAtMillis >= trip.startedAtMillis -> {
                                val assessment = FarePaymentCalculator.assess(parsed.transaction.amountMinor, trip.fareMinor)
                                dao.assignTransactionToTrip(
                                    reference = parsed.transaction.reference,
                                    tripId = trip.id,
                                    passengers = assessment.passengerCount,
                                    status = assessment.status,
                                    fareMinor = trip.fareMinor
                                )
                                // Verify the row was actually linked before reporting it.
                                if (dao.findTransaction(parsed.transaction.reference)?.tripId == trip.id) linkedExisting++
                            }
                            existing.tripId == trip.id -> alreadyLinked++
                            else -> alreadyLinked++
                        }
                    }
                }
            }
        }

        return SmsSyncResult(
            scanned = scanned,
            imported = imported,
            linkedExisting = linkedExisting,
            alreadyLinked = alreadyLinked,
            parseFailures = parseFailures
        )
    }
}
