package com.spendly.app

import com.spendly.app.data.Account
import com.spendly.app.data.Loan
import com.spendly.app.data.Stats
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxType
import com.spendly.app.security.BackupCrypto
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsAndCryptoTest {
    private val bank = Account(id = 1, name = "Bank", initialBalance = 10_000_00, color = 0)
    private val card = Account(id = 2, name = "Card", initialBalance = 0, color = 0)
    private fun tx(amount: Long, type: TxType, acc: Long, to: Long? = null, person: Long? = null, excluded: Boolean = false) =
        Transaction(title = "t", amount = amount, type = type, accountId = acc, toAccountId = to, personId = person, timestamp = 1L, excluded = excluded)

    @Test fun balancesIncludeTransfersAndExcludedItems() {
        val txs = listOf(
            tx(2_000_00, TxType.EXPENSE, 1),
            tx(500_00, TxType.INCOME, 1),
            tx(3_000_00, TxType.TRANSFER, 1, to = 2),
            tx(1_000_00, TxType.EXPENSE, 1, excluded = true), // excluded still moves money
        )
        assertEquals(4_500_00L, Stats.accountBalance(bank, txs))
        assertEquals(3_000_00L, Stats.accountBalance(card, txs))
    }

    @Test fun flowIgnoresTransfersAndExcluded() {
        val txs = listOf(
            tx(2_000_00, TxType.EXPENSE, 1), tx(500_00, TxType.INCOME, 1),
            tx(3_000_00, TxType.TRANSFER, 1, to = 2), tx(1_000_00, TxType.EXPENSE, 1, excluded = true),
        )
        val f = Stats.flow(txs)
        assertEquals(500_00L, f.income)
        assertEquals(2_000_00L, f.expense)
    }

    @Test fun personLedgerIsGaveMinusGotBack() {
        val txs = listOf(
            tx(100_00, TxType.EXPENSE, 1, person = 7),
            tx(40_00, TxType.INCOME, 1, person = 7),
            tx(999_00, TxType.EXPENSE, 1, person = 8),
        )
        val l = Stats.personLedger(7, txs)
        assertEquals(100_00L, l.gave)
        assertEquals(40_00L, l.got)
        assertEquals(60_00L, l.balance) // owes you ₹60
        assertEquals(0L, Stats.personLedger(7, txs + tx(60_00, TxType.INCOME, 1, person = 7)).balance)
    }

    @Test fun emiMatchesStandardFormula() {
        // ₹5,00,000 at 9% for 60 months ≈ ₹10,379.58 / month
        val emi = Stats.emi(Loan(name = "Car", principal = 5_00_000_00, annualRate = 9.0, tenureMonths = 60, startDate = 0))
        assertTrue("emi=$emi", emi in 10_379_00..10_380_00)
        assertEquals(1_000_00L, Stats.emi(Loan(name = "0%", principal = 12_000_00, annualRate = 0.0, tenureMonths = 12, startDate = 0)))
    }

    @Test fun backupEncryptionRoundTrip() {
        val plain = """{"accounts":[{"name":"Bank"}]}""".toByteArray()
        val enc = BackupCrypto.encrypt(plain, "correct horse".toCharArray())
        assertFalse("ciphertext must not contain the plaintext", String(enc, Charsets.ISO_8859_1).contains("Bank"))
        assertArrayEquals(plain, BackupCrypto.decrypt(enc, "correct horse".toCharArray()))
    }

    @Test(expected = BackupCrypto.WrongPasswordException::class)
    fun backupRejectsWrongPassword() {
        val enc = BackupCrypto.encrypt("secret".toByteArray(), "right-password".toCharArray())
        BackupCrypto.decrypt(enc, "wrong-password".toCharArray())
    }

    @Test(expected = BackupCrypto.WrongPasswordException::class)
    fun backupRejectsTamperedFile() {
        val enc = BackupCrypto.encrypt("secret".toByteArray(), "pw123456".toCharArray())
        enc[enc.size - 1] = (enc[enc.size - 1].toInt() xor 1).toByte() // flip one bit
        BackupCrypto.decrypt(enc, "pw123456".toCharArray())
    }
}
