package com.spendly.app.data

import com.spendly.app.util.endMillis
import com.spendly.app.util.startMillis
import com.spendly.app.util.toLocalDate
import com.spendly.app.util.weekStart
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.pow

/** Pure functions computing everything the dashboards show. */
object Stats {

    fun accountBalance(acc: Account, txs: List<Transaction>, until: Long = Long.MAX_VALUE): Long {
        var b = acc.initialBalance
        for (t in txs) {
            if (t.timestamp > until) continue
            when {
                t.type == TxType.TRANSFER && t.accountId == acc.id -> b -= t.amount
                t.type == TxType.TRANSFER && t.toAccountId == acc.id -> b += t.amount
                t.accountId != acc.id -> {}
                t.type == TxType.INCOME -> b += t.amount
                t.type == TxType.EXPENSE -> b -= t.amount
            }
        }
        return b
    }

    fun totalBalance(d: AppData): Long =
        d.accounts.filter { !it.archived }.sumOf { accountBalance(it, d.transactions) }

    /** Transactions that count toward stats: non-excluded, non-transfer. */
    fun countable(txs: List<Transaction>) = txs.filter { !it.excluded && it.type != TxType.TRANSFER }

    fun inRange(txs: List<Transaction>, from: Long, to: Long) = txs.filter { it.timestamp in from..to }

    fun inMonth(txs: List<Transaction>, ym: YearMonth) = inRange(txs, ym.startMillis(), ym.endMillis())

    data class Flow(val income: Long, val expense: Long) {
        val net get() = income - expense
    }

    fun flow(txs: List<Transaction>): Flow {
        val c = countable(txs)
        return Flow(c.filter { it.type == TxType.INCOME }.sumOf { it.amount }, c.filter { it.type == TxType.EXPENSE }.sumOf { it.amount })
    }

    fun pctChange(now: Long, before: Long): Int? =
        if (before == 0L) null else (((now - before).toDouble() / before) * 100).toInt()

    /** Expense per day of month. */
    fun dailyExpense(txs: List<Transaction>, ym: YearMonth): Map<Int, Long> =
        countable(inMonth(txs, ym)).filter { it.type == TxType.EXPENSE }
            .groupBy { it.timestamp.toLocalDate().dayOfMonth }
            .mapValues { (_, l) -> l.sumOf { it.amount } }

    fun dailyExpenseByDate(txs: List<Transaction>): Map<LocalDate, Long> =
        countable(txs).filter { it.type == TxType.EXPENSE }
            .groupBy { it.timestamp.toLocalDate() }
            .mapValues { (_, l) -> l.sumOf { it.amount } }

    /** Running net (income - expense) for each day of the month; null after [upTo]. */
    fun cumulativeNet(txs: List<Transaction>, ym: YearMonth, upTo: Int = ym.lengthOfMonth()): List<Long> {
        val c = countable(inMonth(txs, ym)).groupBy { it.timestamp.toLocalDate().dayOfMonth }
        var run = 0L
        return (1..upTo).map { day ->
            c[day]?.forEach { run += if (it.type == TxType.INCOME) it.amount else -it.amount }
            run
        }
    }

    /** Running account balance across the days of a month, used for account sparklines. */
    fun balanceSeries(acc: Account, txs: List<Transaction>, ym: YearMonth, upTo: Int): List<Long> =
        (1..upTo).map { day -> accountBalance(acc, txs, ym.atDay(day).endMillis()) }

    data class CatSlice(val category: Category?, val amount: Long, val count: Int)

    fun byCategory(txs: List<Transaction>, d: AppData, type: TxType = TxType.EXPENSE): List<CatSlice> =
        countable(txs).filter { it.type == type }.groupBy { it.categoryId }
            .map { (id, l) -> CatSlice(id?.let { d.categoryById[it] }, l.sumOf { it.amount }, l.size) }
            .sortedByDescending { it.amount }

    /** Category ids a budget tracks; empty = every expense counts. */
    fun budgetCategoryIds(b: Budget): Set<Long> = b.categoryIds.split(',').mapNotNull { it.trim().toLongOrNull() }.toSet()

    /** The expenses that count toward a budget in its current period (newest first). */
    fun budgetTransactions(b: Budget, txs: List<Transaction>, today: LocalDate = LocalDate.now()): List<Transaction> {
        val (from, to) = periodRange(b.period, today)
        val ids = budgetCategoryIds(b)
        return countable(inRange(txs, from, to))
            .filter { it.type == TxType.EXPENSE && (ids.isEmpty() || it.categoryId in ids) }
            .sortedByDescending { it.timestamp }
    }

    fun budgetSpent(b: Budget, txs: List<Transaction>, today: LocalDate = LocalDate.now()): Long =
        budgetTransactions(b, txs, today).sumOf { it.amount }

    /** Budgets an expense in this category would count toward (category-specific ones first). */
    fun budgetsForCategory(categoryId: Long?, budgets: List<Budget>): List<Budget> =
        budgets.filter { categoryId != null && categoryId in budgetCategoryIds(it) } +
            budgets.filter { budgetCategoryIds(it).isEmpty() }

    fun periodRange(f: Frequency, today: LocalDate): Pair<Long, Long> = when (f) {
        Frequency.DAILY -> today.startMillis() to today.endMillis()
        Frequency.WEEKLY -> today.weekStart().startMillis() to today.weekStart().plusDays(6).endMillis()
        Frequency.MONTHLY -> YearMonth.from(today).startMillis() to YearMonth.from(today).endMillis()
        Frequency.YEARLY -> today.withDayOfYear(1).startMillis() to today.withDayOfYear(today.lengthOfYear()).endMillis()
    }

