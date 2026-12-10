package com.spendly.app.util

import com.spendly.app.data.Category
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxType
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale

/**
 * Bank-statement CSV import. Built to cope with Indian net-banking exports:
 *  - preamble lines (account holder, address…) before the real header row
 *  - comma / semicolon / tab separated, quoted fields
 *  - separate Withdrawal / Deposit columns, or one Amount column with a Dr/Cr column or sign
 *  - dd/MM/yyyy, dd-MMM-yy, yyyy-MM-dd… and amounts like "1,23,456.78", "500 Dr", "(250.00)"
 */
object StatementImport {

    enum class Field { DATE, DESCRIPTION, DEBIT, CREDIT, AMOUNT, TYPE, IGNORE }

    data class Table(val header: List<String>, val rows: List<List<String>>)

    data class Mapping(
        val date: Int = -1,
        val description: Int = -1,
        val debit: Int = -1,
        val credit: Int = -1,
        val amount: Int = -1,
        val type: Int = -1,
    ) {
        val isUsable get() = date >= 0 && (debit >= 0 || credit >= 0 || amount >= 0)
    }

    data class Draft(
        val date: LocalDate,
        val title: String,
        val amount: Long,
        val type: TxType,
        val categoryId: Long?,
        val duplicate: Boolean,
    )

    // ------------------------------------------------------------------ CSV

    fun parseCsv(text: String, maxRows: Int = 5000): Table? {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n').filter { it.isNotBlank() }
        if (lines.isEmpty()) return null
        val delimiter = listOf(',', ';', '\t').maxBy { d -> lines.take(30).sumOf { l -> l.count { it == d } } }
        val parsed = lines.take(maxRows + 50).map { splitLine(it, delimiter) }

        // Header = first row (within the first 40) that names a date column and an amount-ish column.
        val headerIdx = parsed.take(40).indexOfFirst { row ->
            val names = row.map { norm(it) }
            names.any { guess(it) == Field.DATE } && names.any { guess(it) in setOf(Field.DEBIT, Field.CREDIT, Field.AMOUNT) }
        }.takeIf { it >= 0 } ?: return null
        val header = parsed[headerIdx].map { it.trim() }
        val rows = parsed.drop(headerIdx + 1)
            .filter { r -> r.size >= header.size - 1 && r.any { it.isNotBlank() } }
            .take(maxRows)
        return Table(header, rows)
    }

