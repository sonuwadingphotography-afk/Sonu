package com.example

import com.example.data.FirebasePhoneAuthManager
import com.example.data.PhoneAuthErrorType
import com.example.data.PhoneAuthValidator
import com.example.model.AdminConfig
import com.example.model.BookingRecord
import com.example.model.BookingStatus
import com.example.model.StudioCatalog
import com.example.util.formatInr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingFlowUnitTest {

    @Test
    fun adminAuthorization_requiresVerifiedMatchingGoogleEmailOnly() {
        assertTrue(AdminConfig.isAuthorizedAdmin("sonuwadingphotography@gmail.com", true, true))
        assertTrue(AdminConfig.isAuthorizedAdmin("  SONUWADINGPHOTOGRAPHY@GMAIL.COM ", true, true))
        assertFalse(AdminConfig.isAuthorizedAdmin("sonuwadingphotography@gmail.com", false, true))
        assertFalse(AdminConfig.isAuthorizedAdmin("sonuwadingphotography@gmail.com", true, false))
        assertFalse(AdminConfig.isAuthorizedAdmin("customer@gmail.com", true, true))
        assertFalse(AdminConfig.isAuthorizedAdmin(null, true, true))
    }

    @Test
    fun phoneAuthValidator_acceptsValidTenDigitIndianMobileNumbers() {
        assertTrue(PhoneAuthValidator.isValidIndianMobile("9876543210"))
        assertTrue(PhoneAuthValidator.isValidIndianMobile("7874685075"))
        assertTrue(PhoneAuthValidator.isValidIndianMobile("6000000000"))
        assertEquals("+917874685075", PhoneAuthValidator.toE164India("7874685075"))
        assertEquals("+91 78746 85075", PhoneAuthValidator.formatIndianDisplay("7874685075"))
    }

    @Test
    fun phoneAuthValidator_rejectsInvalidIndianMobileNumbers() {
        assertFalse(PhoneAuthValidator.isValidIndianMobile(""))
        assertFalse(PhoneAuthValidator.isValidIndianMobile("1234567890")) // must start with 6-9
        assertFalse(PhoneAuthValidator.isValidIndianMobile("5876543210"))
        assertFalse(PhoneAuthValidator.isValidIndianMobile("987654321"))  // 9 digits
        assertFalse(PhoneAuthValidator.isValidIndianMobile("98765432101")) // 11 digits
        assertFalse(PhoneAuthValidator.isValidIndianMobile("98765abcde"))
        assertEquals("9876543210", PhoneAuthValidator.sanitizeDigits("+91 98765-43210".removePrefix("+91")))
    }

    @Test
    fun phoneAuthValidator_validatesSixDigitOtp() {
        assertTrue(PhoneAuthValidator.isValidOtp("123456"))
        assertTrue(PhoneAuthValidator.isValidOtp("000000"))
        assertFalse(PhoneAuthValidator.isValidOtp("12345"))
        assertFalse(PhoneAuthValidator.isValidOtp("1234567"))
        assertFalse(PhoneAuthValidator.isValidOtp("12a456"))
    }

    @Test
    fun phoneAuthErrorMapper_mapsProviderAndAppVerificationFailures() {
        assertEquals(
            PhoneAuthErrorType.PROVIDER_NOT_ENABLED,
            FirebasePhoneAuthManager.mapException(RuntimeException("OPERATION_NOT_ALLOWED"))
        )
        assertEquals(
            PhoneAuthErrorType.APP_VERIFICATION_FAILED,
            FirebasePhoneAuthManager.mapException(RuntimeException("PLAY_INTEGRITY check failed"))
        )
        assertEquals(
            PhoneAuthErrorType.NETWORK_ERROR,
            FirebasePhoneAuthManager.mapException(RuntimeException("A network error occurred"))
        )
    }

    @Test
    fun bookingRecord_computesRemainingBalanceSafely() {
        val booking = BookingRecord(
            id = "b1",
            userId = "u1",
            customerName = "Aarav Patel",
            phoneNumber = "+919876543210",
            eventType = "Wedding",
            packageName = "Royal Wedding",
            totalAmount = 65_000L,
            advancePayment = 20_000L,
            remainingBalance = 45_000L,
            status = BookingStatus.CONFIRMED.name,
        )

        assertEquals(45_000L, booking.computedRemaining)
        assertEquals(BookingStatus.CONFIRMED, booking.parsedStatus)
    }

    @Test
    fun bookingRecord_clampsOverpaymentAtZeroAndDefaultsInvalidStatus() {
        val booking = BookingRecord(
            totalAmount = 20_000L,
            advancePayment = 25_000L,
            status = "UNKNOWN_STATUS",
        )

        assertEquals(0L, booking.computedRemaining)
        assertEquals(BookingStatus.PENDING, booking.parsedStatus)
    }

    @Test
    fun studioCatalog_packagesHaveNonNegativePrices() {
        assertTrue(StudioCatalog.packages.isNotEmpty())
        assertTrue(StudioCatalog.packages.all { it.priceInr >= 0L })
    }

    @Test
    fun formatInr_formatsIndianCurrencyWithRupeeSymbol() {
        val formatted = formatInr(45_000L)
        assertTrue(formatted.startsWith("₹"))
        assertTrue(formatted.contains("45,000"))
    }
}
