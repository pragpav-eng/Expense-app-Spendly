package com.spendly.app

import com.spendly.app.data.Account
import com.spendly.app.data.AccountType
import com.spendly.app.data.Asset
import com.spendly.app.data.BackupData
import com.spendly.app.data.Budget
import com.spendly.app.data.Category
import com.spendly.app.data.Debt
import com.spendly.app.data.DebtType
import com.spendly.app.data.Frequency
import com.spendly.app.data.Goal
import com.spendly.app.data.Label
import com.spendly.app.data.Loan
import com.spendly.app.data.Person
import com.spendly.app.data.Place
import com.spendly.app.data.Recurring
import com.spendly.app.data.SplitBill
import com.spendly.app.data.SplitShare
import com.spendly.app.data.Template
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxLabel
import com.spendly.app.data.TxType
import com.spendly.app.security.BackupCrypto
import kotlinx.serialization.json.Json
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

/**
 * Not a real test: writes a password-protected Pana backup full of realistic demo data
 * (about 6 weeks of an Indian salaried user's money life) for manual testing on a phone.
 *
 *   PANA_DEMO_OUT=C:/path/pana-demo.pana  ./gradlew testPlayDebugUnitTest --tests "*DemoBackupGenerator*"
 *
 * Restore it in the app with the password "pana1234". Skipped unless PANA_DEMO_OUT is set.
 */
class DemoBackupGenerator {

    @Test fun generate() {
        val out = System.getenv("PANA_DEMO_OUT")
        assumeTrue("set PANA_DEMO_OUT to generate the demo backup", !out.isNullOrBlank())
        val backup = build(LocalDate.now())
        val json = Json { encodeDefaults = true }.encodeToString(BackupData.serializer(), backup)
        File(out!!).writeBytes(BackupCrypto.encrypt(json.toByteArray(), "pana1234".toCharArray()))
        println("Demo backup: ${backup.transactions.size} transactions → $out")
    }

    private val zone = ZoneId.systemDefault()
    private fun at(d: LocalDate, h: Int, m: Int = 0) = LocalDateTime.of(d, LocalTime.of(h, m)).atZone(zone).toInstant().toEpochMilli()
    private fun c(hex: Long) = hex.toInt()

