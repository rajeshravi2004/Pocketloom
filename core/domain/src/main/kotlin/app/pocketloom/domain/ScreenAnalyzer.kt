package app.pocketloom.domain

import java.time.DateTimeException
import java.time.LocalDate

/**
 * Turns the text read from a screenshot into topics and actionable details. Deterministic, offline
 * and conservative: if something is not clearly present, it is left out.
 *
 * @param monthFirst read `03/04/2026` as March 4 (US style) instead of 3 April.
 */
class ScreenAnalyzer(private val monthFirst: Boolean = false) {
    private val ic = RegexOption.IGNORE_CASE

    private val months =
        listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val monthPattern =
        "(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)(?![a-z])"

    private val isoDate = Regex("(?<!\\d)(\\d{4})-(\\d{1,2})-(\\d{1,2})(?!\\d)")
    private val numericDate = Regex("(?<![\\d.])(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4}|\\d{2})(?![\\d])")
    private val dayMonth =
        Regex("(?<!\\d)(\\d{1,2})(?:st|nd|rd|th)?[\\s-]*$monthPattern\\.?[,\\s-]*(\\d{4}|'?\\d{2}(?!\\d|:))?", ic)
    private val monthDay =
        Regex("\\b$monthPattern\\.?\\s+(\\d{1,2})(?:st|nd|rd|th)?(?!\\d)(?:,?\\s*(\\d{4}))?", ic)
    private val relativeDay = Regex("\\b(today|tonight|tomorrow)\\b", ic)

    private val phone =
        Regex(
            "(?<![\\w+])(?:(?:\\+91|0091)[\\s-]?[6-9]\\d{4}[\\s-]?\\d{5}|[6-9]\\d{4}[\\s-]?\\d{5}|\\+\\d{1,3}[\\s-]?\\(?\\d{2,4}\\)?[\\s-]?\\d{3,4}[\\s-]?\\d{3,4})(?![\\w])"
        )
    private val email = Regex("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}\\b")
    private val upi = Regex("\\b([A-Za-z0-9._-]{2,64}@[A-Za-z]{2,20})\\b(?![.@\\w])")
    private val url =
        Regex(
            "\\b(?:https?://[^\\s<>\"]+|www\\.[^\\s<>\"]+|[a-z0-9-]+\\.(?:com|in|org|net|io|co|app|dev|me|ly|gl|gov|edu)(?:/[^\\s<>\"]*)?)",
            ic,
        )
    private val amount =
        Regex("(?:₹|rs\\.?|inr|usd|eur|gbp|\\$|€|£)\\s?\\d[\\d,]*(?:\\.\\d{1,2})?", ic)
    private val otp =
        listOf(
            Regex(
                "(?:otp|one[- ]time password|verification code|security code|login code|auth(?:entication)? code)[^\\d\\n]{0,40}(?<!\\d)(\\d{4,8})(?!\\d)",
                ic,
            ),
            Regex(
                "(?<!\\d)(\\d{4,8})(?!\\d)[^\\d\\n]{0,30}(?:is your|is the)[^\\n]{0,25}(?:otp|code|password)",
                ic,
            ),
        )
    private val password =
        Regex("(?:wi-?fi\\s+)?(?:password|passcode|pwd|wi-?fi key)\\s*[:=-]\\s*(\\S{4,64})", ic)
    private val coupon =
        Regex("(?:coupon|promo|voucher|referral|discount)\\s*(?:code)?\\s*[:=-]?\\s*([A-Z0-9]{4,20})\\b")
    private val references =
        listOf(
            "PNR" to Regex("\\bPNR\\s*(?:no\\.?|number)?\\s*[:#-]?\\s*([A-Z0-9]{6,10})\\b", ic),
            "Booking ID" to
                Regex("\\bbooking\\s*(?:id|ref(?:erence)?|no\\.?|number)\\s*[:#-]?\\s*([A-Z0-9-]{5,20})\\b", ic),
            "UPI ref" to
                Regex("\\b(?:UPI\\s*(?:transaction|txn|ref(?:erence)?)\\s*(?:id|no\\.?)?|UTR(?:\\s*no\\.?)?)\\s*[:#-]?\\s*(\\d{10,22})\\b", ic),
            "Transaction ID" to
                Regex("\\b(?:transaction|txn)\\s*(?:id|no\\.?|ref)\\s*[:#-]?\\s*([A-Z0-9-]{6,30})\\b", ic),
            "Order ID" to Regex("\\border\\s*(?:id|no\\.?|number|#)\\s*[:#-]?\\s*([A-Z0-9-]{5,30})\\b", ic),
            "Tracking" to Regex("\\b(?:tracking|AWB)\\s*(?:id|no\\.?|number)?\\s*[:#-]?\\s*([A-Z0-9]{8,30})\\b", ic),
        )
    private val standaloneAmount = Regex("^(?:₹|Rs\\.?\\s?)?\\d{1,3}(?:,\\d{2,3})*(?:\\.\\d{1,2})?$|^(?:₹|Rs\\.?\\s?)?\\d{1,7}(?:\\.\\d{1,2})?$")
    private val rupeeContext = Regex("₹|\\b(?:rs\\.?|inr|upi|utr|phonepe|paytm|g ?pay|google pay|bhim)\\b", ic)
    private val pinCode = Regex("(?<!\\d)[1-9]\\d{2}\\s?\\d{3}(?!\\d)")
    private val addressWords =
        Regex(
            "\\b(road|rd|street|st|nagar|colony|layout|avenue|ave|lane|ln|sector|block|floor|near|opp|opposite|main|cross|salai|marg|apartments?|towers?|plot|door no|flat|house|village|district|taluk)\\b",
            ic,
        )

