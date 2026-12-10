package com.spendly.app

import com.spendly.app.util.Calc
import com.spendly.app.util.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class MoneyTest {
    private val inr = Money("INR")

    @Test fun indianGrouping() {
        assertEquals("₹1,23,45,678.90", inr.format(1_23_45_678_90))
        assertEquals("₹999.00", inr.format(999_00))
        assertEquals("₹1,000.00", inr.format(1_000_00))
        assertEquals("-₹550.50", inr.format(-550_50))
    }

    @Test fun westernGroupingForUsd() {
        assertEquals("$12,345,678.90", Money("USD").format(1_234_567_890))
    }

    @Test fun compactLakhCrore() {
        assertEquals("₹3.35L", inr.compact(3_35_000_00))
        assertEquals("₹82.7K", inr.compact(82_700_00))
        assertEquals("₹1.5Cr", inr.compact(1_50_00_000_00))
        assertEquals("₹500", inr.compact(500_00))
    }

    @Test fun hiddenAmountsNeverLeakDigits() {
        val hidden = Money("INR", hidden = true)
        assertEquals("₹••••", hidden.format(1_23_456_00))
        assertEquals("₹••", hidden.compact(1_23_456_00))
    }

    @Test fun splitWholeAndPaise() {
        assertEquals("₹82,655" to ".00", inr.split(82_655_00))
        assertEquals("-₹1,234" to ".56", inr.split(-1_234_56))
    }

    @Test fun parseUserInput() {
        assertEquals(1_250_50L, Money.parse("1,250.50"))
        assertEquals(370_00L, Money.parse("250+120"))
        assertEquals(30_00L, Money.parse("(10+5)*2"))
        assertEquals(33_33L, Money.parse("100/3"))
        assertNull(Money.parse(""))
        assertNull(Money.parse("abc"))
        assertNull(Money.parse("5-10")) // negative totals are rejected
    }

    @Test fun calcRejectsGarbage() {
        assertNull(Calc.eval("2++"))
        assertEquals(BigDecimal("7.00"), Calc.eval("1+2*3"))
    }

    @Test fun toInputRoundTrips() {
        assertEquals("1250.5", Money.toInput(1_250_50))
        assertEquals("100", Money.toInput(100_00))
        assertEquals(1_250_50L, Money.parse(Money.toInput(1_250_50)))
    }
}
