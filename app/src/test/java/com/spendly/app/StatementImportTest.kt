package com.spendly.app

import com.spendly.app.data.Category
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxType
import com.spendly.app.util.StatementImport
import com.spendly.app.util.millis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatementImportTest {

    // Typical Indian net-banking export: preamble rows, quoted narration with commas, Dr/Cr split columns.
    private val hdfcLike = """
        HDFC BANK Ltd.,,,,,,
        Account Statement for: PAVAN,,,,,,
        Statement From : 01/11/2026 To : 30/11/2026,,,,,,

        Date,Narration,Chq./Ref.No.,Value Dt,Withdrawal Amt.,Deposit Amt.,Closing Balance
        01/11/26,"NEFT CR-ACME PVT LTD-SALARY NOV",N123,01/11/26,,"92,000.00","1,02,000.00"
        03/11/26,UPI/634512345678/SWIGGY/swiggy@icici/Payment,0000634512,03/11/26,640.00,,"1,01,360.00"
        05/11/26,UPI/634599999999/HP PETROL INDIRANAGAR/hppay@okaxis,0000634599,05/11/26,550.00,,"1,00,810.00"
        07/11/26,ACH D- LIC OF INDIA PREMIUM,,07/11/26,"2,340.50",,"98,469.50"
    """.trimIndent()

    private val categories = listOf(
        Category(1, "Food", "restaurant", 0, TxType.EXPENSE),
        Category(2, "Petrol", "fuel", 0, TxType.EXPENSE),
        Category(3, "Bills", "receipt", 0, TxType.EXPENSE),
        Category(4, "Salary", "work", 0, TxType.INCOME),
    )

    @Test fun findsHeaderAfterPreambleAndMapsColumns() {
        val table = StatementImport.parseCsv(hdfcLike)
        assertNotNull(table); table!!
        assertEquals("Date", table.header[0])
        assertEquals(4, table.rows.size)
        val m = StatementImport.autoMap(table.header)
        assertEquals(0, m.date)
        assertEquals(1, m.description)
        assertEquals(4, m.debit)
        assertEquals(5, m.credit)
        assertEquals(-1, m.amount) // "Closing Balance" must never be the amount
    }

    @Test fun buildsDraftsWithTypesCategoriesAndTitles() {
        val table = StatementImport.parseCsv(hdfcLike)!!
        val drafts = StatementImport.buildDrafts(table, StatementImport.autoMap(table.header), 1, emptyList(), categories)
        assertEquals(4, drafts.size)

        val salary = drafts[0]
        assertEquals(TxType.INCOME, salary.type)
        assertEquals(92_000_00L, salary.amount)
        assertEquals(LocalDate.of(2026, 11, 1), salary.date)
        assertEquals(4L, salary.categoryId)

        val swiggy = drafts[1]
        assertEquals(TxType.EXPENSE, swiggy.type)
        assertEquals(640_00L, swiggy.amount)
        assertEquals("Swiggy", swiggy.title)
        assertEquals(1L, swiggy.categoryId)

        assertEquals(2L, drafts[2].categoryId) // petrol
        assertEquals(2_340_50L, drafts[3].amount)
        assertEquals(3L, drafts[3].categoryId) // LIC premium → Bills
    }

    @Test fun flagsDuplicatesAlreadyInTheAccount() {
        val table = StatementImport.parseCsv(hdfcLike)!!
        val existing = listOf(
            Transaction(title = "Swiggy", amount = 640_00, type = TxType.EXPENSE, accountId = 1, timestamp = LocalDate.of(2026, 11, 3).atTime(20, 0).millis()),
        )
        val drafts = StatementImport.buildDrafts(table, StatementImport.autoMap(table.header), 1, existing, categories)
        assertTrue(drafts[1].duplicate)
        assertEquals(1, drafts.count { it.duplicate })
        // Same amount in a different account is not a duplicate.
        val other = StatementImport.buildDrafts(table, StatementImport.autoMap(table.header), 2, existing, categories)
        assertEquals(0, other.count { it.duplicate })
    }

    @Test fun singleAmountColumnWithDrCr() {
        val csv = """
            Txn Date;Description;Amount;Dr/Cr
            2026-12-01;Rent December;18000;DR
            2026-12-02;Refund Myntra;1299.00;CR
        """.trimIndent()
        val table = StatementImport.parseCsv(csv)!!
        val m = StatementImport.autoMap(table.header)
        val d = StatementImport.buildDrafts(table, m, 1, emptyList(), categories)
        assertEquals(listOf(TxType.EXPENSE, TxType.INCOME), d.map { it.type })
        assertEquals(listOf(18_000_00L, 1_299_00L), d.map { it.amount })
    }

    @Test fun parsesCommonDateAndAmountFormats() {
        val expected = LocalDate.of(2026, 12, 5)
        listOf("05/12/2026", "5/12/2026", "05-12-2026", "05/12/26", "2026-12-05", "05 Dec 2026", "05-Dec-26", "05/12/2026 14:22:01")
            .forEach { assertEquals(it, expected, StatementImport.parseDate(it)) }
        assertEquals(1_23_456_78L to false, StatementImport.parseAmount("1,23,456.78"))
        assertEquals(500_00L to true, StatementImport.parseAmount("500.00 Dr"))
        assertEquals(250_00L to true, StatementImport.parseAmount("(250.00)"))
        assertEquals(null, StatementImport.parseAmount(""))
        assertEquals(null, StatementImport.parseAmount("0.00"))
    }

    @Test fun rejectsFilesWithoutAHeader() {
        assertEquals(null, StatementImport.parseCsv("just,some,random\ntext,without,dates"))
    }
}
