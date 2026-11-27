package com.spendly.app.ui.screens.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.data.Stats
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.BarChart
import com.spendly.app.ui.components.DonutChart
import com.spendly.app.ui.components.IconBadge
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.PillSegmented
import com.spendly.app.ui.components.SectionHeader
import com.spendly.app.ui.components.Slice
import com.spendly.app.ui.components.SpendlyCard
import com.spendly.app.ui.components.StackedBar
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.appSettings
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.nav.SearchRoute
import com.spendly.app.ui.screens.home.Avatar
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.fmtShort
import com.spendly.app.util.toLocalDate
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ReportsScreen(nav: NavController, openProfile: () -> Unit) {
    val data = appData()
    val settings = appSettings()
    val fin = LocalFinance.current
    val money = LocalMoney.current
    val cs = MaterialTheme.colorScheme
    var ym by rememberSaveable { mutableStateOf(YearMonth.now()) }
    var donut by rememberSaveable { mutableStateOf(true) }
    var breakdownType by rememberSaveable { mutableStateOf(TxType.EXPENSE) }

    val months = remember { (0..11).map { YearMonth.now().minusMonths(it.toLong()) } }
    val monthTx = remember(data.transactions, ym) { Stats.inMonth(data.transactions, ym) }
    val cur = remember(monthTx) { Stats.flow(monthTx) }
    val prev = remember(data.transactions, ym) { Stats.flow(Stats.inMonth(data.transactions, ym.minusMonths(1))) }
    val expenses = remember(monthTx) { Stats.countable(monthTx).filter { it.type == TxType.EXPENSE } }
    val isCurrent = ym == YearMonth.now()
    val elapsedDays = if (isCurrent) LocalDate.now().dayOfMonth else ym.lengthOfMonth()
    val daily = remember(data.transactions, ym) { Stats.dailyExpense(data.transactions, ym) }
    val peak = daily.maxByOrNull { it.value }
    val byCat = remember(monthTx, breakdownType) { Stats.byCategory(monthTx, data, breakdownType) }
    val fmt = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH)

    LazyColumn(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Reports", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                Avatar(settings.userName, openProfile)
            }
        }
        // ---------- month stepper
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceContainer) {
                Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { ym = ym.minusMonths(1) }, enabled = ym > months.last()) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month") }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)), style = MaterialTheme.typography.titleMedium)
                        Text(if (isCurrent) "Month to date · ${monthTx.size} transactions" else "${monthTx.size} transactions", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                    IconButton(onClick = { ym = ym.plusMonths(1) }, enabled = !isCurrent) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month") }
                }
            }
        }
        // ---------- cash flow: two proportional bars
        item {
            SpendlyCard {
                Text("Cash flow", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                MoneyText(cur.net, style = MaterialTheme.typography.displaySmall, color = if (cur.net >= 0) fin.income else fin.expense)
                Text(if (cur.net >= 0) "saved this month" else "more spent than earned", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                val max = maxOf(cur.income, cur.expense, 1L)
                FlowBar("Money in", cur.income, prev.income, max, fin.income, false)
                Spacer(Modifier.height(12.dp))
                FlowBar("Money out", cur.expense, prev.expense, max, fin.expense, true)
                Spacer(Modifier.height(10.dp))
                Text("Excludes transfers & excluded items. Compared with ${ym.minusMonths(1).format(fmt)}.", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
        }
        item {
            Text("Insights", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
        }
        // ---------- insights carousel
        item {
            val rate = if (cur.income > 0) cur.net * 1000 / cur.income / 10.0 else 0.0
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Insight(Icons.Rounded.Savings, fin.warn, "Savings rate", "${if (rate >= 0) "+" else ""}${"%.1f".format(rate)}%", money.format(cur.net), if (rate >= 0) fin.income else fin.expense) }
                item { Insight(Icons.Rounded.CalendarToday, cs.primary, "Daily average", money.compact(cur.expense / elapsedDays.coerceAtLeast(1)), "%.1f expenses / day".format(expenses.size / elapsedDays.coerceAtLeast(1).toDouble())) }
                item { Insight(Icons.AutoMirrored.Rounded.ReceiptLong, cs.tertiary, "Avg. expense", money.compact(if (expenses.isEmpty()) 0 else cur.expense / expenses.size), "${expenses.size} expenses") }
                item {
                    Insight(
                        Icons.AutoMirrored.Rounded.TrendingUp, fin.expense, "Biggest day",
                        peak?.let { ym.atDay(it.key).format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)) } ?: "—",
                        peak?.let { money.format(it.value) } ?: "No expenses",
                    )
                }
            }
        }
        byCat.firstOrNull()?.let { top ->
            item {
                val pct = if (cur.expense > 0) top.amount * 1000 / cur.expense / 10.0 else 0.0
                SpendlyCard(onClick = { top.category?.let { nav.navigate(SearchRoute(categoryId = it.id, title = it.name)) } }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(AppIcons.category(top.category?.icon), top.category?.color?.asColor() ?: cs.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Top Category", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            Text(top.category?.name ?: "Uncategorised", style = MaterialTheme.typography.titleMedium)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            MoneyText(top.amount)
                            Text("%.1f%%".format(pct), style = MaterialTheme.typography.labelMedium, color = cs.primary)
                        }
                    }
                }
            }
        }
        expenses.maxByOrNull { it.amount }?.let { big ->
            item {
                SpendlyCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val cat = big.categoryId?.let { data.categoryById[it] }
                        IconBadge(AppIcons.category(cat?.icon), cat?.color?.asColor() ?: fin.expense)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Largest Expense", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            Text(big.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(big.timestamp.fmtShort(), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        MoneyText(big.amount, color = fin.expense)
                    }
                }
            }
        }
        item {
            SpendlyCard {
                Text("Daily spending", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                val vals = (1..ym.lengthOfMonth()).map { daily[it] ?: 0L }
                BarChart(vals, (1..ym.lengthOfMonth()).map { if (it == 1 || it % 5 == 0) "$it" else "" }, cs.primary, Modifier.fillMaxWidth().height(150.dp),
                    highlight = peak?.key?.minus(1))
            }
        }
        item {
            SpendlyCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Reports", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { donut = false }) { Icon(Icons.Rounded.BarChart, "Bars", tint = if (!donut) cs.primary else cs.onSurfaceVariant) }
                    IconButton(onClick = { donut = true }) { Icon(Icons.Rounded.DonutLarge, "Donut", tint = if (donut) cs.primary else cs.onSurfaceVariant) }
                }
                PillSegmented(listOf(TxType.EXPENSE, TxType.INCOME), breakdownType, { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }, { breakdownType = it })
                Spacer(Modifier.height(12.dp))
                CategoryBreakdown(byCat, donut) { s -> s.category?.let { nav.navigate(SearchRoute(categoryId = it.id, title = it.name)) } }
            }
        }
    }
}

