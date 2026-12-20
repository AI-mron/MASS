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

    @Test fun amountBelowOneFareIsUnderpaid() {
        val result = FarePaymentCalculator.assess(5_000L, 10_000L)
        assertEquals(0, result.passengerCount)
        assertEquals(5_000L, result.remainderMinor)
        assertEquals("UNDERPAID", result.status)
    }
}
