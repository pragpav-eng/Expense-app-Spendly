package com.spendly.app

import com.spendly.app.data.TxType
import com.spendly.app.sms.SmsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsParserTest {
    private val t = 1_765_000_000_000L

    @Test fun hdfcUpiDebit() {
        val p = SmsParser.parse(
            "VM-HDFCBK",
            "Sent Rs.550.00 From HDFC Bank A/C *4821 To SWIGGY On 10/12/26 Ref 634512345678 Not You? Call 18002586161",
            t,
        )
        assertNotNull(p); p!!
        assertEquals(550_00L, p.amount)
        assertEquals(TxType.EXPENSE, p.type)
        assertEquals("4821", p.accountHint)
        assertEquals("Swiggy", p.merchant)
    }

    @Test fun creditAlert() {
        val p = SmsParser.parse("AD-SBIINB", "Your A/c XX9012 is credited with INR 92,000.00 on 01-12-26 by NEFT SALARY. Avl Bal INR 1,02,345.00", t)
        assertNotNull(p); p!!
        assertEquals(92_000_00L, p.amount)
        assertEquals(TxType.INCOME, p.type)
        assertEquals("9012", p.accountHint)
    }

    @Test fun cardSpend() {
        val p = SmsParser.parse("JD-AXISBK", "Spent INR 1,249 on Axis Bank Card XX9012 at AMAZON on 10-12-26. Avl Lmt INR 45,000", t)
        assertNotNull(p); p!!
        assertEquals(1_249_00L, p.amount)
        assertEquals(TxType.EXPENSE, p.type)
    }

    @Test fun otpAndPromosAreIgnored() {
        assertNull(SmsParser.parse("VM-HDFCBK", "123456 is your OTP for txn of Rs.550.00 at SWIGGY. Do not share.", t))
        assertNull(SmsParser.parse("VM-HDFCBK", "Congratulations! You are pre-approved for a loan up to Rs 5,00,000. Apply now", t))
    }

    @Test fun personalNumbersAreRejected() {
        // Blocks spoofed "you received money" SMS sent from ordinary phone numbers.
        assertFalse(SmsParser.isLikelyBankSender("+919876543210"))
        assertFalse(SmsParser.isLikelyBankSender("9876543210"))
        assertNull(SmsParser.parse("+919876543210", "Rs.50000 credited to your A/c XX1234", t))
        assertTrue(SmsParser.isLikelyBankSender("VM-HDFCBK"))
        assertTrue(SmsParser.isLikelyBankSender("AXISBK"))
    }

    @Test fun messagesWithoutAmountOrDirectionAreSkipped() {
        assertNull(SmsParser.parse("VM-HDFCBK", "Your statement for December is ready.", t))
        assertNull(SmsParser.parse("VM-HDFCBK", "Rs.500 balance in your wallet", t))
    }

    @Test fun duplicateFingerprintIsStable() {
        val a = SmsParser.parse("VM-HDFCBK", "Rs.550 debited from A/c XX4821", t)!!
        val b = SmsParser.parse("VM-HDFCBK", "Rs.550 debited from A/c XX4821", t + 5_000)!!
        assertEquals(a.fingerprint, b.fingerprint)
    }

    @Test fun sharedTextFallsBackToAmountOnly() {
        val p = SmsParser.parseShared("Paid ₹240 to Chai Point via UPI")
        assertNotNull(p); p!!
        assertEquals(240_00L, p.amount)
        assertEquals(TxType.EXPENSE, p.type)
        assertEquals("Shared", p.sender)
        assertNull(SmsParser.parseShared("Your OTP is 445566 for login"))
        assertNull(SmsParser.parseShared("hello there"))
    }
}