    private fun splitLine(line: String, d: Char): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && quoted && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> quoted = !quoted
                c == d && !quoted -> { out += sb.toString().trim(); sb.clear() }
                else -> sb.append(c)
            }
            i++
        }
        out += sb.toString().trim()
        return out
    }

    // ------------------------------------------------------------------ column guessing

    private fun norm(s: String) = s.lowercase(Locale.ROOT).replace(Regex("[^a-z/ ]"), " ").replace(Regex("\\s+"), " ").trim()

    fun guess(headerNormalized: String): Field {
        val h = headerNormalized
        return when {
            h.contains("value date") -> Field.IGNORE // prefer the transaction date
            h == "date" || h.contains("txn date") || h.contains("tran date") || h.contains("transaction date") || h.endsWith(" date") || h.startsWith("date") -> Field.DATE
            h.contains("narration") || h.contains("description") || h.contains("particular") || h.contains("remark") || h.contains("details") -> Field.DESCRIPTION
            h.contains("withdraw") || h.contains("debit") || h == "dr" || h.contains("dr amount") -> Field.DEBIT
            h.contains("deposit") || h.contains("credit") || h == "cr" || h.contains("cr amount") -> Field.CREDIT
            h == "dr/cr" || h == "cr/dr" || h.contains("type") -> Field.TYPE
            h.contains("amount") || h == "amt" -> Field.AMOUNT
            else -> Field.IGNORE
        }
    }

    fun autoMap(header: List<String>): Mapping {
        var m = Mapping()
        header.forEachIndexed { i, raw ->
            when (guess(norm(raw))) {
                Field.DATE -> if (m.date < 0) m = m.copy(date = i)
                Field.DESCRIPTION -> if (m.description < 0) m = m.copy(description = i)
                Field.DEBIT -> if (m.debit < 0) m = m.copy(debit = i)
                Field.CREDIT -> if (m.credit < 0) m = m.copy(credit = i)
                Field.AMOUNT -> if (m.amount < 0) m = m.copy(amount = i)
                Field.TYPE -> if (m.type < 0) m = m.copy(type = i)
                Field.IGNORE -> {}
            }
        }
        // "Balance" columns often contain the word amount; never treat them as the amount.
        if (m.amount >= 0 && norm(header[m.amount]).contains("balance")) m = m.copy(amount = -1)
        return m
    }

    // ------------------------------------------------------------------ values

    private val dateFormats: List<DateTimeFormatter> = listOf(
        "dd/MM/yyyy", "d/M/yyyy", "dd-MM-yyyy", "d-M-yyyy", "dd.MM.yyyy", "dd/MM/yy", "d/M/yy", "dd-MM-yy",
        "yyyy-MM-dd", "yyyy/MM/dd", "dd MMM yyyy", "d MMM yyyy", "dd-MMM-yyyy", "dd-MMM-yy", "dd MMM yy", "MMM dd, yyyy",
    ).map { DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(it).toFormatter(Locale.ENGLISH) }

    fun parseDate(raw: String): LocalDate? {
        val full = raw.trim()
        if (full.isEmpty()) return null
        // Try the whole cell, then without a trailing time ("05/12/2026 14:22:01"),
        // then the first three words ("05 Dec 2026 14:22").
        val candidates = listOf(full, full.substringBefore(' '), full.split(' ').take(3).joinToString(" "))
        for (c in candidates.distinct()) for (f in dateFormats) {
            runCatching { return LocalDate.parse(c, f) }
        }
        return null
    }

    /** Returns minor units (paise) and whether the text marked it as a debit (-, Dr, parentheses). */
    fun parseAmount(raw: String): Pair<Long, Boolean>? {
        val s = raw.trim()
        if (s.isEmpty() || s == "-" || s == "0" || s == "0.00") return null
        val negative = s.startsWith("-") || (s.startsWith("(") && s.endsWith(")")) || s.uppercase().endsWith("DR")
        val digits = s.replace(Regex("(?i)(inr|rs\\.?|₹|cr|dr|[,()\\s+-])"), "")
        val v = digits.toBigDecimalOrNull() ?: return null
        if (v.signum() == 0) return null
        return v.abs().movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).toLong() to negative
    }

    // ------------------------------------------------------------------ build drafts

    private val keywordCategories = listOf(
        "swiggy|zomato|restaurant|cafe|food|dominos|kfc|mcdonald|eatsure" to "Food",
        "bigbasket|blinkit|zepto|dmart|grocer|instamart|jiomart|more retail|reliance fresh" to "Groceries",
        "uber|ola|rapido|metro|irctc|redbus|namma|fastag" to "Transport",
        "petrol|fuel|hpcl|iocl|bpcl|indian oil|shell" to "Petrol",
        "amazon|flipkart|myntra|ajio|meesho|nykaa|croma" to "Shopping",
        "netflix|spotify|hotstar|prime video|youtube|jiocinema|apple.com" to "Subscriptions",
        "electricity|bescom|tneb|msedcl|water|gas|broadband|airtel|jio|vodafone|bsnl|recharge" to "Utilities",
        "hospital|pharmacy|apollo|medplus|clinic|1mg|pharmeasy|netmeds" to "Health",
        "school|college|course|udemy|coursera|fees|tuition" to "Education",
        "rent" to "Rent",
        "flight|indigo|vistara|air india|makemytrip|goibibo|hotel|oyo|booking" to "Travel",
        "bill|emi|insurance|lic|premium" to "Bills",
        "salary|sal cr|payroll" to "Salary",
        "interest|int pd|int\\.pd" to "Interest",
        "refund|reversal|cashback" to "Refund",
    ).map { (k, v) -> Regex("(?i)\\b($k)") to v }

    fun suggestCategory(text: String, type: TxType, categories: List<Category>): Long? {
        val byName = categories.filter { it.type == type }.associateBy { it.name.lowercase() }
        keywordCategories.forEach { (re, name) -> if (re.containsMatchIn(text)) byName[name.lowercase()]?.let { return it.id } }
        return null
    }

    /** Short, readable title from a bank narration like "UPI/123456/SWIGGY/swiggy@icici/Payment". */
    fun cleanTitle(narration: String): String {
        val s = narration.trim()
        val upi = Regex("(?i)^(UPI|IMPS|NEFT|RTGS)[-/]").containsMatchIn(s)
        val parts = s.split('/', '-', '*').map { it.trim() }.filter { it.isNotEmpty() }
        val pick = if (upi) parts.drop(1).firstOrNull { p -> p.any { it.isLetter() } && !p.contains('@') && p.length > 2 } else null
        val t = (pick ?: s).replace(Regex("\\s+"), " ").take(40)
        return t.lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
    }

    fun buildDrafts(table: Table, m: Mapping, accountId: Long, existing: List<Transaction>, categories: List<Category>): List<Draft> {
        val seen = existing.filter { it.accountId == accountId }
            .map { Triple(it.timestamp.toLocalDate(), it.amount, it.type) }.toHashSet()
        return table.rows.mapNotNull { r ->
            fun col(i: Int) = r.getOrNull(i)?.trim().orEmpty()
            val date = parseDate(col(m.date)) ?: return@mapNotNull null
            val desc = if (m.description >= 0) col(m.description) else ""
            val (amount, type) = when {
                m.debit >= 0 || m.credit >= 0 -> {
                    val d = if (m.debit >= 0) parseAmount(col(m.debit)) else null
                    val c = if (m.credit >= 0) parseAmount(col(m.credit)) else null
                    when {
                        d != null -> d.first to TxType.EXPENSE
                        c != null -> c.first to TxType.INCOME
                        else -> return@mapNotNull null
                    }
                }
                m.amount >= 0 -> {
                    val (a, neg) = parseAmount(col(m.amount)) ?: return@mapNotNull null
                    val typeText = if (m.type >= 0) col(m.type).lowercase() else ""
                    val debit = when {
                        typeText.startsWith("d") || typeText.contains("debit") || typeText.contains("withdraw") -> true
                        typeText.startsWith("c") || typeText.contains("credit") || typeText.contains("deposit") -> false
                        else -> neg
                    }
                    a to if (debit) TxType.EXPENSE else TxType.INCOME
                }
                else -> return@mapNotNull null
            }
            val title = cleanTitle(desc).ifBlank { if (type == TxType.EXPENSE) "Expense" else "Income" }
            Draft(
                date = date, title = title, amount = amount, type = type,
                categoryId = suggestCategory(desc, type, categories),
                duplicate = Triple(date, amount, type) in seen,
            )
        }
    }

    @Suppress("unused") private val keep = BigDecimal.ZERO
}
