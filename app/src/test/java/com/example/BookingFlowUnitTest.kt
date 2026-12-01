package com.example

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
    fun adminAuthorization_requiresVerifiedMatchingEmail() {
        assertTrue(AdminConfig.isAuthorizedAdmin("sonuwadingphotography@gmail.com", true))
        assertTrue(AdminConfig.isAuthorizedAdmin("  SONUWADINGPHOTOGRAPHY@GMAIL.COM ", true))
        assertFalse(AdminConfig.isAuthorizedAdmin("sonuwadingphotography@gmail.com", false))
        assertFalse(AdminConfig.isAuthorizedAdmin("customer@gmail.com", true))
        assertFalse(AdminConfig.isAuthorizedAdmin(null, true))
    }

    @Test
    fun bookingRecord_computesRemainingBalanceSafely() {
        val booking = BookingRecord(
            id = "b1",
            userId = "u1",
            customerName = "Aarav Patel",
            phoneNumber = "9876543210",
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