@Composable
private fun FlowBar(label: String, now: Long, before: Long, max: Long, color: Color, invert: Boolean) {
    val fin = LocalFinance.current
    val money = LocalMoney.current
    val pct = Stats.pctChange(now, before)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            pct?.let {
                val good = if (invert) it <= 0 else it >= 0
                Text("${if (it >= 0) "▲" else "▼"} ${kotlin.math.abs(it)}%  ", style = MaterialTheme.typography.labelMedium, color = if (good) fin.income else fin.expense)
            }
            Text(money.format(now), style = MaterialTheme.typography.titleSmall.merge(com.spendly.app.ui.theme.MoneyStyle))
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
            Box(Modifier.fillMaxWidth(now.toFloat() / max).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color))))
            if (before > 0) {
                // marker for last month's value
                Box(Modifier.fillMaxWidth((before.toFloat() / max).coerceAtMost(1f)).height(14.dp)) {
                    Box(Modifier.align(Alignment.CenterEnd).size(width = 3.dp, height = 14.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)))
                }
            }
        }
    }
}

@Suppress("unused")
@Composable
private fun CompareCard(label: String, now: Long, before: Long, color: Color, invert: Boolean, modifier: Modifier) {
    val fin = LocalFinance.current
    val money = LocalMoney.current
    val pct = Stats.pctChange(now, before)
    SpendlyCard(modifier, color = color.copy(alpha = 0.14f), padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(" $label", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            if (pct != null) {
                val good = if (invert) pct <= 0 else pct >= 0
                Row(
                    Modifier.clip(CircleShape).background((if (good) fin.income else fin.expense).copy(alpha = 0.22f)).padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (pct >= 0) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown, null, Modifier.size(12.dp), tint = if (good) fin.income else fin.expense)
                    Text("${if (pct > 0) "+" else ""}$pct%", style = MaterialTheme.typography.labelSmall, color = if (good) fin.income else fin.expense)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        MoneyText(now, style = MaterialTheme.typography.titleLarge)
        Text("was ${money.format(before)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Insight(icon: ImageVector, tint: Color, title: String, value: String, sub: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    SpendlyCard(Modifier.width(168.dp).height(140.dp), padding = PaddingValues(16.dp), color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainer, tint, 0.08f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, tint, 30.dp, 9.dp)
            Text("  $title", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleLarge, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** Category list with stacked bar or donut. Shared by Reports and Account details. */
@Composable
fun CategoryBreakdown(slices: List<Stats.CatSlice>, donut: Boolean, onClick: ((Stats.CatSlice) -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    val total = slices.sumOf { it.amount }
    if (slices.isEmpty()) {
        Text("Nothing to show for this period", color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
        return
    }
    val colored = slices.map { Slice(it.amount, it.category?.color?.asColor() ?: cs.outline) }
    MoneyText(total, style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(10.dp))
    if (donut) {
        DonutChart(colored, Modifier.fillMaxWidth().height(200.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${slices.size}", style = MaterialTheme.typography.headlineMedium)
                Text("categories", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            }
        }
    } else {
        StackedBar(colored)
    }
    Spacer(Modifier.height(12.dp))
    slices.forEach { s ->
        Surface(onClick = { onClick?.invoke(s) }, enabled = onClick != null, color = Color.Transparent, shape = RoundedCornerShape(12.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.category(s.category?.icon), null, Modifier.size(18.dp), tint = s.category?.color?.asColor() ?: cs.outline)
                Text("  ${s.category?.name ?: "Uncategorised"}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                MoneyText(s.amount, style = MaterialTheme.typography.bodyLarge)
                Text("  ${if (total > 0) s.amount * 100 / total else 0}%", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.width(44.dp))
            }
        }
    }
}
