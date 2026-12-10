package com.spendly.app.preview

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.rememberNavController
import com.spendly.app.data.Account
import com.spendly.app.data.AccountType
import com.spendly.app.data.AppData
import com.spendly.app.data.Budget
import com.spendly.app.data.Category
import com.spendly.app.data.Debt
import com.spendly.app.data.DebtType
import com.spendly.app.data.Frequency
import com.spendly.app.data.Goal
import com.spendly.app.data.Label
import com.spendly.app.data.Loan
import com.spendly.app.data.PendingSms
import com.spendly.app.data.Person
import com.spendly.app.data.Place
import com.spendly.app.data.Prefs
import com.spendly.app.data.Recurring
import com.spendly.app.data.Repository
import com.spendly.app.data.Seed
import com.spendly.app.data.Settings
import com.spendly.app.data.SpendlyDao
import com.spendly.app.data.Template
import com.spendly.app.data.ThemeMode
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxLabel
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.LocalPreviewData
import com.spendly.app.ui.components.LocalPreviewSettings
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.nav.AppShell
import com.spendly.app.ui.nav.Kinds
import com.spendly.app.ui.nav.SearchRoute
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.screens.accounts.AccountDetailScreen
import com.spendly.app.ui.screens.accounts.AccountsScreen
import com.spendly.app.ui.screens.insights.AnalyticsScreen
import com.spendly.app.ui.screens.insights.CalendarScreen
import com.spendly.app.ui.screens.manage.ManageScreen
import com.spendly.app.ui.screens.reports.ReportsScreen
import com.spendly.app.ui.screens.search.SearchScreen
import com.spendly.app.ui.screens.settings.CustomizeScreen
import com.spendly.app.ui.screens.settings.LockScreen
import com.spendly.app.ui.screens.settings.OnboardingScreen
import com.spendly.app.ui.screens.settings.SettingsScreen
import com.spendly.app.ui.screens.sms.SmsInboxScreen
import com.spendly.app.ui.screens.transaction.TransactionEditScreen
import com.spendly.app.ui.theme.SpendlyTheme
import com.spendly.app.util.Money
import com.spendly.app.util.millis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.lang.reflect.Proxy
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// ------------------------------------------------------------------ sample data

private fun cats(): List<Category> {
    val names = listOf(
        "Bills" to "receipt", "Food" to "restaurant", "Groceries" to "cart", "Transport" to "car",
        "Petrol" to "fuel", "Shopping" to "bag", "Entertainment" to "game", "Health" to "health",
        "Education" to "school", "Rent" to "home", "Travel" to "flight", "Utilities" to "bulb", "Others" to "info",
    )
    return names.mapIndexed { i, (n, ic) -> Category(i + 1L, n, ic, Seed.palette[i % Seed.palette.size], TxType.EXPENSE) } +
        listOf(Category(50, "Salary", "work", Seed.palette[1], TxType.INCOME), Category(51, "Refund", "refund", Seed.palette[3], TxType.INCOME))
}

private fun at(daysAgo: Long, h: Int, m: Int = 0) = LocalDateTime.of(LocalDate.now().minusDays(daysAgo), LocalTime.of(h, m)).millis()

