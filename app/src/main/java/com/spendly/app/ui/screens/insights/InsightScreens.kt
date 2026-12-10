package com.spendly.app.ui.screens.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.data.Stats
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.BarChart
import com.spendly.app.ui.components.CalendarHeatmap
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.ScoreRing
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.SpendlyCard
import com.spendly.app.ui.components.TransactionRow
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.screens.home.TrendCard
import com.spendly.app.ui.screens.reports.CategoryBreakdown
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.fmt
import com.spendly.app.util.fmtFull
import com.spendly.app.util.fmtShort
import com.spendly.app.util.toLocalDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(nav: NavController) {
    val data = appData()
    val money = LocalMoney.current
    var ym by rememberSaveable { mutableStateOf(YearMonth.now()) }
    var day by rememberSaveable { mutableStateOf<Int?>(LocalDate.now().dayOfMonth) }
    val daily = remember(data.transactions, ym) { Stats.dailyExpense(data.transactions, ym) }
    val dayTx = remember(data.transactions, ym, day) {
        day?.let { d -> data.transactions.filter { it.timestamp.toLocalDate() == ym.atDay(d.coerceAtMost(ym.lengthOfMonth())) } }.orEmpty()
    }
    ScreenScaffold("Calendar heatmap", { nav.popBackStack() }, bottomBar = {
        day?.let { d ->
            val epoch = ym.atDay(d.coerceAtMost(ym.lengthOfMonth())).toEpochDay()
            com.spendly.app.ui.components.ContextAddBar(
                "Add expense on ${ym.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} $d",
                { nav.navigate(TxEditRoute(type = "EXPENSE", epochDay = epoch)) },
            )
        }
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SpendlyCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { ym = ym.minusMonths(1); day = null }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous") }
                        Text(ym.fmt(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        IconButton(onClick = { ym = ym.plusMonths(1); day = null }, enabled = ym < YearMonth.now()) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next") }
                    }
                    Spacer(Modifier.height(8.dp))
                    CalendarHeatmap(ym, daily, selected = day, onDay = { day = it })
                    Spacer(Modifier.height(12.dp))
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text("Month total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(daily.values.sum())
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Days with spend", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${daily.size} / ${ym.lengthOfMonth()}", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            day?.let { d ->
                item {
                    Text(
                        ym.atDay(d.coerceAtMost(ym.lengthOfMonth())).fmtFull() + " · " + money.format(daily[d] ?: 0),
                        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                    )
                }
            }
            if (day != null && dayTx.isEmpty()) item { Text("No transactions on this day", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp)) }
            if (dayTx.isNotEmpty()) item {
                androidx.compose.material3.Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column { dayTx.forEach { tx -> TransactionRow(tx, data) { nav.navigate(TxEditRoute(id = tx.id)) } } }
                }
            }
        }
    }
}

@Composable
fun TrendScreen(nav: NavController) {
    val data = appData()
    val fin = LocalFinance.current
    val months = remember { (5 downTo 0).map { YearMonth.now().minusMonths(it.toLong()) } }
    val flows = remember(data.transactions) { months.map { Stats.flow(Stats.inMonth(data.transactions, it)) } }
    ScreenScaffold("Trend", { nav.popBackStack() }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { TrendCard(data, onClick = null, tall = true) }
            item {
                SpendlyCard {
                    Text("Expenses · last 6 months", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    BarChart(flows.map { it.expense }, months.map { it.month.name.take(3) }, fin.expense, Modifier.fillMaxWidth().height(170.dp), highlight = 5)
                }
            }
            item {
                SpendlyCard {
                    Text("Income · last 6 months", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    BarChart(flows.map { it.income }, months.map { it.month.name.take(3) }, fin.income, Modifier.fillMaxWidth().height(170.dp), highlight = 5)
                }
            }
        }
    }
}

@Composable
fun AnalyticsScreen(nav: NavController) {
    val data = appData()
    val fin = LocalFinance.current
    val cs = MaterialTheme.colorScheme
    val money = LocalMoney.current
    val ym = YearMonth.now()
    val score = remember(data) { Stats.spendingScore(data) }
    val streak = remember(data.transactions) { Stats.daysUnderAverage(data.transactions) }
    val monthTx = remember(data.transactions) { Stats.inMonth(data.transactions, ym) }
    val weekday = remember(data.transactions) {
        val exp = Stats.countable(data.transactions).filter { it.type == TxType.EXPENSE && it.timestamp >= System.currentTimeMillis() - 90L * 86_400_000 }
        DayOfWeek.entries.map { d -> exp.filter { it.timestamp.toLocalDate().dayOfWeek == d }.sumOf { it.amount } }
    }
    val merchants = remember(monthTx) {
        Stats.countable(monthTx).filter { it.type == TxType.EXPENSE }.groupBy { it.title.trim().lowercase() }
            .map { (_, l) -> l.first().title to l.sumOf { it.amount } }.sortedByDescending { it.second }.take(5)
    }
    ScreenScaffold("Analytics", { nav.popBackStack() }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SpendlyCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val c = if (score >= 60) fin.income else if (score >= 35) fin.warn else fin.expense
                        ScoreRing(score, c, Modifier.size(96.dp))
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text("Spending score", style = MaterialTheme.typography.titleLarge)
                            Text(
                                when { score >= 70 -> "Excellent – you're saving well"; score >= 50 -> "Good – keep an eye on budgets"; score >= 35 -> "Fair – spending is high"; else -> "Spending exceeds income" },
                                style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                                Icon(Icons.Rounded.LocalFireDepartment, null, tint = fin.warn, modifier = Modifier.size(18.dp))
                                Text(" $streak days under average!", style = MaterialTheme.typography.labelLarge, color = fin.warn)
                            }
                        }
                    }
                }
            }
            item {
                SpendlyCard {
                    Text("Which days you spend most (90 days)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    BarChart(weekday, listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), cs.primary, Modifier.fillMaxWidth().height(160.dp),
                        highlight = weekday.indices.maxByOrNull { weekday[it] })
                }
            }
            item {
                SpendlyCard {
                    Text("This month by category", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    CategoryBreakdown(Stats.byCategory(monthTx, data), donut = true)
                }
            }
            item {
                SpendlyCard {
                    Text("Top payees this month", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    if (merchants.isEmpty()) EmptyState(Icons.Rounded.LocalFireDepartment, "No expenses yet")
                    merchants.forEachIndexed { i, (name, amt) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${i + 1}.", style = MaterialTheme.typography.titleSmall, color = cs.primary, modifier = Modifier.width(28.dp))
                            Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text(money.format(amt), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}

@Suppress("unused") private fun keep() = 0L.fmtShort()