    private val travelWords =
        Regex(
            "\\b(pnr|boarding|flight|airlines?|gate|departure|departs|arrival|arrives|train|coach|berth|platform|bus|seat|e-?ticket|ticket|itinerary|check-?in|hotel|irctc|terminal|journey|passenger|travels?)\\b",
            ic,
        )
    private val paymentWords =
        Regex(
            "\\b(upi|paid|payment|transaction|txn|debited|credited|received|sent|bank|a/c|utr|g ?pay|google pay|phonepe|paytm|bhim|invoice|bill|refund|successful|wallet)\\b",
            ic,
        )
    private val orderWords =
        Regex(
            "\\b(order(?:ed)?|delivered|delivery|shipped|tracking|out for delivery|arriving|return|cart|amazon|flipkart|myntra|meesho|swiggy|zomato|blinkit|zepto)\\b",
            ic,
        )
    private val eventWords =
        Regex(
            "\\b(meeting|appointment|event|invite|invitation|invited|webinar|schedule[d]?|deadline|due|wedding|party|interview|exam|reminder|rsvp|join|venue|concert|show|match|class|session)\\b",
            ic,
        )
    private val mapsLink = Regex("(?:maps\\.app\\.goo\\.gl|goo\\.gl/maps|google\\.[a-z.]+/maps|maps\\.google)", ic)
    private val statusBarNoise = Regex("^[\\d:%.\\s|•·-]*(?:am|pm)?[\\d:%.\\s|•·-]*$", ic)

