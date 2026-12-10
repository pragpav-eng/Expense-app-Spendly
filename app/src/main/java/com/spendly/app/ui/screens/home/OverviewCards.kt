package com.spendly.app.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.spendly.app.data.AppData
import com.spendly.app.data.DebtType
import com.spendly.app.data.HomeCard
import com.spendly.app.data.Stats
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.Dot
import com.spendly.app.ui.components.IconBadge
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.MiniWeekBars
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.ProgressPill
import com.spendly.app.ui.components.ScoreRing
import com.spendly.app.ui.components.Slice
import com.spendly.app.ui.components.Sparkline
import com.spendly.app.ui.components.StackedBar
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.nav.AccountsRoute
import com.spendly.app.ui.nav.AnalyticsRoute
import com.spendly.app.ui.nav.CalendarRoute
import com.spendly.app.ui.nav.Kinds
import com.spendly.app.ui.nav.ManageRoute
import com.spendly.app.ui.nav.ReportsRoute
import com.spendly.app.ui.nav.TrendRoute
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.fmtShort
import com.spendly.app.util.weekStart
import java.time.LocalDate
import java.time.YearMonth

private val cardIcons: Map<HomeCard, ImageVector> = mapOf(
    HomeCard.BUDGETS to Icons.Rounded.Savings,
    HomeCard.ASSETS to Icons.Rounded.Diamond,
    HomeCard.BILL_SPLITTER to Icons.AutoMirrored.Rounded.CallSplit,
    HomeCard.LEND_BORROW to Icons.Rounded.CurrencyExchange,
    HomeCard.GOALS to Icons.Rounded.TrackChanges,
    HomeCard.LABELS to Icons.AutoMirrored.Rounded.Label,
    HomeCard.ANALYTICS to Icons.Rounded.Insights,
    HomeCard.RECURRING to Icons.Rounded.Repeat,
    HomeCard.CATEGORIES to Icons.Rounded.Category,
    HomeCard.WEEKLY to Icons.Rounded.DateRange,
    HomeCard.LAST_30_DAYS to Icons.AutoMirrored.Rounded.ShowChart,
    HomeCard.PLACES to Icons.Rounded.Place,
    HomeCard.PEOPLE to Icons.Rounded.People,
    HomeCard.SPENDING_HABITS to Icons.Rounded.Psychology,
    HomeCard.ACCOUNTS to Icons.Rounded.AccountBalanceWallet,
    HomeCard.REPORTS to Icons.Rounded.Assessment,
    HomeCard.LOANS to Icons.Rounded.AccountBalance,
)

fun homeCardIcon(c: HomeCard) = cardIcons[c] ?: Icons.Rounded.Insights

/** Bento sizing: some cards are full-width heroes, simple counters collapse into a chip strip. */
enum class TileSize { WIDE, SMALL, CHIP }

fun tileSize(c: HomeCard) = when (c) {
    HomeCard.SPENDING_HABITS, HomeCard.LAST_30_DAYS, HomeCard.CATEGORIES -> TileSize.WIDE
    HomeCard.LABELS, HomeCard.PLACES, HomeCard.PEOPLE -> TileSize.CHIP
    else -> TileSize.SMALL
}

/** Each tile gets its own accent so the grid reads like a colourful bento box. */
@Composable
private fun accent(c: HomeCard): Color {
    val f = LocalFinance.current
    val cs = MaterialTheme.colorScheme
    return when (c) {
        HomeCard.BUDGETS, HomeCard.WEEKLY -> cs.primary
        HomeCard.LEND_BORROW, HomeCard.ACCOUNTS -> cs.tertiary
        HomeCard.GOALS, HomeCard.ASSETS -> f.income
        HomeCard.ANALYTICS, HomeCard.REPORTS -> f.expense
        HomeCard.LOANS, HomeCard.RECURRING -> f.warn
        HomeCard.BILL_SPLITTER -> Color(0xFFB69CFF)
        else -> cs.primary
    }
}

