package com.spendly.app.ui.screens.manage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.data.Frequency
import com.spendly.app.data.Stats
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.ContextAddBar
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.SpendlyCard
import com.spendly.app.ui.components.Tag
import com.spendly.app.ui.components.TransactionDayGroup
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.components.groupByDay
import com.spendly.app.ui.nav.Kinds
import com.spendly.app.ui.nav.ManageRoute
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.ui.theme.MoneyStyle
import com.spendly.app.util.toLocalDate
import java.time.LocalDate

/**
 * One budget: how much is left this period, what counted toward it, and a one-tap
 * "Add expense" that pre-selects the budget's category so the new expense counts here.
 */
@Composable
fun BudgetDetailScreen(nav: NavController, id: Long) {
    val data = appData()
    val fin = LocalFinance.current
    val cs = MaterialTheme.colorScheme
    val money = LocalMoney.current
    val b = data.budgets.firstOrNull { it.id == id }
    if (b == null) { ScreenScaffold("Budget", { nav.popBackStack() }) {}; return }

    val today = LocalDate.now()
    val txs = remember(data.transactions, b) { Stats.budgetTransactions(b, data.transactions, today) }
    val spent = txs.sumOf { it.amount }
    val left = b.limit - spent
    val p = if (b.limit > 0) spent.toFloat() / b.limit else 0f
    val color = if (p > 1f) fin.expense else if (p > 0.8f) fin.warn else b.color.asColor()
    val catIds = Stats.budgetCategoryIds(b)
    val (_, periodEnd) = Stats.periodRange(b.period, today)
    val daysLeft = (periodEnd.toLocalDate().toEpochDay() - today.toEpochDay() + 1).coerceAtLeast(1)

    ScreenScaffold(
        b.name, { nav.popBackStack() },
        actions = { IconButton(onClick = { nav.navigate(ManageRoute(Kinds.BUDGETS)) }) { Icon(Icons.Rounded.Edit, "Edit budgets") } },
        bottomBar = {
            ContextAddBar(
                "Add expense to ${b.name}",
                // Pre-select the budget's first category so the expense counts toward this budget.
                { nav.navigate(TxEditRoute(type = "EXPENSE", categoryId = catIds.firstOrNull() ?: 0)) },
            )
        },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SpendlyCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                            val track = cs.surfaceContainerHighest
                            Canvas(Modifier.matchParentSize()) {
                                val s = 12.dp.toPx(); val d = size.minDimension - s
                                drawArc(track, 0f, 360f, false, Offset(s / 2, s / 2), Size(d, d), style = Stroke(s))
                                drawArc(color, -90f, 360f * p.coerceAtMost(1f), false, Offset(s / 2, s / 2), Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${(p * 100).toInt()}%", style = MaterialTheme.typography.headlineSmall.merge(MoneyStyle))
                                Text("used", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (left >= 0) "Left to spend" else "Over budget by", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                            MoneyText(kotlin.math.abs(left), style = MaterialTheme.typography.headlineSmall, color = if (left >= 0) fin.income else fin.expense)
                            Text("${money.format(spent)} of ${money.format(b.limit)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            if (left > 0) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "≈ ${money.compact((left / daysLeft + 50) / 100 * 100)} a day for $daysLeft more day${if (daysLeft == 1L) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium, color = cs.primary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "${b.period.label()} budget · counts expenses in:",
                        style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (catIds.isEmpty()) Tag("All categories")
                        else catIds.mapNotNull { data.categoryById[it] }.forEach { c ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(AppIcons.category(c.icon), null, Modifier.size(14.dp), tint = c.color.asColor())
                                Text(" ${c.name}  ", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            item {
                Text("This ${b.period.noun()} · ${txs.size} expenses", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
            }
            if (txs.isEmpty()) item { EmptyState(Icons.Rounded.Savings, "Nothing spent yet", "Expenses in these categories will appear here") }
            groupByDay(txs).forEach { (day, list) ->
                item(key = "d$day") { TransactionDayGroup(day, list, data) { nav.navigate(TxEditRoute(id = it.id)) } }
            }
        }
    }
}

private fun Frequency.label() = name.lowercase().replaceFirstChar { it.uppercase() }
private fun Frequency.noun() = when (this) { Frequency.DAILY -> "day"; Frequency.WEEKLY -> "week"; Frequency.MONTHLY -> "month"; Frequency.YEARLY -> "year" }

@Suppress("unused") private val keepWidth = Modifier.fillMaxWidth()