    fun analyze(text: String, qrValues: List<String> = emptyList(), capturedOn: LocalDate): ScreenAnalysis {
        val insights = mutableListOf<Insight>()
        fun add(type: InsightType, value: String, label: String = "") {
            val v = value.trim().trimEnd('.', ',', ';', ')')
            if (v.isNotEmpty() && insights.none { it.type == type && it.value.equals(v, true) })
                insights += Insight(type, v, label)
        }

        otp.forEach { r -> r.findAll(text).forEach { add(InsightType.OTP, it.groupValues[1]) } }
        val otpValues = insights.filter { it.type == InsightType.OTP }.map { it.value }.toSet()
        references.forEach { (label, r) ->
            r.findAll(text).forEach { m ->
                val v = m.groupValues[1]
                // A reference has digits; this rejects words that happen to follow "order id".
                if (v.any(Char::isDigit) && v !in otpValues) add(InsightType.REFERENCE, v, label)
            }
        }
        val referenceValues = insights.filter { it.type == InsightType.REFERENCE }.map { it.value }.toSet()
        password.findAll(text).forEach { add(InsightType.PASSWORD, it.groupValues[1]) }
        coupon.findAll(text).forEach { m ->
            val v = m.groupValues[1]
            if (v.any(Char::isLetter) && v.any(Char::isDigit) || v.length >= 6 && v.all(Char::isLetter))
                add(InsightType.COUPON, v)
        }
        amount.findAll(text).take(10).forEach { add(InsightType.AMOUNT, it.value.replace(Regex("\\s+"), " ")) }
        if (insights.none { it.type == InsightType.AMOUNT } && paymentWords.findAll(text).count() >= 2) {
            // OCR often drops the ₹ sign, leaving the big amount as a bare number on its own line.
            text.lines().map(String::trim).firstOrNull { standaloneAmount.matches(it) }?.let { line ->
                val number = line.trimStart('₹', 'Z', ' ').removePrefix("Rs.").removePrefix("Rs").trim()
                add(InsightType.AMOUNT, if (rupeeContext.containsMatchIn(text)) "₹$number" else number)
            }
        }

        val emails = email.findAll(text).map { it.value }.toList()
        emails.take(10).forEach { add(InsightType.EMAIL, it) }
        upi.findAll(text).forEach { m ->
            val v = m.groupValues[1]
            if (emails.none { it.startsWith(v, true) }) add(InsightType.UPI, v)
        }
        url.findAll(text).take(10).forEach { m ->
            val v = m.value
            if (emails.none { v in it } && !v.contains('@')) add(InsightType.URL, v)
        }
        phone.findAll(text).take(10).forEach { m ->
            val digits = m.value.filter(Char::isDigit)
            if (digits.length in 10..13 && digits !in referenceValues && m.value !in referenceValues)
                add(InsightType.PHONE, m.value.replace(Regex("\\s+"), " "))
        }
        findAddresses(text).forEach { add(InsightType.ADDRESS, it) }

        val dates = findDates(text, capturedOn)
        dates.forEach { (date, original) -> add(InsightType.DATE, date.toString(), original) }
        qrValues.filter(String::isNotBlank).take(5).forEach { add(InsightType.QR, it.take(2000)) }

        val topics = classify(text, insights, qrValues)
        return ScreenAnalysis(
            topics = topics,
            insights = insights,
            dates = dates.map { it.first.toEpochDay() }.distinct().sorted(),
            headline = headline(text, insights, topics),
            fingerprint = fingerprint(text),
        )
    }

    private fun classify(text: String, insights: List<Insight>, qr: List<String>): List<Topic> {
        fun has(type: InsightType) = insights.any { it.type == type }
        fun hits(r: Regex) = r.findAll(text).map { it.value.lowercase() }.distinct().count()
        val refs = insights.filter { it.type == InsightType.REFERENCE }.map { it.label }
        val topics = mutableListOf<Topic>()
        if ("PNR" in refs || hits(travelWords) >= 3 || ("Booking ID" in refs && hits(travelWords) >= 1))
            topics += Topic.TRAVEL
        if (
            ("UPI ref" in refs || "Transaction ID" in refs || has(InsightType.AMOUNT) || has(InsightType.UPI)) &&
                hits(paymentWords) >= 2
        )
            topics += Topic.PAYMENTS
        if ("Order ID" in refs || "Tracking" in refs || hits(orderWords) >= 3) topics += Topic.ORDERS
        if (has(InsightType.DATE) && (hits(eventWords) >= 1 || Topic.TRAVEL in topics)) topics += Topic.EVENTS
        if (has(InsightType.OTP) || has(InsightType.PASSWORD) || has(InsightType.COUPON) ||
            qr.any { it.startsWith("WIFI:", true) }
        )
            topics += Topic.CODES
        if (has(InsightType.ADDRESS) || mapsLink.containsMatchIn(text) ||
            qr.any { mapsLink.containsMatchIn(it) || it.startsWith("geo:", true) }
        )
            topics += Topic.PLACES
        if (qr.isNotEmpty()) topics += Topic.QR
        if (has(InsightType.PHONE) || has(InsightType.EMAIL)) topics += Topic.CONTACTS
        if (has(InsightType.URL)) topics += Topic.LINKS
        if (topics.isEmpty()) topics += Topic.OTHER
        return topics
    }

