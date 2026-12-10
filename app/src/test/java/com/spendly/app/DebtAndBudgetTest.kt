package com.spendly.app

import com.spendly.app.data.Budget
import com.spendly.app.data.Debt
import com.spendly.app.data.DebtType
import com.spendly.app.data.Frequency
import com.spendly.app.data.Stats
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxType
import com.spendly.app.util.millis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DebtAndBudgetTest {
    private val now = LocalDate.now().atTime(12, 0).millis()
    private fun tx(amount: Long, type: TxType, debt: Long? = null, cat: Long? = null, excluded: Boolean = false) =
        Transaction(title = "t", amount = amount, type = type, accountId = 1, categoryId = cat, debtId = debt, timestamp = now, excluded = excluded)

    // ---------------- lend & borrow

    @Test fun borrowingItselfIsNotARepayment() {
        // Bug report: "Borrowed ₹1,500 from Rahul" (income linked to the debt) showed as fully repaid.
        val rahul = Debt(id = 2, personName = "Rahul", type = DebtType.BORROW, amount = 1_500_00)
        val txs = listOf(tx(1_500_00, TxType.INCOME, debt = 2))
        assertEquals(0L, Stats.debtPaid(rahul, txs))
        assertEquals(1_500_00L, Stats.debtRemaining(rahul, txs))
        assertFalse(Stats.debtSettled(rahul, txs))
    }

    @Test fun borrowRepaidByExpenses() {
        val rahul = Debt(id = 2, personName = "Rahul", type = DebtType.BORROW, amount = 1_500_00)
        val txs = listOf(tx(1_500_00, TxType.INCOME, debt = 2), tx(600_00, TxType.EXPENSE, debt = 2))
        assertEquals(600_00L, Stats.debtPaid(rahul, txs))
        assertEquals(900_00L, Stats.debtRemaining(rahul, txs))
        val all = txs + tx(900_00, TxType.EXPENSE, debt = 2)
        assertEquals(0L, Stats.debtRemaining(rahul, all))
        assertTrue("fully repaid counts as settled", Stats.debtSettled(rahul, all))
    }

    @Test fun lendRepaidByIncomeOnly() {
        val arun = Debt(id = 1, personName = "Arun", type = DebtType.LEND, amount = 2_000_00)
        val txs = listOf(tx(2_000_00, TxType.EXPENSE, debt = 1), tx(500_00, TxType.INCOME, debt = 1))
        assertEquals(500_00L, Stats.debtPaid(arun, txs)) // the original ₹2,000 given is NOT a repayment
        assertEquals(1_500_00L, Stats.debtRemaining(arun, txs))
    }

    @Test fun overpaymentNeverGoesNegative() {
        val d = Debt(id = 3, personName = "X", type = DebtType.LEND, amount = 100_00)
        assertEquals(0L, Stats.debtRemaining(d, listOf(tx(150_00, TxType.INCOME, debt = 3))))
    }

    // ---------------- goals

    @Test fun goalSavedIsStartPlusContributionsMinusWithdrawals() {
        val g = com.spendly.app.data.Goal(id = 7, name = "Laptop", target = 80_000_00, saved = 10_000_00, color = 0)
        val txs = listOf(
            Transaction(title = "in", amount = 5_000_00, type = TxType.EXPENSE, accountId = 1, timestamp = now, excluded = true, goalId = 7),
            Transaction(title = "in", amount = 3_000_00, type = TxType.EXPENSE, accountId = 2, timestamp = now, excluded = true, goalId = 7),
            Transaction(title = "out", amount = 1_000_00, type = TxType.INCOME, accountId = 1, timestamp = now, excluded = true, goalId = 7),
            Transaction(title = "other goal", amount = 9_999_00, type = TxType.EXPENSE, accountId = 1, timestamp = now, goalId = 8),
        )
        assertEquals(17_000_00L, Stats.goalSaved(g, txs))
        assertEquals(3, Stats.goalMoves(g, txs).size)
        // Contributions are excluded, so they never count as spending.
        assertEquals(0L, Stats.flow(txs.filter { it.goalId == 7L }).expense)
    }

    @Test fun goalSavedNeverNegative() {
        val g = com.spendly.app.data.Goal(id = 1, name = "X", target = 100_00, color = 0)
        val out = Transaction(title = "out", amount = 50_00, type = TxType.INCOME, accountId = 1, timestamp = now, goalId = 1)
        assertEquals(0L, Stats.goalSaved(g, listOf(out)))
    }

    // ---------------- budgets

    private val food = Budget(1, "Food", 8_000_00, "2", Frequency.MONTHLY, 0)
    private val everything = Budget(2, "All spending", 50_000_00, "", Frequency.MONTHLY, 0)

    @Test fun budgetCountsOnlyItsCategoriesAndSkipsExcluded() {
        val txs = listOf(
            tx(500_00, TxType.EXPENSE, cat = 2),
            tx(300_00, TxType.EXPENSE, cat = 2, excluded = true), // excluded from stats
            tx(900_00, TxType.EXPENSE, cat = 5),                  // other category
            tx(1_000_00, TxType.INCOME, cat = 2),                 // income never counts
        )
        assertEquals(500_00L, Stats.budgetSpent(food, txs))
        assertEquals(1, Stats.budgetTransactions(food, txs).size)
        assertEquals(1_400_00L, Stats.budgetSpent(everything, txs))
    }

    @Test fun categoryMapsToItsBudgetFirst() {
        assertEquals(listOf(food, everything), Stats.budgetsForCategory(2, listOf(everything, food)))
        assertEquals(listOf(everything), Stats.budgetsForCategory(9, listOf(everything, food)))
        assertEquals(listOf(everything), Stats.budgetsForCategory(null, listOf(everything, food)))
    }
}
