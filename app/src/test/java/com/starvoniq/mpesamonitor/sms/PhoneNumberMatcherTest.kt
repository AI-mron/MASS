package com.starvoniq.mpesamonitor.sms

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberMatcherTest {
    @Test
    fun localAndInternationalFormatsMatch() {
        assertTrue(PhoneNumberMatcher.matches("0721 234 567", "+254721234567"))
    }

    @Test
    fun differentNumbersDoNotMatch() {
        assertFalse(PhoneNumberMatcher.matches("0721234567", "0712345678"))
    }

    @Test
    fun matchesMpesaSenderIdWithoutCaseSensitivity() {
        assertTrue(PhoneNumberMatcher.matches("MPESA", "MPESA"))
        assertTrue(PhoneNumberMatcher.matches("mpesa", "MPESA"))
    }

    @Test
    fun rejectsDifferentSenderIds() {
        assertFalse(PhoneNumberMatcher.matches("MPESA", "EQUITY"))
    }
}