private fun target(card: HomeCard): Any = when (card) {
    HomeCard.BUDGETS -> ManageRoute(Kinds.BUDGETS)
    HomeCard.ASSETS -> ManageRoute(Kinds.ASSETS)
    HomeCard.BILL_SPLITTER -> ManageRoute(Kinds.SPLITS)
    HomeCard.LEND_BORROW -> ManageRoute(Kinds.DEBTS)
    HomeCard.GOALS -> ManageRoute(Kinds.GOALS)
    HomeCard.LABELS -> ManageRoute(Kinds.LABELS)
    HomeCard.ANALYTICS, HomeCard.SPENDING_HABITS -> AnalyticsRoute
    HomeCard.RECURRING -> ManageRoute(Kinds.RECURRING)
    HomeCard.CATEGORIES -> ManageRoute(Kinds.CATEGORIES)
    HomeCard.WEEKLY -> CalendarRoute
    HomeCard.LAST_30_DAYS -> TrendRoute
    HomeCard.PLACES -> ManageRoute(Kinds.PLACES)
    HomeCard.PEOPLE -> ManageRoute(Kinds.PEOPLE)
    HomeCard.ACCOUNTS -> AccountsRoute
    HomeCard.REPORTS -> ReportsRoute
    HomeCard.LOANS -> ManageRoute(Kinds.LOANS)
}

@Composable
private fun Tile(card: HomeCard, nav: NavController, modifier: Modifier, height: Int, content: @Composable ColumnScope.(Color) -> Unit) {
    val a = accent(card)
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = { nav.navigate(target(card)) },
        modifier = modifier.height(height.dp),
        shape = RoundedCornerShape(26.dp),
        color = androidx.compose.ui.graphics.lerp(cs.surfaceContainer, a, if (LocalFinance.current.dark) 0.07f else 0.10f),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(homeCardIcon(card), a, 34.dp, 11.dp)
                Spacer(Modifier.width(10.dp))
                // Shrink to fit, never scroll: a moving title in a small tile looks broken mid-animation.
                com.spendly.app.ui.components.FitText(card.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), minFontSize = 11.sp, marquee = false)
            }
            content(a)
        }
    }
}

