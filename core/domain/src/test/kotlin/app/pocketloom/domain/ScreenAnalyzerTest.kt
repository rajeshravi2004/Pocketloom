package app.pocketloom.domain

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScreenAnalyzerTest {
    private val analyzer = ScreenAnalyzer()
    private val day = LocalDate.of(2026, 12, 10)

    private fun ScreenAnalysis.values(type: InsightType) = insights.filter { it.type == type }.map { it.value }

    @Test
    fun trainTicketIsTravelWithPnrAndDate() {
        val result =
            analyzer.analyze(
                """
                10:42 ▾ 85%
                IRCTC e-Ticket
                PNR No: 4512398765
                Train: 12635 Vaigai Express
                Journey Date: 20-12-2026  Departure 13:40
                Coach S4, Berth 23
                Passenger: R Kumar
                """.trimIndent(),
                capturedOn = day,
            )
        assertEquals(Topic.TRAVEL, result.primary)
        assertTrue(Topic.EVENTS in result.topics)
        assertEquals(listOf("4512398765"), result.values(InsightType.REFERENCE))
        assertEquals(listOf(LocalDate.of(2026, 12, 20).toEpochDay()), result.dates)
        assertEquals("PNR 4512398765", result.headline)
        assertTrue(result.values(InsightType.PHONE).isEmpty(), "PNR must not be read as a phone number")
    }

    @Test
    fun upiPaymentIsPaymentWithReferenceAndAmount() {
        val result =
            analyzer.analyze(
                """
                Payment successful
                ₹1,250.00
                Paid to Ravi Stores
                UPI transaction ID: 412345678901
                From: rajesh@okaxis
                Google Pay
                """.trimIndent(),
                capturedOn = day,
            )
        assertEquals(Topic.PAYMENTS, result.primary)
        assertEquals(listOf("₹1,250.00"), result.values(InsightType.AMOUNT))
        assertEquals(listOf("412345678901"), result.values(InsightType.REFERENCE))
        assertEquals(listOf("rajesh@okaxis"), result.values(InsightType.UPI))
        assertTrue(result.values(InsightType.EMAIL).isEmpty())
        assertEquals("₹1,250.00 · Paid to Ravi Stores", result.headline)
    }

    @Test
    fun bareNumberIsTheAmountWhenOcrDropsTheRupeeSign() {
        val result =
            analyzer.analyze(
                "10:42\nTransaction Successful\n480\nPaid to Fresh Mart Groceries\nUTR: 418822990011\nPhonePe\n85%",
                capturedOn = day,
            )
        assertEquals(listOf("₹480"), result.values(InsightType.AMOUNT))
        assertEquals("₹480 · Paid to Fresh Mart Groceries", result.headline)
    }

    @Test
    fun otpIsCodeAndFlagged() {
        val result =
            analyzer.analyze("Messages\n482913 is your OTP for login. Do not share it with anyone.", capturedOn = day)
        assertTrue(result.hasOtp)
        assertEquals(Topic.CODES, result.primary)
        assertEquals(listOf("482913"), result.values(InsightType.OTP))
    }

    @Test
    fun wifiPasswordAndCoupon() {
        val result =
            analyzer.analyze("Guest WiFi\nNetwork: CafeBlue\nPassword: brew2026!\nUse coupon code SAVE20 today", capturedOn = day)
        assertEquals(listOf("brew2026!"), result.values(InsightType.PASSWORD))
        assertEquals(listOf("SAVE20"), result.values(InsightType.COUPON))
        assertEquals(Topic.CODES, result.primary)
    }

    @Test
    fun addressWithPinCodeIsPlace() {
        val result =
            analyzer.analyze(
                "Clinic location\nNo 12, 3rd Cross Street,\nAnna Nagar West, Chennai 600040\nCall +91 98400 12345",
                capturedOn = day,
            )
        assertTrue(Topic.PLACES in result.topics)
        assertTrue(Topic.CONTACTS in result.topics)
        assertEquals(
            "No 12, 3rd Cross Street, Anna Nagar West, Chennai 600040",
            result.values(InsightType.ADDRESS).single(),
        )
        assertEquals(listOf("+91 98400 12345"), result.values(InsightType.PHONE))
    }

    @Test
    fun yearlessDatesRollIntoNextYear() {
        val result = analyzer.analyze("Wedding invitation\nSaturday, 17 Jan at Grand Hall", capturedOn = day)
        assertEquals(listOf(LocalDate.of(2027, 1, 17).toEpochDay()), result.dates)
        assertEquals(Topic.EVENTS, result.primary)
    }

    @Test
    fun tomorrowIsRelativeToCaptureDay() {
        val result = analyzer.analyze("Meeting tomorrow at 4pm with the design team", capturedOn = day)
        assertEquals(listOf(day.plusDays(1).toEpochDay()), result.dates)
    }

    @Test
    fun monthNamesInsideWordsAreNotDates() {
        val result = analyzer.analyze("The mayor spoke 3 mayoral words", capturedOn = day)
        assertTrue(result.dates.isEmpty())
    }

    @Test
    fun monthFirstOptionReadsUsDates() {
        val us = ScreenAnalyzer(monthFirst = true).analyze("Due 03/04/2027 invoice", capturedOn = day)
        assertEquals(listOf(LocalDate.of(2027, 3, 4).toEpochDay()), us.dates)
        val india = analyzer.analyze("Due 03/04/2027 invoice", capturedOn = day)
        assertEquals(listOf(LocalDate.of(2027, 4, 3).toEpochDay()), india.dates)
    }

    @Test
    fun linksEmailsAndQr() {
        val result =
            analyzer.analyze(
                "Read more at https://example.com/docs or mail hello@example.com",
                qrValues = listOf("WIFI:S:Home;T:WPA;P:secret123;;"),
                capturedOn = day,
            )
        assertEquals(listOf("https://example.com/docs"), result.values(InsightType.URL))
        assertEquals(listOf("hello@example.com"), result.values(InsightType.EMAIL))
        assertTrue(Topic.QR in result.topics)
        assertTrue(Topic.CODES in result.topics)
    }

    @Test
    fun fingerprintToleratesOcrNoiseButNotDifferentNumbers() {
        val order =
            "Your order has been delivered\nOrder ID: 402-7781234-5523310\nboAt Airdopes 141 Wireless Earbuds\nDelivered to Rajesh, Chennai\nThank you for shopping with Amazon"
        val a = analyzer.analyze("16:05\n$order\n61%", capturedOn = day).fingerprint!!
        val b = analyzer.analyze("16:04\n${order.replace("Earbuds", "arbuds")}\n62%", capturedOn = day).fingerprint!!
        assertTrue(Fingerprint.similar(a, b), "same screen read twice with an OCR slip")
        val pay1 = Fingerprint.of("Payment successful 1,250.00 Paid to Ravi Stores UPI transaction ID 412345678901 Google Pay")!!
        val pay2 = Fingerprint.of("Payment successful 1,250.00 Paid to Ravi Stores UPI transaction ID 412345678902 Google Pay")!!
        assertFalse(Fingerprint.similar(pay1, pay2), "different transaction IDs are different payments")
        assertNull(analyzer.analyze("tiny", capturedOn = day).fingerprint)
    }

    @Test
    fun statusBarLinesAreStripped() {
        assertEquals("IRCTC e-Ticket\nPNR 4512398765", stripStatusBar("10:42\nIRCTC e-Ticket\nPNR 4512398765\n85%"))
    }

    @Test
    fun emptyTextIsOther() {
        val result = analyzer.analyze("", capturedOn = day)
        assertEquals(listOf(Topic.OTHER), result.topics)
        assertEquals("", result.headline)
    }

    @Test
    fun insightEncodingRoundTrips() {
        val items =
            listOf(
                Insight(InsightType.REFERENCE, "4512398765", "PNR"),
                Insight(InsightType.ADDRESS, "No 12,\tAnna Nagar\nChennai"),
            )
        val decoded = Insight.decode(Insight.encode(items))
        assertEquals(2, decoded.size)
        assertEquals("PNR", decoded[0].label)
        assertEquals("No 12, Anna Nagar Chennai", decoded[1].value)
        assertTrue(Insight.decode("").isEmpty())
    }

    @Test
    fun cleanupFindsExpiredCodesOldPaymentsAndDuplicates() {
        val now = 1_000L * 86_400_000L
        fun daysAgo(d: Long) = now - d * 86_400_000L
        val dup = Fingerprint.of("Your order has been delivered Order ID 402 7781234 thank you for shopping")
        val items =
            listOf(
                Cleanup.Candidate(1, daysAgo(3), setOf(Topic.CODES), hasOtp = true, fingerprint = null),
                Cleanup.Candidate(2, now - 3_600_000L, setOf(Topic.CODES), hasOtp = true, fingerprint = null),
                Cleanup.Candidate(3, daysAgo(120), setOf(Topic.PAYMENTS), hasOtp = false, fingerprint = null),
                Cleanup.Candidate(4, daysAgo(10), setOf(Topic.PAYMENTS), hasOtp = false, fingerprint = null),
                Cleanup.Candidate(5, daysAgo(5), setOf(Topic.ORDERS), hasOtp = false, fingerprint = dup),
                Cleanup.Candidate(6, daysAgo(2), setOf(Topic.ORDERS), hasOtp = false, fingerprint = dup),
            )
        val result = Cleanup.suggest(items, now)
        assertEquals(listOf(1L), result[Cleanup.Reason.EXPIRED_CODE])
        assertEquals(listOf(3L), result[Cleanup.Reason.OLD_PAYMENT])
        assertEquals(listOf(5L), result[Cleanup.Reason.DUPLICATE], "the newest copy is kept")
        assertFalse(2L in result.values.flatten(), "a fresh code is kept")
    }
}