    private fun headline(text: String, insights: List<Insight>, topics: List<Topic>): String {
        val lines = text.lines().map(String::trim).filter { meaningful(it) }
        val reference = insights.firstOrNull { it.type == InsightType.REFERENCE }
        val amountValue = insights.firstOrNull { it.type == InsightType.AMOUNT }?.value
        return when {
            topics.firstOrNull() == Topic.PAYMENTS && amountValue != null -> {
                val party =
                    lines.firstOrNull { Regex("\\b(paid to|sent to|to:|received from|from:)", ic).containsMatchIn(it) }
                listOfNotNull(amountValue, party?.take(50)).joinToString(" · ")
            }
            topics.firstOrNull() == Topic.CODES && insights.any { it.type == InsightType.OTP } ->
                lines.firstOrNull { Regex("otp|code", ic).containsMatchIn(it) }?.take(60) ?: "Verification code"
            reference != null && topics.firstOrNull() in setOf(Topic.TRAVEL, Topic.ORDERS) ->
                "${reference.label} ${reference.value}"
            else -> lines.firstOrNull()?.take(80).orEmpty()
        }
    }

    private fun meaningful(line: String): Boolean =
        line.length >= 6 && line.count(Char::isLetter) >= 4 && !statusBarNoise.matches(line)

    private fun fingerprint(text: String): String? = Fingerprint.of(text)

    private fun findAddresses(text: String): List<String> {
        val lines = text.lines().map(String::trim)
        val found = mutableListOf<String>()
        lines.forEachIndexed { i, line ->
            if (!pinCode.containsMatchIn(line)) return@forEachIndexed
            val context =
                (maxOf(0, i - 2)..i)
                    .map { lines[it] }
                    .filterIndexed { k, l ->
                        l.isNotBlank() && (k == (i - maxOf(0, i - 2)) || ',' in l || l.any(Char::isDigit) || addressWords.containsMatchIn(l))
                    }
            val joined = context.joinToString(", ").replace(Regex(",\\s*,"), ",")
            // A 6-digit number is only an address with street-like words or a comma-separated layout.
            if (addressWords.containsMatchIn(joined) || context.count { ',' in it } >= 1 && context.size >= 2)
                found += joined.take(200)
        }
        return found.take(3)
    }

    private fun findDates(text: String, capturedOn: LocalDate): List<Pair<LocalDate, String>> {
        val out = mutableListOf<Pair<LocalDate, String>>()
        val claimed = mutableListOf<IntRange>()
        fun take(m: MatchResult, date: LocalDate?) {
            if (date == null || claimed.any { it.first <= m.range.last && m.range.first <= it.last }) return
            if (date.isBefore(capturedOn.minusYears(5)) || date.isAfter(capturedOn.plusYears(3))) return
            claimed += m.range
            out += date to m.value.trim()
        }
        fun year(raw: String?): Int? =
            raw?.trimStart('\'')?.takeIf { it.isNotEmpty() }?.toInt()?.let { if (it < 100) 2000 + it else it }
        fun yearless(month: Int, day: Int): LocalDate? {
            val guess = safeDate(capturedOn.year, month, day) ?: return null
            // "20 Jan" on a screenshot from December is next January.
            return if (guess.isBefore(capturedOn.minusDays(60))) guess.plusYears(1) else guess
        }

        isoDate.findAll(text).forEach { m ->
            val (y, mo, d) = m.destructured
            take(m, safeDate(y.toInt(), mo.toInt(), d.toInt()))
        }
        numericDate.findAll(text).forEach { m ->
            val (a, b, y) = m.destructured
            var (day, month) = if (monthFirst) b.toInt() to a.toInt() else a.toInt() to b.toInt()
            if (month > 12 && day <= 12) day = month.also { month = day }
            take(m, safeDate(year(y)!!, month, day))
        }
        dayMonth.findAll(text).forEach { m ->
            val day = m.groupValues[1].toInt()
            val month = monthIndex(m.groupValues[2])
            val y = year(m.groupValues[3].ifEmpty { null })
            take(m, if (y != null) safeDate(y, month, day) else yearless(month, day))
        }
        monthDay.findAll(text).forEach { m ->
            val month = monthIndex(m.groupValues[1])
            val day = m.groupValues[2].toInt()
            val y = year(m.groupValues[3].ifEmpty { null })
            take(m, if (y != null) safeDate(y, month, day) else yearless(month, day))
        }
        relativeDay.findAll(text).forEach { m ->
            take(m, if (m.value.equals("tomorrow", true)) capturedOn.plusDays(1) else capturedOn)
        }
        return out.sortedBy { it.first }.distinctBy { it.first }.take(10)
    }

    private fun monthIndex(name: String) = months.indexOf(name.take(3).lowercase()) + 1

    private fun safeDate(y: Int, m: Int, d: Int): LocalDate? =
        try {
            LocalDate.of(y, m, d)
        } catch (_: DateTimeException) {
            null
        }
}

