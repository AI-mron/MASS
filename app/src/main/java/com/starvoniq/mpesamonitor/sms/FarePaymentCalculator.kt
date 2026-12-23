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

    /**
     * Allocates completed fare units across a payer's chronological SMS payments.
     * Each row receives only the additional passengers completed by that payment.
     */
    fun assessCumulative(amountsMinor: List<Long>, fareMinor: Long): List<FareAssessment> {
        require(fareMinor > 0L) { "Fare must be greater than zero." }
        var cumulative = 0L
        var allocatedPassengers = 0
        return amountsMinor.map { amount ->
            require(amount >= 0L) { "Amount cannot be negative." }
            cumulative = Math.addExact(cumulative, amount)
            val totalPassengers = (cumulative / fareMinor).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val newPassengers = (totalPassengers - allocatedPassengers).coerceAtLeast(0)
            allocatedPassengers = totalPassengers
            val remainder = cumulative % fareMinor
            val status = when {
                totalPassengers == 0 -> "UNDERPAID"
                remainder == 0L -> "EXACT"
                else -> "PARTIAL"
            }
            FareAssessment(newPassengers, remainder, status)
        }
    }
}