    fun build(today: LocalDate): BackupData {
        val rnd = Random(42) // deterministic: same data every time

        // ---------- accounts
        val hdfc = 1L; val cash = 2L; val icici = 3L; val paytm = 4L; val sbi = 5L
        val accounts = listOf(
            Account(hdfc, "HDFC Savings", "Aarav", AccountType.BANK, 42_500_00, c(0xFF1F6FEB), "4821", sortOrder = 0),
            Account(cash, "Cash", "", AccountType.CASH, 3_000_00, c(0xFF2E9E6A), sortOrder = 1),
            Account(icici, "ICICI Credit Card", "", AccountType.CREDIT_CARD, 0, c(0xFF8B2E2E), "9012", sortOrder = 2),
            Account(paytm, "Paytm Wallet", "", AccountType.WALLET, 800_00, c(0xFF6D3FC0), sortOrder = 3),
            Account(sbi, "SBI Savings", "", AccountType.BANK, 1_20_000_00, c(0xFF0F766E), "3307", sortOrder = 4),
        )

        // ---------- categories (same set as a fresh install)
        val p = listOf(0xFF4FD1C5, 0xFFC6F36B, 0xFFFF7A6B, 0xFF8AB4FF, 0xFFFFC46B, 0xFFB69CFF, 0xFFFF8FC7, 0xFF6BE3FF, 0xFF7CE3B1, 0xFFFFA26B, 0xFFA3B8C2, 0xFFE8E36B).map { it.toInt() }
        val expenseCats = listOf(
            "Bills" to "receipt", "Food" to "restaurant", "Groceries" to "cart", "Transport" to "car",
            "Petrol" to "fuel", "Shopping" to "bag", "Entertainment" to "game", "Health" to "health",
            "Education" to "school", "Rent" to "home", "Travel" to "flight", "Utilities" to "bulb",
            "Subscriptions" to "sub", "Others" to "info",
        )
        val incomeCats = listOf("Salary" to "work", "Interest" to "savings", "Gifts" to "gift", "Refund" to "refund")
        val categories = expenseCats.mapIndexed { i, (n, ic) -> Category(i + 1L, n, ic, p[i % p.size], TxType.EXPENSE) } +
            incomeCats.mapIndexed { i, (n, ic) -> Category(101L + i, n, ic, p[(i + 1) % p.size], TxType.INCOME) }
        fun cat(name: String) = categories.first { it.name == name }.id

        val labels = listOf(Label(1, "Trip", p[4]), Label(2, "Office", p[3]), Label(3, "Family", p[6]), Label(4, "Weekend", p[1]))
        val people = listOf(Person(1, "Arun"), Person(2, "Meera"), Person(3, "Rahul"))
        val places = listOf(Place(1, "Indiranagar"), Place(2, "BigBasket"), Place(3, "HP Petrol, HSR"), Place(4, "Phoenix Mall"), Place(5, "Office canteen"))

        // ---------- transactions
        val txs = mutableListOf<Transaction>()
        val txLabels = mutableListOf<TxLabel>()
        var id = 1L
        fun tx(
            title: String, amount: Long, type: TxType, acc: Long, catName: String?, day: LocalDate, h: Int, m: Int = rnd.nextInt(0, 59),
            to: Long? = null, person: Long? = null, place: Long? = null, debt: Long? = null, loan: Long? = null,
            excluded: Boolean = false, labelIds: List<Long> = emptyList(), note: String = "", source: String = "manual",
            goal: Long? = null,
        ) {
            if (day.isAfter(today)) return
            val tid = id++
            txs += Transaction(
                tid, title, amount * 100, type, acc, to, catName?.let { cat(it) }, person, place, debt, loan, note,
                at(day, h, m), excluded, "", source, goal,
            )
            labelIds.forEach { txLabels += TxLabel(tid, it) }
        }

        val start = today.minusDays(44)
        var d = start
        while (!d.isAfter(today)) {
            val dow = d.dayOfWeek.value // 1 = Monday
            val weekend = dow >= 6
            // Daily small spends
            if (!weekend) tx(listOf("Chai & snacks", "Office canteen lunch", "Coffee").random(rnd), listOf(30L, 120L, 160L, 90L).random(rnd), TxType.EXPENSE, cash, "Food", d, 16, place = 5)
            if (!weekend && rnd.nextInt(3) == 0) tx(listOf("Metro", "Uber to office", "Rapido").random(rnd), listOf(60L, 240L, 110L).random(rnd), TxType.EXPENSE, paytm, "Transport", d, 9)
            // Food delivery 3-4 times a week
            if (rnd.nextInt(7) < 3) tx(listOf("Swiggy", "Zomato", "Swiggy Instamart").random(rnd), (180..780).random(rnd).toLong(), TxType.EXPENSE, icici, "Food", d, 21, labelIds = if (weekend) listOf(4) else emptyList())
            // Groceries every Saturday
            if (dow == 6) tx("BigBasket groceries", (1_400..2_900).random(rnd).toLong(), TxType.EXPENSE, hdfc, "Groceries", d, 11, place = 2, labelIds = listOf(3))
            // Petrol every ~5 days
            if (d.dayOfYear % 5 == 0) tx("Petrol", listOf(500L, 600L, 700L).random(rnd), TxType.EXPENSE, icici, "Petrol", d, 8, place = 3)
            // Weekend outings
            if (dow == 7 && rnd.nextBoolean()) tx(listOf("Movie – PVR", "Bowling with friends", "Cafe brunch").random(rnd), (450..1_300).random(rnd).toLong(), TxType.EXPENSE, icici, "Entertainment", d, 18, place = 4, labelIds = listOf(4))

            // Monthly items
            when (d.dayOfMonth) {
                1 -> {
                    tx("Salary – Acme Technologies", 92_000, TxType.INCOME, hdfc, "Salary", d, 10)
                    tx("Rent – ${d.month.name.lowercase().replaceFirstChar { it.uppercase() }}", 18_000, TxType.EXPENSE, hdfc, "Rent", d, 11)
                }
                3 -> tx("ATM withdrawal", 4_000, TxType.TRANSFER, hdfc, null, d, 19, to = cash)
                5 -> {
                    tx("Bike loan EMI", 4_172, TxType.EXPENSE, hdfc, "Bills", d, 9, loan = 1)
                    tx("SIP – Index fund", 5_000, TxType.TRANSFER, hdfc, null, d, 9, 30, to = sbi, note = "Monthly investment")
                }
                7 -> tx("Electricity bill – BESCOM", (1_400..2_100).random(rnd).toLong(), TxType.EXPENSE, hdfc, "Utilities", d, 20)
                8 -> tx("Airtel broadband", 799, TxType.EXPENSE, hdfc, "Utilities", d, 12)
                10 -> tx("Netflix", 649, TxType.EXPENSE, icici, "Subscriptions", d, 6, source = "recurring")
                12 -> tx("Spotify", 119, TxType.EXPENSE, icici, "Subscriptions", d, 6)
                15 -> tx("Paytm wallet top-up", 1_000, TxType.TRANSFER, hdfc, null, d, 13, to = paytm)
                18 -> tx("ICICI card bill payment", 14_500, TxType.TRANSFER, hdfc, null, d, 10, to = icici)
                20 -> tx("Gym membership", 1_500, TxType.EXPENSE, hdfc, "Health", d, 7)
                25 -> tx("Mobile recharge", 349, TxType.EXPENSE, paytm, "Utilities", d, 14)
                28 -> tx("Savings interest", 412, TxType.INCOME, sbi, "Interest", d, 2)
            }
            d = d.plusDays(1)
        }

        // One-off events across the period
        val t = today
        tx("Amazon – Noise earbuds", 2_499, TxType.EXPENSE, icici, "Shopping", t.minusDays(26), 22)
        tx("Myntra – jacket", 1_899, TxType.EXPENSE, icici, "Shopping", t.minusDays(17), 21)
        tx("Myntra refund", 1_899, TxType.INCOME, icici, "Refund", t.minusDays(11), 15)
        tx("Pharmacy – Apollo", 640, TxType.EXPENSE, cash, "Health", t.minusDays(21), 19)
        tx("Doctor consultation", 800, TxType.EXPENSE, hdfc, "Health", t.minusDays(21), 18)
        tx("Udemy – Kotlin course", 499, TxType.EXPENSE, icici, "Education", t.minusDays(14), 23)
        tx("Birthday gift from Mom", 5_000, TxType.INCOME, hdfc, "Gifts", t.minusDays(30), 12, labelIds = listOf(3))
        tx("Diwali sweets for office", 1_250, TxType.EXPENSE, cash, "Others", t.minusDays(38), 17, labelIds = listOf(2))
        tx("Team lunch (reimbursable)", 2_300, TxType.EXPENSE, icici, "Food", t.minusDays(9), 14, excluded = true, labelIds = listOf(2), note = "Office will reimburse")
        // Goa trip weekend
        tx("Flight to Goa", 6_480, TxType.EXPENSE, icici, "Travel", t.minusDays(19), 6, labelIds = listOf(1))
        tx("Goa – beach shack dinner", 3_600, TxType.EXPENSE, icici, "Food", t.minusDays(18), 21, person = 1, labelIds = listOf(1), note = "Split 4 ways")
        tx("Goa – scooter rental", 900, TxType.EXPENSE, cash, "Transport", t.minusDays(17), 10, labelIds = listOf(1))
        tx("Goa – hotel", 5_400, TxType.EXPENSE, hdfc, "Travel", t.minusDays(17), 12, labelIds = listOf(1))
        // People: lend / borrow and repayments
        tx("Lent to Arun", 2_000, TxType.EXPENSE, hdfc, null, t.minusDays(24), 20, person = 1, debt = 1)
        tx("Arun paid back", 500, TxType.INCOME, paytm, null, t.minusDays(6), 19, person = 1, debt = 1)
        tx("Movie tickets for Meera", 700, TxType.EXPENSE, icici, "Entertainment", t.minusDays(13), 18, person = 2)
        tx("Meera returned", 700, TxType.INCOME, paytm, null, t.minusDays(12), 9, person = 2)
        tx("Borrowed from Rahul", 1_500, TxType.INCOME, cash, null, t.minusDays(8), 13, person = 3, debt = 2)

        // Goal contributions / withdrawal (excluded from stats, linked to the goal)
        tx("Added to Emergency fund", 5_000, TxType.EXPENSE, hdfc, null, t.minusDays(40), 10, excluded = true, source = "goal", goal = 1)
        tx("Added to Emergency fund", 5_000, TxType.EXPENSE, hdfc, null, t.minusDays(9), 10, excluded = true, source = "goal", goal = 1)
        tx("Added to New laptop", 8_000, TxType.EXPENSE, sbi, null, t.minusDays(20), 18, excluded = true, source = "goal", goal = 3)
        tx("Added to Bali trip", 2_500, TxType.EXPENSE, paytm, null, t.minusDays(4), 21, excluded = true, source = "goal", goal = 2)
        tx("Withdrew from New laptop", 1_000, TxType.INCOME, sbi, null, t.minusDays(2), 12, excluded = true, source = "goal", goal = 3)

        // ---------- planning
        val budgets = listOf(
            Budget(1, "Food & Dining", 8_000_00, "${cat("Food")}", Frequency.MONTHLY, p[2]),
            Budget(2, "Groceries", 7_000_00, "${cat("Groceries")}", Frequency.MONTHLY, p[0]),
            Budget(3, "Fuel", 3_000_00, "${cat("Petrol")}", Frequency.MONTHLY, p[4]),
            Budget(4, "Shopping & fun", 6_000_00, "${cat("Shopping")},${cat("Entertainment")}", Frequency.MONTHLY, p[5]),
        )
        val goals = listOf(
            Goal(1, "Emergency fund", 1_00_000_00, 38_000_00, null, p[1]),
            Goal(2, "Bali trip", 60_000_00, 12_500_00, at(today.plusMonths(5), 12), p[7]),
            Goal(3, "New laptop", 85_000_00, 51_000_00, at(today.plusMonths(2), 12), p[3]),
        )
        val debts = listOf(
            Debt(1, "Arun", DebtType.LEND, 2_000_00, "Concert tickets", at(t.minusDays(24), 20)),
            Debt(2, "Rahul", DebtType.BORROW, 1_500_00, "Cash for cab", at(t.minusDays(8), 13)),
        )
        val loans = listOf(Loan(1, "Bike loan", "HDFC Bank", 90_000_00, 10.5, 24, at(today.minusMonths(7).withDayOfMonth(5), 9)))
        val recurring = listOf(
            Recurring(1, "Netflix", 649_00, TxType.EXPENSE, icici, cat("Subscriptions"), Frequency.MONTHLY, at(nextDay(today, 10), 6)),
            Recurring(2, "Rent", 18_000_00, TxType.EXPENSE, hdfc, cat("Rent"), Frequency.MONTHLY, at(nextDay(today, 1), 11)),
            Recurring(3, "Salary", 92_000_00, TxType.INCOME, hdfc, cat("Salary"), Frequency.MONTHLY, at(nextDay(today, 1), 10)),
        )
        val templates = listOf(
            Template(1, "Petrol", 500_00, TxType.EXPENSE, icici, cat("Petrol")),
            Template(2, "Chai", 30_00, TxType.EXPENSE, cash, cat("Food")),
            Template(3, "Metro", 60_00, TxType.EXPENSE, paytm, cat("Transport")),
            Template(4, "Swiggy", 350_00, TxType.EXPENSE, icici, cat("Food")),
        )
        val assets = listOf(
            Asset(1, "Gold (20 g)", "Gold", 1_40_000_00, "Mom's gift"),
            Asset(2, "SBI Fixed Deposit", "FD", 50_000_00, "Matures Aug 2027"),
            Asset(3, "Index fund", "Mutual Funds", 78_500_00),
        )
        val splitBills = listOf(SplitBill(1, "Goa beach shack dinner", 3_600_00, at(t.minusDays(18), 21)))
        val splitShares = listOf(
            SplitShare(1, 1, "Me", 900_00, true), SplitShare(2, 1, "Arun", 900_00, false),
            SplitShare(3, 1, "Meera", 900_00, true), SplitShare(4, 1, "Rahul", 900_00, false),
        )

        return BackupData(
            accounts = accounts, categories = categories, labels = labels, people = people, places = places,
            transactions = txs, txLabels = txLabels, budgets = budgets, goals = goals, debts = debts, loans = loans,
            recurring = recurring, templates = templates, assets = assets, splitBills = splitBills, splitShares = splitShares,
        )
    }

    /** Next date (after today) falling on the given day of month. */
    private fun nextDay(today: LocalDate, dayOfMonth: Int): LocalDate {
        val thisMonth = today.withDayOfMonth(dayOfMonth.coerceAtMost(today.lengthOfMonth()))
        return if (thisMonth.isAfter(today)) thisMonth else today.plusMonths(1).withDayOfMonth(dayOfMonth)
    }
}
