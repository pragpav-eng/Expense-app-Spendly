package com.spendly.app.sms

import com.spendly.app.data.PendingSms
import com.spendly.app.data.TxType
import java.math.BigDecimal
import java.security.MessageDigest

/**
 * Parses Indian bank / card / UPI transaction SMS into structured data — fully on-device.
 *
 * SECURITY / PRIVACY rules enforced here:
 *  - Only alphanumeric sender IDs (e.g. "VM-HDFCBK", "AD-SBIUPI") are accepted. Messages from
 *    regular phone numbers are ignored, which blocks spoofed "you received ₹50,000" scam SMS.
 *  - OTP, promotional, and loan-offer messages are dropped.
 *  - Only amount / type / last digits / merchant are extracted. The raw text is never persisted.
 */
object SmsParser {

    private val senderRegex = Regex("^(?:[A-Z]{2}-)?[A-Z0-9]{5,9}(?:-[A-Z])?$")

    private val amountRegex = Regex(
        "(?:rs\\.?|inr|₹)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE,
    )
    private val debitRegex = Regex(
        "\\b(debited|spent|paid|withdrawn|purchase|sent|deducted|dr\\.?|txn of|payment of)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val creditRegex = Regex(
        "\\b(credited|received|deposited|refund(?:ed)?|cr\\.?|added to)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val ignoreRegex = Regex(
        "\\b(otp|one[ -]time password|verification code|cvv|pre-?approved|offer|win|congratulations|" +
            "apply now|loan up ?to|limit increase|due date|min(imum)? amount due|statement (is )?generated|requested)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val accountRegex = Regex(
        "(?:a/?c|acct|account|card|ac)\\s*(?:no\\.?|number)?\\s*(?:ending(?: with)?|ending in)?\\s*[x*X.]*\\s*(\\d{3,6})",
        RegexOption.IGNORE_CASE,
    )
    private val merchantRegex = Regex(
        "(?:\\bat\\b|\\bto\\b|\\btowards\\b|\\bvpa\\b|\\binfo:?)\\s+([A-Za-z0-9@._&' -]{3,40}?)(?=\\s+(?:on|via|ref|upi|avl|avail|bal|txn|\\.|-)|[.,;]|$)",
        RegexOption.IGNORE_CASE,
    )

    fun isLikelyBankSender(sender: String): Boolean {
        val s = sender.trim().uppercase()
        if (s.any { it.isWhitespace() }) return false
        if (s.trimStart('+').all { it.isDigit() }) return false // personal phone numbers
        return senderRegex.matches(s)
    }

    fun parse(sender: String, body: String, timestamp: Long): PendingSms? {
        if (!isLikelyBankSender(sender)) return null
        if (ignoreRegex.containsMatchIn(body)) return null

        val amountMatch = amountRegex.find(body) ?: return null
        val amount = runCatching {
            BigDecimal(amountMatch.groupValues[1].replace(",", "")).movePointRight(2).toLong()
        }.getOrNull() ?: return null
        if (amount <= 0 || amount > 1_00_00_00_000_00L) return null

        val debitIdx = debitRegex.find(body)?.range?.first ?: Int.MAX_VALUE
        val creditIdx = creditRegex.find(body)?.range?.first ?: Int.MAX_VALUE
        if (debitIdx == Int.MAX_VALUE && creditIdx == Int.MAX_VALUE) return null
        val type = if (debitIdx <= creditIdx) TxType.EXPENSE else TxType.INCOME

        val account = accountRegex.find(body)?.groupValues?.get(1)?.takeLast(4).orEmpty()
        val merchant = merchantRegex.find(body)?.groupValues?.get(1)?.trim()
            ?.takeIf { m -> m.none { it.isDigit() } || m.contains('@') }
            ?.let(::cleanMerchant).orEmpty()

        return PendingSms(
            sender = sender.trim().uppercase().substringAfter('-').take(12),
            amount = amount,
            type = type,
            accountHint = account,
            merchant = merchant,
            timestamp = timestamp,
            fingerprint = fingerprint(sender, timestamp, amount),
        )
    }

    /**
     * Parses text the user explicitly shared into Pana (e.g. long-press a bank SMS → Share).
     * The sender is unknown, so we fall back to "amount only" when the full parser can't classify it.
     * User-initiated, so no sender filtering, but OTP / promo messages are still rejected.
     */
    fun parseShared(text: String, now: Long = System.currentTimeMillis()): PendingSms? {
        val body = text.take(1000)
        if (ignoreRegex.containsMatchIn(body)) return null
        val fp = "share-" + fingerprint(body, 0, body.length.toLong())
        parse("SHARED", body, now)?.let { return it.copy(sender = "Shared", fingerprint = fp) }
        val m = amountRegex.find(body) ?: return null
        val amount = runCatching { BigDecimal(m.groupValues[1].replace(",", "")).movePointRight(2).toLong() }.getOrNull() ?: return null
        if (amount <= 0) return null
        val credit = creditRegex.containsMatchIn(body) && !debitRegex.containsMatchIn(body)
        return PendingSms(
            sender = "Shared",
            amount = amount,
            type = if (credit) TxType.INCOME else TxType.EXPENSE,
            accountHint = accountRegex.find(body)?.groupValues?.get(1)?.takeLast(4).orEmpty(),
            merchant = merchantRegex.find(body)?.groupValues?.get(1)?.trim()?.let(::cleanMerchant).orEmpty(),
            timestamp = now,
            fingerprint = fp,
        )
    }

    private fun cleanMerchant(m: String): String =
        m.substringBefore('@').replace(Regex("[._]+"), " ").trim()
            .split(' ').filter { it.isNotBlank() }.take(4)
            .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }

    /** One-way hash used only for de-duplication. */
    fun fingerprint(sender: String, timestamp: Long, amount: Long): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest("${sender.uppercase()}|${timestamp / 60_000}|$amount".toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }
}