    /**
     * Amount repaid on a debt. Only linked transactions moving in the *repayment* direction count:
     * a loan you gave (LEND) is repaid by money coming back (INCOME); money you borrowed (BORROW)
     * is repaid by money going out (EXPENSE). The original lend/borrow transaction itself, which
     * moves the opposite way, is never counted as a repayment.
     */
    fun debtPaid(debt: Debt, txs: List<Transaction>): Long {
        val repaymentType = if (debt.type == DebtType.LEND) TxType.INCOME else TxType.EXPENSE
        return txs.filter { it.debtId == debt.id && it.type == repaymentType }.sumOf { it.amount }
    }

    fun debtRemaining(debt: Debt, txs: List<Transaction>): Long = (debt.amount - debtPaid(debt, txs)).coerceAtLeast(0)

    /** Settled when marked so, or fully repaid. */
    fun debtSettled(debt: Debt, txs: List<Transaction>): Boolean = debt.settled || debtRemaining(debt, txs) == 0L

    /** + means people owe you, - means you owe. */
    fun lendBorrowBalance(d: AppData): Long = d.debts.filter { !debtSettled(it, d.transactions) }.sumOf {
        val left = debtRemaining(it, d.transactions)
        if (it.type == DebtType.LEND) left else -left
    }

    data class PersonLedger(val gave: Long, val got: Long) {
        /** + = they owe you, - = you owe them, 0 = settled. */
        val balance get() = gave - got
    }

    /**
     * Running balance with a person: money you paid to/for them (expenses) minus money they paid
     * back to you (income). Transfers are ignored; "excluded" items still count, since exclusion only
     * hides them from spending stats, not from who-owes-whom.
     */
    fun personLedger(personId: Long, txs: List<Transaction>): PersonLedger {
        val mine = txs.filter { it.personId == personId && it.type != TxType.TRANSFER }
        return PersonLedger(
            gave = mine.filter { it.type == TxType.EXPENSE }.sumOf { it.amount },
            got = mine.filter { it.type == TxType.INCOME }.sumOf { it.amount },
        )
    }

    /** Contributions (EXPENSE) and withdrawals (INCOME) linked to a goal, newest first. */
    fun goalMoves(goal: Goal, txs: List<Transaction>): List<Transaction> =
        txs.filter { it.goalId == goal.id && it.type != TxType.TRANSFER }.sortedByDescending { it.timestamp }

    /** Saved = amount already saved before Pana + contributions − withdrawals (never below zero). */
    fun goalSaved(goal: Goal, txs: List<Transaction>): Long =
        (goal.saved + goalMoves(goal, txs).sumOf { if (it.type == TxType.EXPENSE) it.amount else -it.amount }).coerceAtLeast(0)

    fun emi(loan: Loan): Long {
        val r = loan.annualRate / 12 / 100
        val n = loan.tenureMonths
        if (n <= 0) return loan.principal
        if (r == 0.0) return loan.principal / n
        val p = loan.principal.toDouble()
        return (p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)).toLong()
    }

    fun loanPaid(loan: Loan, txs: List<Transaction>): Long = txs.filter { it.loanId == loan.id }.sumOf { it.amount }

    /** Consecutive days (ending yesterday or today) where spend was below the 30-day daily average. */
    fun daysUnderAverage(txs: List<Transaction>, today: LocalDate = LocalDate.now()): Int {
        val daily = dailyExpenseByDate(txs)
        val last30 = (0 until 30).map { daily[today.minusDays(it.toLong())] ?: 0L }
        val avg = last30.average()
        if (avg == 0.0) return 0
        var streak = 0
        var day = today
        while (streak < 365 && (daily[day] ?: 0L) <= avg) { streak++; day = day.minusDays(1) }
        return streak
    }

    /** 0..100 spending score: lower spending vs income and staying under budgets → higher score. */
    fun spendingScore(d: AppData, today: LocalDate = LocalDate.now()): Int {
        val f = flow(inMonth(d.transactions, YearMonth.from(today)))
        val savings = if (f.income > 0) (f.net.toDouble() / f.income).coerceIn(-1.0, 1.0) else if (f.expense > 0) -0.3 else 0.3
        val budgetsOk = if (d.budgets.isEmpty()) 0.5 else
            d.budgets.count { budgetSpent(it, d.transactions, today) <= it.limit }.toDouble() / d.budgets.size
        val streak = (daysUnderAverage(d.transactions, today).coerceAtMost(14) / 14.0)
        return ((savings + 1) / 2 * 45 + budgetsOk * 35 + streak * 20).toInt().coerceIn(0, 100)
    }

    fun nextOccurrence(from: Long, f: Frequency): Long {
        val dt = java.time.Instant.ofEpochMilli(from).atZone(com.spendly.app.util.zone)
        return when (f) {
            Frequency.DAILY -> dt.plusDays(1)
            Frequency.WEEKLY -> dt.plusWeeks(1)
            Frequency.MONTHLY -> dt.plusMonths(1)
            Frequency.YEARLY -> dt.plusYears(1)
        }.toInstant().toEpochMilli()
    }

    /** Projected net contribution of recurring items still due later this month. */
    fun upcomingThisMonth(d: AppData, ym: YearMonth): Map<Int, Long> {
        val end = ym.endMillis()
        val out = mutableMapOf<Int, Long>()
        d.recurring.filter { it.active && it.type != TxType.TRANSFER }.forEach { r ->
            var at = r.nextAt
            var guard = 0
            while (at <= end && guard++ < 62) {
                if (at >= System.currentTimeMillis()) {
                    val day = at.toLocalDate().dayOfMonth
                    out[day] = (out[day] ?: 0) + if (r.type == TxType.INCOME) r.amount else -r.amount
                }
                at = nextOccurrence(at, r.frequency)
            }
        }
        return out
    }
}