fun sampleData(withPending: Boolean = false): AppData {
    val accounts = listOf(
        Account(1, "HDFC Bank", "Pavan", AccountType.BANK, 6_500_000, 0xFF1F6FEB.toInt(), "4821", sortOrder = 0),
        Account(2, "Cash", "Pavan", AccountType.CASH, 800_000, 0xFF2E9E6A.toInt(), sortOrder = 1),
        Account(3, "Axis Credit Card", "Pavan", AccountType.CREDIT_CARD, 0, 0xFF8B2E2E.toInt(), "9012", sortOrder = 2),
        Account(4, "Paytm Wallet", "Pavan", AccountType.WALLET, 150_000, 0xFF6D3FC0.toInt(), sortOrder = 3),
    )
    var id = 1L
    val tx = mutableListOf<Transaction>()
    fun t(title: String, amt: Int, type: TxType, acc: Long, cat: Long?, d: Long, h: Int, excluded: Boolean = false, person: Long? = null, place: Long? = null, to: Long? = null, src: String = "manual") {
        tx += Transaction(id++, title, amt * 100L, type, acc, to, cat, person, place, timestamp = at(d, h, (id * 7 % 60).toInt()), excluded = excluded, source = src)
    }
    val today = LocalDate.now().dayOfMonth.toLong()
    // this month
    t("Salary", 92_000, TxType.INCOME, 1, 50, today - 1, 10)
    t("Petrol", 550, TxType.EXPENSE, 3, 5, 0, 9, place = 1)
    t("Swiggy dinner", 640, TxType.EXPENSE, 4, 2, 0, 21, person = 1)
    t("Big Basket", 2_340, TxType.EXPENSE, 1, 3, 1, 18, place = 2)
    t("Electricity bill", 1_860, TxType.EXPENSE, 1, 1, 2, 11)
    t("Metro card", 500, TxType.EXPENSE, 2, 4, 3, 8)
    t("Movie – Dune 3", 900, TxType.EXPENSE, 3, 7, 4, 19, person = 1)
    t("Rent", 18_000, TxType.EXPENSE, 1, 10, (today - 1).coerceAtLeast(5), 9)
    t("Amazon headphones", 3_499, TxType.EXPENSE, 3, 6, 5, 22, src = "sms")
    t("Pharmacy", 420, TxType.EXPENSE, 2, 8, 6, 17)
    t("Udemy course", 499, TxType.EXPENSE, 3, 9, 7, 23, excluded = true)
    t("Card bill paid", 12_000, TxType.TRANSFER, 1, null, 8, 12, to = 3)
    t("Chai & snacks", 120, TxType.EXPENSE, 2, 2, 8, 16)
    t("Petrol", 650, TxType.EXPENSE, 3, 5, 9, 9)
    t("Refund – Myntra", 1_299, TxType.INCOME, 1, 51, 10, 14)
    t("Groceries", 1_780, TxType.EXPENSE, 1, 3, 11, 19)
    t("Internet", 799, TxType.EXPENSE, 1, 12, 12, 10)
    t("Arun paid back", 500, TxType.INCOME, 4, null, 1, 20, person = 1)
    t("Lent to Meera", 1_000, TxType.EXPENSE, 2, null, 6, 13, person = 2)
    t("Meera returned", 1_000, TxType.INCOME, 2, null, 2, 18, person = 2)
    // last month
    for (d in 0 until 30) {
        val back = today + d + 1
        if (d % 3 == 0) t("Food", 300 + d * 17, TxType.EXPENSE, 2, 2, back, 20)
        if (d % 5 == 0) t("Petrol", 600, TxType.EXPENSE, 3, 5, back, 9)
        if (d % 7 == 0) t("Shopping", 1_500 + d * 40, TxType.EXPENSE, 3, 6, back, 18)
    }
    t("Salary", 88_000, TxType.INCOME, 1, 50, today + 28, 10)
    t("Rent", 18_000, TxType.EXPENSE, 1, 10, today + 25, 9)
    t("Flight to Goa", 7_400, TxType.EXPENSE, 3, 11, today + 15, 7)

    return AppData(
        loaded = true,
        accounts = accounts,
        categories = cats(),
        labels = listOf(Label(1, "Trip", Seed.palette[4]), Label(2, "Office", Seed.palette[3]), Label(3, "Family", Seed.palette[6])),
        people = listOf(Person(1, "Arun"), Person(2, "Meera")),
        places = listOf(Place(1, "HP Petrol, Indiranagar"), Place(2, "BigBasket")),
        transactions = tx.sortedByDescending { it.timestamp },
        txLabels = listOf(TxLabel(7, 1), TxLabel(3, 3)),
        budgets = listOf(
            Budget(1, "Food & Dining", 8_000_00, "2", Frequency.MONTHLY, Seed.palette[2]),
            Budget(2, "Fuel", 3_000_00, "5", Frequency.MONTHLY, Seed.palette[4]),
        ),
        goals = listOf(Goal(1, "New iPhone", 80_000_00, 32_000_00, null, Seed.palette[5]), Goal(2, "Emergency fund", 3_00_000_00, 1_20_000_00, null, Seed.palette[1])),
        debts = listOf(
            Debt(1, "Arun", DebtType.LEND, 5_000_00, "Goa trip share"),
            Debt(2, "Meera", DebtType.BORROW, 2_000_00, "Concert tickets"),
        ),
        loans = listOf(Loan(1, "Car loan", "SBI", 6_00_000_00, 9.2, 60, at(400, 9))),
        recurring = listOf(Recurring(1, "Netflix", 649_00, TxType.EXPENSE, 3, 7, Frequency.MONTHLY, at(-5, 9))),
        templates = listOf(
            Template(1, "Petrol", 500_00, TxType.EXPENSE, 3, 5),
            Template(2, "Coffee", 180_00, TxType.EXPENSE, 4, 2),
            Template(3, "Metro", 60_00, TxType.EXPENSE, 2, 4),
        ),
        pendingSms = if (withPending) listOf(
            PendingSms(1, "HDFCBK", 1_249_00, TxType.EXPENSE, "4821", "Zomato", at(0, 13), "a"),
            PendingSms(2, "AXISBK", 349_00, TxType.EXPENSE, "9012", "Uber India", at(0, 9), "b"),
        ) else emptyList(),
    )
}