/** A compact counter tile (half width). */
@Composable
fun SmallTile(card: HomeCard, data: AppData, nav: NavController, modifier: Modifier = Modifier) {
    val fin = LocalFinance.current
    val cs = MaterialTheme.colorScheme
    val money = LocalMoney.current
    val today = LocalDate.now()
    val ym = YearMonth.now()
    Tile(card, nav, modifier, 156) { a ->
        Spacer(Modifier.weight(1f))
        when (card) {
            HomeCard.BUDGETS -> {
                val b = data.budgets.firstOrNull()
                if (b == null) Big("0", "budgets") else {
                    val spent = Stats.budgetSpent(b, data.transactions, today)
                    val p = if (b.limit > 0) spent.toFloat() / b.limit else 0f
                    Caption(b.name)
                    MoneyText(b.limit - spent, compact = true, style = MaterialTheme.typography.titleLarge, color = if (p > 1) fin.expense else cs.onSurface)
                    Caption("left of ${money.compact(b.limit)}")
                    Spacer(Modifier.height(6.dp))
                    ProgressPill(p, if (p > 1f) fin.expense else a, height = 6.dp)
                }
            }
            HomeCard.ASSETS -> { Caption("${data.assets.size} assets"); MoneyText(data.assets.sumOf { it.value }, compact = true, style = MaterialTheme.typography.headlineSmall, color = a) }
            HomeCard.BILL_SPLITTER -> {
                val open = data.splitShares.filter { !it.settled }
                Caption("${open.size} unsettled shares")
                MoneyText(open.sumOf { it.amount }, compact = true, style = MaterialTheme.typography.headlineSmall, color = a)
            }
            HomeCard.LEND_BORROW -> {
                val active = data.debts.filter { !Stats.debtSettled(it, data.transactions) }
                // Show both directions: a net "₹0" when someone owes you and you owe someone else hides both facts.
                val owedToYou = active.filter { it.type == DebtType.LEND }.sumOf { Stats.debtRemaining(it, data.transactions) }
                val youOwe = active.filter { it.type == DebtType.BORROW }.sumOf { Stats.debtRemaining(it, data.transactions) }
                if (active.isEmpty()) { Big("0", "open"); Caption("Nothing lent or borrowed") } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MoneyText(owedToYou, compact = true, style = MaterialTheme.typography.titleLarge, color = fin.income, modifier = Modifier.weight(1f, false))
                        Caption("  owed to you")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MoneyText(youOwe, compact = true, style = MaterialTheme.typography.titleLarge, color = fin.expense, modifier = Modifier.weight(1f, false))
                        Caption("  you owe")
                    }
                }
            }
            HomeCard.GOALS -> {
                val g = data.goals.firstOrNull()
                if (g == null) Big("0", "goals") else {
                    val p = if (g.target > 0) Stats.goalSaved(g, data.transactions).toFloat() / g.target else 0f
                    Caption(g.name)
                    Text("${(p * 100).toInt()}%", style = MaterialTheme.typography.headlineSmall.merge(com.spendly.app.ui.theme.MoneyStyle), color = a)
                    Spacer(Modifier.height(6.dp))
                    ProgressPill(p, g.color.asColor(), height = 6.dp)
                }
            }
            HomeCard.ANALYTICS -> {
                val cur = Stats.flow(Stats.inMonth(data.transactions, ym)).expense
                val prev = Stats.flow(Stats.inMonth(data.transactions, ym.minusMonths(1))).expense
                Caption("Spent this month")
                MoneyText(cur, compact = true, style = MaterialTheme.typography.headlineSmall, color = a)
                Stats.pctChange(cur, prev)?.let {
                    Text("${if (it >= 0) "▲" else "▼"} ${kotlin.math.abs(it)}% vs last", style = MaterialTheme.typography.labelMedium, color = if (it <= 0) fin.income else fin.expense)
                }
            }
            HomeCard.RECURRING -> {
                val active = data.recurring.filter { it.active }
                Big("${active.size}", "active")
                active.firstOrNull()?.let { Caption("Next ${it.title} · ${it.nextAt.fmtShort()}") }
            }
            HomeCard.WEEKLY -> {
                val start = today.weekStart()
                val daily = remember(data.transactions) { Stats.dailyExpenseByDate(data.transactions) }
                val vals = (0..6).map { daily[start.plusDays(it.toLong())] ?: 0L }
                MoneyText(vals.sum(), compact = true, style = MaterialTheme.typography.titleMedium)
                MiniWeekBars(vals, a, Modifier.fillMaxWidth().height(62.dp))
            }
            HomeCard.ACCOUNTS -> {
                val t = Stats.totalBalance(data)
                Caption("${data.accounts.size} accounts")
                MoneyText(t, compact = true, style = MaterialTheme.typography.headlineSmall, color = if (t < 0) fin.expense else a)
            }
            HomeCard.REPORTS -> {
                val m = Stats.inMonth(data.transactions, ym)
                Big("${m.size}", "transactions")
                Caption("${ym.month.name.lowercase().replaceFirstChar { it.uppercase() }} report")
            }
            HomeCard.LOANS -> {
                if (data.loans.isEmpty()) { Big("0", "loans"); Caption("No active loans") } else {
                    val out = data.loans.sumOf { (Stats.emi(it) * it.tenureMonths - Stats.loanPaid(it, data.transactions)).coerceAtLeast(0) }
                    Caption("${data.loans.size} active · EMI ${money.compact(data.loans.sumOf { Stats.emi(it) })}")
                    MoneyText(out, compact = true, style = MaterialTheme.typography.headlineSmall, color = a)
                }
            }
            else -> {}
        }
    }
}