/** Rules for screenshots that are safe to clear out. */
object Cleanup {
    const val OTP_STALE_DAYS = 1L
    const val PAYMENT_STALE_DAYS = 90L

    enum class Reason { EXPIRED_CODE, OLD_PAYMENT, DUPLICATE }

    data class Candidate(val id: Long, val takenAt: Long, val topics: Set<Topic>, val hasOtp: Boolean, val fingerprint: String?)

    /** Returns which screenshots could go, and why. Within a duplicate group the newest is kept. */
    fun suggest(items: List<Candidate>, now: Long): Map<Reason, List<Long>> {
        val day = 86_400_000L
        val expired = items.filter { it.hasOtp && now - it.takenAt > OTP_STALE_DAYS * day }.map { it.id }
        val payments =
            items
                .filter {
                    Topic.PAYMENTS in it.topics && !it.hasOtp && now - it.takenAt > PAYMENT_STALE_DAYS * day
                }
                .map { it.id }
        val duplicates =
            items
                .filter { it.fingerprint != null }
                .groupBy { Fingerprint.bucket(it.fingerprint!!) }
                .values
                .flatMap { bucket ->
                    // Newest first: each screenshot is a duplicate if it matches a newer kept one.
                    val kept = mutableListOf<Candidate>()
                    bucket.sortedByDescending { it.takenAt }.mapNotNull { item ->
                        if (kept.any { Fingerprint.similar(it.fingerprint!!, item.fingerprint!!) }) item.id
                        else {
                            kept += item
                            null
                        }
                    }
                }
                .filter { it !in expired }
        return mapOf(Reason.EXPIRED_CODE to expired, Reason.OLD_PAYMENT to payments, Reason.DUPLICATE to duplicates)
    }
}

/** Removes status-bar clutter (clock, battery) that OCR picks up at the top of screenshots. */
fun stripStatusBar(text: String): String =
    text.lines()
        .filterNot { Regex("^\\s*(?:\\d{1,2}:\\d{2}(?:\\s?[ap]m)?|\\d{1,3}\\s?%)\\s*$", RegexOption.IGNORE_CASE).matches(it) }
        .joinToString("\n")
        .trim()

/**
 * Near-duplicate detection that tolerates OCR noise ("arbuds" vs "Earbuds"). Two screenshots match
 * only when they contain exactly the same numbers (amounts, IDs, dates) and most of the same words,
 * so two different payments from the same app are never treated as copies.
 */
object Fingerprint {
    private const val K = 16
    private const val MIN_EQUAL = 12
    private val volatile = Regex("\\b\\d{1,2}:\\d{2}(?:\\s?[ap]m)?\\b|\\b\\d{1,3}\\s?%", RegexOption.IGNORE_CASE)
    private val token = Regex("[\\p{L}\\p{N}]{2,}")

    fun of(text: String): String? {
        val tokens = token.findAll(text.lowercase().replace(volatile, " ")).map { it.value }.toSet()
        if (tokens.size < 6) return null
        val numbers = tokens.filter { it.length >= 3 && it.all(Char::isDigit) }.sorted().joinToString(" ")
        val hashes = tokens.map(::fnv)
        val mins = (1..K).map { seed -> hashes.minOf { mix(it, seed.toLong()) } }
        return java.lang.Long.toHexString(fnv(numbers)) + ";" + mins.joinToString(",") { java.lang.Long.toHexString(it) }
    }

    fun bucket(fingerprint: String) = fingerprint.substringBefore(';')

    fun similar(a: String, b: String): Boolean {
        if (bucket(a) != bucket(b)) return false
        val x = a.substringAfter(';').split(',')
        val y = b.substringAfter(';').split(',')
        if (x.size != K || y.size != K) return false
        return x.indices.count { x[it] == y[it] } >= MIN_EQUAL
    }

    private fun fnv(s: String): Long {
        var h = -0x340d631b7bdddcdbL
        for (c in s) {
            h = h xor c.code.toLong()
            h *= 0x100000001b3L
        }
        return h
    }

    private fun mix(h: Long, seed: Long): Long {
        var z = h xor (seed * -0x61c8864680b583ebL)
        z = (z xor (z ushr 33)) * -0xae502812aa7333L
        z = (z xor (z ushr 33)) * -0x3b314601e57a13adL
        return z xor (z ushr 33)
    }
}
