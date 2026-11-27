package com.spendly.app.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

data class CurrencyInfo(val code: String, val name: String, val symbol: String)

val SupportedCurrencies = listOf(
    CurrencyInfo("INR", "Indian Rupee", "₹"),
    CurrencyInfo("USD", "US Dollar", "$"),
    CurrencyInfo("EUR", "Euro", "€"),
    CurrencyInfo("GBP", "British Pound", "£"),
    CurrencyInfo("AED", "UAE Dirham", "AED "),
    CurrencyInfo("SGD", "Singapore Dollar", "S$"),
    CurrencyInfo("JPY", "Japanese Yen", "¥"),
    CurrencyInfo("AUD", "Australian Dollar", "A$"),
    CurrencyInfo("CAD", "Canadian Dollar", "C$"),
)

/** Formats Long minor units. Uses Indian digit grouping and L / Cr compaction for INR. */
class Money(val currency: String = "INR", val hidden: Boolean = false) {
    val info = SupportedCurrencies.firstOrNull { it.code == currency }
        ?: CurrencyInfo(currency, currency, runCatching { Currency.getInstance(currency).symbol }.getOrDefault("$currency "))
    val symbol get() = info.symbol
    private val indian = currency == "INR"

    fun format(minor: Long, signed: Boolean = true, decimals: Boolean = true): String {
        if (hidden) return "${symbol}••••"
        val sign = if (minor < 0 && signed) "-" else ""
        val major = BigDecimal(abs(minor)).movePointLeft(2)
        return sign + symbol + group(major, decimals)
    }

    /** Splits into whole + fractional part for the big balance display. */
    fun split(minor: Long): Pair<String, String> {
        if (hidden) return "${symbol}••••" to ""
        val sign = if (minor < 0) "-" else ""
        val a = abs(minor)
        return sign + symbol + group(BigDecimal(a / 100), false) to ".%02d".format(a % 100)
    }

    fun compact(minor: Long): String {
        if (hidden) return "${symbol}••"
        val sign = if (minor < 0) "-" else ""
        val v = abs(minor) / 100.0
        val s = if (indian) when {
            v >= 1_00_00_000 -> trim(v / 1_00_00_000) + "Cr"
            v >= 1_00_000 -> trim(v / 1_00_000) + "L"
            v >= 1_000 -> trim(v / 1_000) + "K"
            else -> trim(v)
        } else when {
            v >= 1_000_000_000 -> trim(v / 1_000_000_000) + "B"
            v >= 1_000_000 -> trim(v / 1_000_000) + "M"
            v >= 1_000 -> trim(v / 1_000) + "K"
            else -> trim(v)
        }
        return sign + symbol + s
    }

    private fun trim(v: Double): String {
        val r = BigDecimal(v).setScale(if (v >= 100) 1 else 2, RoundingMode.HALF_UP).stripTrailingZeros()
        return r.toPlainString()
    }

    private fun group(major: BigDecimal, decimals: Boolean): String {
        val scaled = major.setScale(if (decimals) 2 else 0, RoundingMode.HALF_UP)
        if (!indian) {
            val f = DecimalFormat(if (decimals) "#,##0.00" else "#,##0", DecimalFormatSymbols(Locale.US))
            return f.format(scaled)
        }
        val str = scaled.toPlainString()
        val whole = str.substringBefore('.')
        val frac = if (decimals) "." + str.substringAfter('.', "00") else ""
        if (whole.length <= 3) return whole + frac
        val last3 = whole.takeLast(3)
        val rest = whole.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
        return "$rest,$last3$frac"
    }

    companion object {
        /** Parses user input like "1,250.50" or "12+30*2" (calculator) into minor units. */
        fun parse(input: String): Long? {
            val clean = input.replace(",", "").trim()
            if (clean.isEmpty()) return null
            val value = Calc.eval(clean) ?: return null
            if (value.signum() < 0) return null
            return value.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
        }

        fun toInput(minor: Long): String {
            val bd = BigDecimal(minor).movePointLeft(2).stripTrailingZeros()
            return if (bd.scale() < 0) bd.setScale(0).toPlainString() else bd.toPlainString()
        }
    }
}

/** Tiny safe expression evaluator for the amount calculator (+ - * / and parentheses). */
object Calc {
    fun eval(expr: String): BigDecimal? = runCatching {
        val p = Parser(expr.replace(" ", "").replace('×', '*').replace('÷', '/'))
        val v = p.expr()
        if (p.pos != p.s.length) null else v.setScale(2, RoundingMode.HALF_UP)
    }.getOrNull()

    private class Parser(val s: String) {
        var pos = 0
        fun expr(): BigDecimal {
            var v = term()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]; val t = term()
                v = if (op == '+') v + t else v - t
            }
            return v
        }
        fun term(): BigDecimal {
            var v = factor()
            while (pos < s.length && (s[pos] == '*' || s[pos] == '/')) {
                val op = s[pos++]; val f = factor()
                v = if (op == '*') v * f else v.divide(f, 6, RoundingMode.HALF_UP)
            }
            return v
        }
        fun factor(): BigDecimal {
            if (s[pos] == '(') { pos++; val v = expr(); pos++; return v }
            if (s[pos] == '-') { pos++; return factor().negate() }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            return BigDecimal(s.substring(start, pos))
        }
    }
}
