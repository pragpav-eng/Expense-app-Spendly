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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.data.Goal
import com.spendly.app.data.Stats
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.FilledField
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.SelectChip
import com.spendly.app.ui.components.SpendlyCard
import com.spendly.app.ui.components.TransactionDayGroup
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.components.groupByDay
import com.spendly.app.ui.nav.Kinds
import com.spendly.app.ui.nav.ManageRoute
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.screens.transaction.ChipFlow
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.ui.theme.MoneyStyle
import com.spendly.app.util.Money
import com.spendly.app.util.fmtFull
import com.spendly.app.util.toLocalDate
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One savings goal: progress, what's needed per month, contributions, and Add money / Withdraw. */
@Composable
fun GoalDetailScreen(nav: NavController, id: Long) {
    val data = appData()
    val fin = LocalFinance.current
    val cs = MaterialTheme.colorScheme
    val money = LocalMoney.current
    val g = data.goals.firstOrNull { it.id == id }
    var dialog by remember { mutableStateOf<TxType?>(null) } // EXPENSE = add money, INCOME = withdraw
    if (g == null) { ScreenScaffold("Goal", { nav.popBackStack() }) {}; return }

    val moves = remember(data.transactions, g) { Stats.goalMoves(g, data.transactions) }
    val saved = Stats.goalSaved(g, data.transactions)
    val remaining = (g.target - saved).coerceAtLeast(0)
    val p = if (g.target > 0) saved.toFloat() / g.target else 0f
    val color = g.color.asColor()
    val reached = remaining == 0L

    ScreenScaffold(
        g.name, { nav.popBackStack() },
        actions = { IconButton(onClick = { nav.navigate(ManageRoute(Kinds.GOALS)) }) { Icon(Icons.Rounded.Edit, "Edit goals") } },
        bottomBar = {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Equal 50/50 split, single-line labels, so both fit on narrow phones.
                OutlinedButton(
                    onClick = { dialog = TxType.INCOME }, enabled = saved > 0, modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(20.dp), contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(Icons.Rounded.Remove, null, Modifier.size(18.dp))
                    Text(" Withdraw", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = { dialog = TxType.EXPENSE }, modifier = Modifier.weight(1f).height(56.dp), shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.secondary, contentColor = cs.onSecondary),
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                    Text(" Add money", maxLines = 1, softWrap = false)
                }
            }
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
                                Text("${(p * 100).toInt().coerceAtMost(100)}%", style = MaterialTheme.typography.headlineSmall.merge(MoneyStyle))
                                Text(if (reached) "reached" else "saved", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Saved", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                            MoneyText(saved, style = MaterialTheme.typography.headlineSmall, color = fin.income)
                            Text("of ${money.format(g.target)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (reached) "Goal reached 🎉" else "${money.format(remaining)} to go",
                                style = MaterialTheme.typography.labelLarge, color = if (reached) fin.income else cs.primary,
                            )
                        }
                    }
                    g.deadline?.let { dl ->
                        val months = ChronoUnit.MONTHS.between(LocalDate.now().withDayOfMonth(1), dl.toLocalDate().withDayOfMonth(1)).coerceAtLeast(1)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Target date ${dl.fmtFull()}" + if (!reached) " · ≈ ${money.compact((remaining / months + 50) / 100 * 100)} per month to get there" else "",
                            style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
                        )
                    }
                    if (g.saved > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text("Includes ${money.format(g.saved)} saved before you started using Pana", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }
            item { Text("History · ${moves.size}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) }
            if (moves.isEmpty()) item { EmptyState(Icons.Rounded.TrackChanges, "No contributions yet", "Tap Add money to move savings into this goal") }
            groupByDay(moves).forEach { (day, list) ->
                item(key = "d$day") { TransactionDayGroup(day, list, data) { nav.navigate(TxEditRoute(id = it.id)) } }
            }
        }
    }

    dialog?.let { type -> GoalMoneyDialog(g, type, saved) { dialog = null } }
}

/**
 * Add money to / withdraw from a goal. Recorded as a transaction linked to the goal and to an account
 * (so the account balance moves), marked "excluded" so saving never shows up as spending in reports.
 */
@Composable
fun GoalMoneyDialog(goal: Goal, type: TxType, saved: Long, onDismiss: () -> Unit) {
    val data = appData()
    val repo = LocalRepo.current
    val money = LocalMoney.current
    var amount by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(data.accounts.firstOrNull { !it.archived }?.id) }
    val amt = Money.parse(amount)
    val adding = type == TxType.EXPENSE
    val tooMuch = !adding && amt != null && amt > saved
    val valid = amt != null && amt > 0 && accountId != null && !tooMuch

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (adding) "Add money to ${goal.name}" else "Withdraw from ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledField(amount, { amount = it }, "Amount", keyboard = KeyboardType.Decimal,
                    supporting = if (tooMuch) "Only ${money.format(saved)} is saved in this goal" else null)
                Text(if (adding) "From account" else "Into account", style = MaterialTheme.typography.labelLarge)
                ChipFlow {
                    data.accounts.filter { !it.archived }.forEach { a ->
                        SelectChip(a.name, accountId == a.id, { accountId = a.id }, AppIcons.account(a.type), a.color.asColor())
                    }
                }
                Text(
                    "Recorded in your history and account balance, but not counted as spending in reports.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val tx = Transaction(
                    title = if (adding) "Added to ${goal.name}" else "Withdrew from ${goal.name}",
                    amount = amt!!, type = type, accountId = accountId!!,
                    timestamp = System.currentTimeMillis(), excluded = true, source = "goal", goalId = goal.id,
                )
                repo.saveTransaction(tx, emptyList())
                onDismiss()
            }) { Text(if (adding) "Add" else "Withdraw") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Suppress("unused") private val keep = Modifier.fillMaxSize()
