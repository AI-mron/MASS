package com.starvoniq.mpesamonitor.sms

import android.content.Context
import com.starvoniq.mpesamonitor.data.MonitorDatabase
import com.starvoniq.mpesamonitor.data.SmsIssueEntity
import com.starvoniq.mpesamonitor.data.TransactionEntity

class PaymentIngestion(context: Context) {
    private val dao = MonitorDatabase.getInstance(context.applicationContext).transactionDao()

    suspend fun ingest(origin: String, body: String, receivedAt: Long): Boolean {
        // MPESA sends unrelated alerts too. Only received-money confirmations
        // should enter the payment pipeline or the review queue.
        if (!MpesSmsParser.isReceivedMoneyMessage(body)) return false

        return when (val parsed = MpesSmsParser.parse(body)) {
            is SmsParseResult.Failure -> {
                dao.insertIssue(
                    SmsIssueEntity(
                        originatingAddress = origin,
                        originalSms = body,
                        reason = parsed.reason,
                        receivedAtMillis = receivedAt
                    )
                )
                false
            }
            is SmsParseResult.Success -> {
                val payment = parsed.transaction
                val trip = dao.getActiveTrip()

                // Trip membership is based on when the phone received the SMS,
                // not the date/time printed inside the M-Pesa confirmation.
                val belongsToTrip = trip != null && receivedAt >= trip.startedAtMillis
                val fare = if (belongsToTrip) trip!!.fareMinor else 0L
                val assessment = if (belongsToTrip) FarePaymentCalculator.assess(payment.amountMinor, fare) else null

                dao.insertTransaction(
                    TransactionEntity(
                        reference = payment.reference,
                        senderName = payment.senderName,
                        maskedPhone = payment.maskedPhone,
                        amountMinor = payment.amountMinor,
                        transactionDateTimeMillis = payment.transactionDateTimeMillis,
                        originatingAddress = origin,
                        originalSms = body,
                        receivedAtMillis = receivedAt,
                        tripId = if (belongsToTrip) trip!!.id else null,
                        passengerCount = assessment?.passengerCount ?: 0,
                        paymentStatus = assessment?.status ?: "UNASSIGNED",
                        fareMinor = fare
                    )
                ) != -1L
            }
        }
    }
}