// Store screenshots are public: neutral sample name, recent backup (no reminder card), no SMS badge.
private val sampleSettings = Settings(
    loaded = true, userName = "Aarav", onboarded = true, theme = ThemeMode.DARK,
    lastBackupAt = System.currentTimeMillis() - 2 * 86_400_000L,
)

@Suppress("UNCHECKED_CAST")
private fun fakeDao(): SpendlyDao = Proxy.newProxyInstance(SpendlyDao::class.java.classLoader, arrayOf(SpendlyDao::class.java)) { _, m, _ ->
    if (Flow::class.java.isAssignableFrom(m.returnType)) flowOf(emptyList<Any>()) else null
} as SpendlyDao

@Composable
fun PreviewHost(dark: Boolean = true, pending: Boolean = false, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val settings = sampleSettings.copy(theme = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
    val repo = remember { Repository(ctx, fakeDao(), Prefs(ctx), CoroutineScope(Dispatchers.Unconfined), flowOf(settings)) }
    val data = remember { sampleData(pending) }
    SpendlyTheme(settings.theme) {
        CompositionLocalProvider(
            LocalRepo provides repo, LocalPreviewData provides data, LocalPreviewSettings provides settings,
            LocalMoney provides Money("INR"),
        ) {
            Surface(color = MaterialTheme.colorScheme.background) { content() }
        }
    }
}

private const val W = 412

@Preview(name = "01 Home", widthDp = W, heightDp = 2600) @Composable fun HomePreview() = PreviewHost { AppShell() }
@Preview(name = "02 Home light", widthDp = W, heightDp = 1400) @Composable fun HomeLightPreview() = PreviewHost(false) { AppShell() }
@Preview(name = "03 Accounts", widthDp = W, heightDp = 1500) @Composable fun AccountsPreview() = PreviewHost { AccountsScreen(rememberNavController()) {} }
@Preview(name = "04 Account details", widthDp = W, heightDp = 1500) @Composable fun AccountDetailPreview() = PreviewHost { AccountDetailScreen(rememberNavController(), 1) }
@Preview(name = "05 Reports", widthDp = W, heightDp = 2300) @Composable fun ReportsPreview() = PreviewHost { ReportsScreen(rememberNavController()) {} }
@Preview(name = "06 Search", widthDp = W, heightDp = 1200) @Composable fun SearchPreview() = PreviewHost { SearchScreen(rememberNavController(), SearchRoute()) {} }
@Preview(name = "07 Add transaction", widthDp = W, heightDp = 1700) @Composable fun TxPreview() = PreviewHost { TransactionEditScreen(rememberNavController(), TxEditRoute(accountId = 1)) }
@Preview(name = "08 Customize", widthDp = W, heightDp = 1700) @Composable fun CustomizePreview() = PreviewHost { CustomizeScreen(rememberNavController()) }
@Preview(name = "09 Settings", widthDp = W, heightDp = 1800) @Composable fun SettingsPreview() = PreviewHost { SettingsScreen(rememberNavController()) }
@Preview(name = "10 Analytics", widthDp = W, heightDp = 1700) @Composable fun AnalyticsPreview() = PreviewHost { AnalyticsScreen(rememberNavController()) }
@Preview(name = "11 Calendar", widthDp = W, heightDp = 1100) @Composable fun CalendarPreview() = PreviewHost { CalendarScreen(rememberNavController()) }
@Preview(name = "12 Budgets", widthDp = W, heightDp = 900) @Composable fun BudgetsPreview() = PreviewHost { ManageScreen(rememberNavController(), Kinds.BUDGETS) }
@Preview(name = "13 Lend & Borrow", widthDp = W, heightDp = 900) @Composable fun DebtsPreview() = PreviewHost { ManageScreen(rememberNavController(), Kinds.DEBTS) }
@Preview(name = "14 Loans", widthDp = W, heightDp = 700) @Composable fun LoansPreview() = PreviewHost { ManageScreen(rememberNavController(), Kinds.LOANS) }
@Preview(name = "14b People", widthDp = W, heightDp = 600) @Composable fun PeoplePreview() = PreviewHost { ManageScreen(rememberNavController(), Kinds.PEOPLE) }
@Preview(name = "15 SMS inbox", widthDp = W, heightDp = 800) @Composable fun SmsPreview() = PreviewHost(pending = true) { SmsInboxScreen(rememberNavController()) }
@Preview(name = "16 Onboarding", widthDp = W, heightDp = 1000) @Composable fun OnboardingPreview() = PreviewHost { OnboardingScreen() }
@Preview(name = "17 Lock", widthDp = W, heightDp = 860) @Composable fun LockPreview() = PreviewHost { LockScreen(null) {} }
