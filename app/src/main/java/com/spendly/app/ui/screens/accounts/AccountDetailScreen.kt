package com.spendly.app.ui.screens.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExtendedFloatingActionButton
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
import com.spendly.app.ui.components.IconBadge
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.PillSegmented
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.SpendlyCard
import com.spendly.app.ui.components.TransactionRow
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.nav.AccountEditRoute
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.screens.reports.CategoryBreakdown
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.fmtDayHeader
import com.spendly.app.util.fmtShort
import com.spendly.app.util.toLocalDate
import com.spendly.app.util.weekStart
import java.time.YearMonth

enum class Grouping { Daily, Weekly, Monthly, Yearly }

@Composable
fun AccountDetailScreen(nav: NavController, id: Long) {
    val data = appData()
    val acc = data.accountById[id]
    val fin = LocalFinance.current
    val money = LocalMoney.current
    var grouping by rememberSaveable { mutableStateOf(Grouping.Daily) }
    var donut by rememberSaveable { mutableStateOf(false) }

    if (acc == null) { ScreenScaffold("Account Details", { nav.popBackStack() }) {}; return }
    val txs = remember(data.transactions, id) { data.transactions.filter { it.accountId == id || it.toAccountId == id } }
    val flow = remember(txs) { Stats.flow(txs) }

    ScreenScaffold(
        "Account Details", { nav.popBackStack() },
        actions = { IconButton(onClick = { nav.navigate(AccountEditRoute(id)) }) { Icon(Icons.Rounded.Edit, "Edit") } },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { AccountCard(acc, data) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SpendlyCard(Modifier.weight(1f)) {
                            IconBadge(Icons.AutoMirrored.Rounded.TrendingUp, fin.income, 40.dp)
                            Spacer(Modifier.height(10.dp))
                            Text("Income", style = MaterialTheme.typography.labelLarge)
                            MoneyText(flow.income, style = MaterialTheme.typography.titleLarge)
                        }
                        SpendlyCard(Modifier.weight(1f)) {
                            IconBadge(Icons.AutoMirrored.Rounded.TrendingDown, fin.expense, 40.dp)
                            Spacer(Modifier.height(10.dp))
                            Text("Expense", style = MaterialTheme.typography.labelLarge)
                            MoneyText(flow.expense, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                item {
                    SpendlyCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Categories", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { donut = false }) { Icon(Icons.Rounded.BarChart, "Bars", tint = if (!donut) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                            IconButton(onClick = { donut = true }) { Icon(Icons.Rounded.DonutLarge, "Donut", tint = if (donut) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        CategoryBreakdown(Stats.byCategory(txs, data), donut)
                    }
                }
                val groups = txs.groupBy { t ->
                    val d = t.timestamp.toLocalDate()
                    when (grouping) {
                        Grouping.Daily -> d.fmtDayHeader()
                        Grouping.Weekly -> "Week of " + d.weekStart().fmtDayHeader()
                        Grouping.Monthly -> YearMonth.from(d).let { "${it.month.name.lowercase().replaceFirstChar { c -> c.uppercase() }} ${it.year}" }
                        Grouping.Yearly -> d.year.toString()
                    }
                }
                groups.forEach { (header, list) ->
                    item(key = "h$header") {
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp)) {
                            Text(header, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            val net = list.filter { !it.excluded }.sumOf {
                                when {
                                    it.type == TxType.INCOME -> it.amount
                                    it.type == TxType.EXPENSE -> -it.amount
                                    it.toAccountId == id -> it.amount
                                    else -> -it.amount
                                }
                            }
                            Text(money.format(net), style = MaterialTheme.typography.titleSmall, color = if (net >= 0) fin.income else fin.expense)
                        }
                    }
                    item(key = "g$header") {
                        androidx.compose.material3.Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Column { list.forEach { tx -> TransactionRow(tx, data) { nav.navigate(TxEditRoute(id = tx.id)) } } }
                        }
                    }
                }
                if (txs.isEmpty()) item { Text("No transactions in this account yet", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp)) }
            }

            Column(Modifier.align(Alignment.BottomCenter).padding(16.dp), horizontalAlignment = Alignment.End) {
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate(TxEditRoute(accountId = id)) },
                    icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("Add") },
                    containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary,
                    shape = RoundedCornerShape(20.dp),
                )
                Spacer(Modifier.height(10.dp))
                // Solid, raised bar so the list scrolling underneath never shows through the gaps.
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PillSegmented(Grouping.entries, grouping, { it.name }, { grouping = it }, Modifier.fillMaxWidth().padding(6.dp))
                }
            }
        }
    }
}
