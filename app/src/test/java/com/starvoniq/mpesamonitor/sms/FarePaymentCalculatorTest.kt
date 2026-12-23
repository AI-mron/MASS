package com.starvoniq.mpesamonitor.sms

import org.junit.Assert.assertEquals
import org.junit.Test

class FarePaymentCalculatorTest {
    @Test fun exactSingleFareIsOnePassenger() {
        val result = FarePaymentCalculator.assess(10_000L, 10_000L)
        assertEquals(1, result.passengerCount)
        assertEquals(0L, result.remainderMinor)
        assertEquals("EXACT", result.status)
    }

    @Test fun exactMultipleFareRepresentsMultiplePassengers() {
        val result = FarePaymentCalculator.assess(20_000L, 10_000L)
        assertEquals(2, result.passengerCount)
        assertEquals("EXACT", result.status)
    }

    @Test fun amountWithRemainderKeepsFullFaresAndFlagsPartial() {
        val result = FarePaymentCalculator.assess(15_000L, 10_000L)
        assertEquals(1, result.passengerCount)
        assertEquals(5_000L, result.remainderMinor)
        assertEquals("PARTIAL", result.status)
    }

    @Test fun twoPartialPaymentsFromSamePayerCompleteOnePassenger() {
        val result = FarePaymentCalculator.assessCumulative(listOf(5_000L, 5_000L), 10_000L)
        assertEquals(listOf(0, 1), result.map { it.passengerCount })
        assertEquals(listOf("UNDERPAID", "EXACT"), result.map { it.status })
    }

    @Test fun twoFullPaymentsAllocateOnePassengerEach() {
        val result = FarePaymentCalculator.assessCumulative(listOf(10_000L, 10_000L), 10_000L)
        assertEquals(listOf(1, 1), result.map { it.passengerCount })
        assertEquals(listOf("EXACT", "EXACT"), result.map { it.status })
    }

    @Test fun partialPaymentAfterFullPaymentCanCompleteSecondPassenger() {
        val result = FarePaymentCalculator.assessCumulative(
            listOf(10_000L, 5_000L, 5_000L), 10_000L
        )
        assertEquals(listOf(1, 0, 1), result.map { it.passengerCount })
        assertEquals(0L, result.last().remainderMinor)
    }

    @Test fun remainderIsKeptAfterCompletedFareUnits() {
        val result = FarePaymentCalculator.assessCumulative(listOf(25_000L), 10_000L)
        assertEquals(2, result.single().passengerCount)
        assertEquals(5_000L, result.single().remainderMinor)
        assertEquals("PARTIAL", result.single().status)
    }

    @Test fun differentPayersCanBeCalculatedIndependently() {
        val john = FarePaymentCalculator.assessCumulative(listOf(5_000L, 5_000L), 10_000L)
        val jane = FarePaymentCalculator.assessCumulative(listOf(5_000L), 10_000L)
        assertEquals(1, john.sumOf { it.passengerCount })
        assertEquals(0, jane.sumOf { it.passengerCount })
    }

    @Test fun amountBelowOneFareIsUnderpaid() {
        val result = FarePaymentCalculator.assess(5_000L, 10_000L)
        assertEquals(0, result.passengerCount)
        assertEquals(5_000L, result.remainderMinor)
        assertEquals("UNDERPAID", result.status)
    }
}
