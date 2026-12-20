package com.starvoniq.mpesamonitor.sms

data class FareAssessment(val passengerCount: Int, val remainderMinor: Long, val status: String)

object FarePaymentCalculator {
    fun assess(amountMinor: Long, fareMinor: Long): FareAssessment {
        require(amountMinor >= 0L) { "Amount cannot be negative." }
        require(fareMinor > 0L) { "Fare must be greater than zero." }
        val passengers = (amountMinor / fareMinor).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val remainder = amountMinor % fareMinor
        val status = when {
            passengers == 0 -> "UNDERPAID"
            remainder == 0L -> "EXACT"
            else -> "PARTIAL"
        }
        return FareAssessment(passengers, remainder, status)
    }
}