/** Full-width hero tiles. */
@Composable
fun WideTile(card: HomeCard, data: AppData, nav: NavController) {
    val fin = LocalFinance.current
    val cs = MaterialTheme.colorScheme
    val ym = YearMonth.now()
    val today = LocalDate.now()
    when (card) {
        HomeCard.SPENDING_HABITS -> Tile(card, nav, Modifier.fillMaxWidth(), 150) { a ->
            val score = remember(data) { Stats.spendingScore(data) }
            val streak = remember(data.transactions) { Stats.daysUnderAverage(data.transactions) }
            val c = if (score >= 60) fin.income else if (score >= 35) fin.warn else fin.expense
            val hasActivity = remember(data.transactions) { Stats.countable(Stats.inMonth(data.transactions, ym)).isNotEmpty() }
            Spacer(Modifier.weight(1f))
            // No data yet: don't judge an empty month ("Spending running hot" with ₹0 spent was wrong).
            if (!hasActivity) {
                Text("No score yet", style = MaterialTheme.typography.titleMedium)
                Text("Add a few transactions this month to see your spending score.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                return@Tile
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScoreRing(score, c, Modifier.size(72.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when { score >= 70 -> "Saving like a pro"; score >= 50 -> "On track this month"; score >= 35 -> "Spending running hot"; else -> "Over your income" },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(16.dp), tint = fin.warn)
                        Text(
                            if (streak > 0) " $streak-day streak under your daily average" else " Spend below your daily average to start a streak",
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        HomeCard.LAST_30_DAYS -> Tile(card, nav, Modifier.fillMaxWidth(), 170) { a ->
            val from = today.minusDays(29)
            val daily = remember(data.transactions) { Stats.dailyExpenseByDate(data.transactions) }
            val vals = (0..29).map { daily[from.plusDays(it.toLong())] ?: 0L }
            val prevVals = (30..59).sumOf { daily[today.minusDays(it.toLong())] ?: 0L }
            var run = 0L
            val cumulative = vals.map { run += it; run }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.width(120.dp)) {
                    MoneyText(vals.sum(), compact = true, style = MaterialTheme.typography.headlineSmall)
                    Stats.pctChange(vals.sum(), prevVals)?.let {
                        Text("${if (it >= 0) "▲" else "▼"} ${kotlin.math.abs(it)}% vs prior 30d", style = MaterialTheme.typography.labelMedium, color = if (it <= 0) fin.income else fin.expense)
                    }
                }
                Sparkline(cumulative, a, Modifier.weight(1f).height(84.dp))
            }
        }
        HomeCard.CATEGORIES -> Tile(card, nav, Modifier.fillMaxWidth(), 150) { _ ->
            val top = remember(data.transactions) { Stats.byCategory(Stats.inMonth(data.transactions, ym), data).take(4) }
            Spacer(Modifier.weight(1f))
            if (top.isEmpty()) Caption("No spending yet this month") else {
                StackedBar(top.map { Slice(it.amount, it.category?.color?.asColor() ?: cs.outline) })
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    top.forEach { s ->
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Dot(s.category?.color?.asColor() ?: cs.outline)
                                Text(" ${s.category?.name ?: "Other"}", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            MoneyText(s.amount, compact = true, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        else -> SmallTile(card, data, nav, Modifier.fillMaxWidth())
    }
}

/** Horizontal strip of tiny counters (labels, places, people). */
@Composable
fun StatChipStrip(cards: List<HomeCard>, data: AppData, nav: NavController) {
    val cs = MaterialTheme.colorScheme
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(cards) { c ->
            val (n, sub) = when (c) {
                HomeCard.LABELS -> data.labels.size to data.labels.take(2).joinToString(" · ") { "#" + it.name.lowercase() }
                HomeCard.PLACES -> data.places.size to "places"
                HomeCard.PEOPLE -> data.people.size to "people"
                else -> 0 to ""
            }
            Surface(onClick = { nav.navigate(target(c)) }, shape = RoundedCornerShape(20.dp), color = cs.surfaceContainer) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(homeCardIcon(c), null, Modifier.size(18.dp), tint = cs.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("$n", style = MaterialTheme.typography.titleMedium.merge(com.spendly.app.ui.theme.MoneyStyle))
                    Spacer(Modifier.width(6.dp))
                    Text(if (c == HomeCard.LABELS) sub.ifBlank { "labels" } else sub, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Big(value: String, label: String) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(value, style = MaterialTheme.typography.headlineMedium.merge(com.spendly.app.ui.theme.MoneyStyle))
        Text(" $label", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 5.dp))
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Suppress("unused") private fun keepTxType() = TxType.EXPENSE
@Suppress("unused") @Composable private fun keepBox() = Box {}
