package com.spendly.app.ui.screens.manage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.spendly.app.data.Asset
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
import com.spendly.app.data.Seed
import com.spendly.app.data.SplitBill
import com.spendly.app.data.SplitShare
import com.spendly.app.data.Stats
import com.spendly.app.data.Template
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.ColorPicker
import com.spendly.app.ui.components.DatePickDialog
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.FilledField
import com.spendly.app.ui.components.FormDialog
import com.spendly.app.ui.components.IconBadge
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.ProgressPill
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.SelectChip
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.nav.Kinds
import com.spendly.app.ui.nav.SearchRoute
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.screens.transaction.ChipFlow
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.Money
import com.spendly.app.util.fmtFull
import com.spendly.app.util.millis
import com.spendly.app.util.startMillis
import com.spendly.app.util.toLocalDate
import java.time.LocalDate

private val titles = mapOf(
    Kinds.BUDGETS to "Budgets", Kinds.GOALS to "Goals", Kinds.DEBTS to "Lend & Borrow", Kinds.LABELS to "Labels",
    Kinds.CATEGORIES to "Categories", Kinds.PLACES to "Places", Kinds.PEOPLE to "People", Kinds.LOANS to "Loans",
    Kinds.RECURRING to "Recurring", Kinds.ASSETS to "Assets", Kinds.SPLITS to "Bill Splitter", Kinds.TEMPLATES to "Templates",
)

private fun String.cap() = lowercase().replaceFirstChar { it.uppercase() }

/** One screen, many entity types: list + add/edit dialog. */
@Composable
fun ManageScreen(nav: NavController, kind: String) {
    val data = appData()
    val repo = LocalRepo.current
    val fin = LocalFinance.current
    val money = LocalMoney.current
    val cs = MaterialTheme.colorScheme
    // editing: null = closed, 0L = new, else id
    var editing by remember { mutableStateOf<Long?>(null) }
    var addMoneyTo by remember { mutableStateOf<com.spendly.app.data.Goal?>(null) }

    // Lists whose items tag transactions: "+ New …" lives in the top bar, the bottom adds a transaction.
    val txLinked = kind in setOf(Kinds.PEOPLE, Kinds.PLACES, Kinds.LABELS, Kinds.CATEGORIES)

    ScreenScaffold(titles[kind] ?: kind, { nav.popBackStack() }, actions = {
        if (txLinked) {
            Surface(onClick = { editing = 0L }, shape = RoundedCornerShape(50), color = cs.primaryContainer, modifier = Modifier.padding(end = 8.dp)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp), tint = cs.onPrimaryContainer)
                    Text(" New", style = MaterialTheme.typography.labelLarge, color = cs.onPrimaryContainer)
                }
            }
        }
    }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (kind) {
                    Kinds.BUDGETS -> list(data.budgets, Icons.Rounded.Savings, "No budgets yet", "Set a monthly limit for a category") { b ->
                        val spent = Stats.budgetSpent(b, data.transactions)
                        val p = if (b.limit > 0) spent.toFloat() / b.limit else 0f
                        ItemCard(Icons.Rounded.Savings, b.color.asColor(), b.name, "${b.period.name.cap()} · ${catNames(b.categoryIds, data.categoryById)}", { editing = b.id },
                            onClick = { nav.navigate(com.spendly.app.ui.nav.BudgetDetailRoute(b.id)) }) {
                            Row { MoneyText(spent, Modifier.weight(1f)); Text("of ${money.format(b.limit)}", color = cs.onSurfaceVariant) }
                            ProgressPill(p, if (p > 1f) fin.expense else if (p > 0.8f) fin.warn else b.color.asColor())
                            Text(if (spent <= b.limit) "${money.format(b.limit - spent)} left" else "Over by ${money.format(spent - b.limit)}",
                                style = MaterialTheme.typography.labelMedium, color = if (spent <= b.limit) fin.income else fin.expense)
                        }
                    }
                    Kinds.GOALS -> list(data.goals, Icons.Rounded.TrackChanges, "No goals yet", "Save towards a phone, trip or emergency fund") { g ->
                        val saved = Stats.goalSaved(g, data.transactions)
                        val p = if (g.target > 0) saved.toFloat() / g.target else 0f
                        ItemCard(Icons.Rounded.TrackChanges, g.color.asColor(), g.name, g.deadline?.let { "By ${it.fmtFull()}" } ?: "No deadline", { editing = g.id },
                            onClick = { nav.navigate(com.spendly.app.ui.nav.GoalDetailRoute(g.id)) }) {
                            Row { MoneyText(saved, Modifier.weight(1f), color = fin.income); Text("of ${money.format(g.target)}", color = cs.onSurfaceVariant) }
                            ProgressPill(p, g.color.asColor())
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (saved >= g.target) "Goal reached 🎉" else "${(p * 100).toInt()}% · ${money.format(g.target - saved)} to go",
                                    style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f),
                                )
                                FilledTonalButton(onClick = { addMoneyTo = g }) { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Text(" Add money") }
                            }
                        }
                    }
                    Kinds.DEBTS -> {
                        item {
                            val bal = Stats.lendBorrowBalance(data)
                            Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainerHigh) {
                                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                    Text("Net lend & borrow", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                                    MoneyText(bal, color = balanceColor(bal), style = MaterialTheme.typography.headlineSmall)
                                    Text(balanceLabel(bal, "Others owe you", "You owe others").let { if (bal == 0L) "Evens out – what you owe equals what you're owed" else it }, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        list(data.debts, Icons.Rounded.CurrencyExchange, "Nothing lent or borrowed", "Track money you lend or borrow") { d ->
                            val paid = Stats.debtPaid(d, data.transactions)
                            val left = Stats.debtRemaining(d, data.transactions)
                            val settled = Stats.debtSettled(d, data.transactions)
                            val lend = d.type == DebtType.LEND
                            val color = if (lend) fin.income else fin.expense
                            ItemCard(Icons.Rounded.Person, color, d.personName, (if (lend) "You lent" else "You borrowed") + " · " + d.date.fmtFull() + if (settled) " · Settled ✓" else "", { editing = d.id }) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Column(Modifier.weight(1f)) {
                                        Text(if (settled) "Fully repaid" else if (lend) "Still owed to you" else "You still owe", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                        MoneyText(left, color = if (settled) cs.onSurfaceVariant else color, style = MaterialTheme.typography.titleLarge)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Repaid", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                        Text("${money.format(paid)} of ${money.format(d.amount)}", style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                                ProgressPill(if (d.amount > 0) paid.toFloat() / d.amount else 0f, color)
                                if (!settled) FilledTonalButton(onClick = {
                                    // Pre-fill the matching person (if one exists) so the People ledger stays in sync.
                                    val personId = data.people.firstOrNull { it.name.equals(d.personName, ignoreCase = true) }?.id ?: 0
                                    nav.navigate(TxEditRoute(type = if (lend) "INCOME" else "EXPENSE", debtId = d.id, personId = personId))
                                }) { Text(if (lend) "Record repayment received" else "Record repayment made") }
                            }
                        }
                    }
                    Kinds.LOANS -> list(data.loans, Icons.Rounded.AccountBalance, "No loans yet", "Track EMIs for home, car or personal loans") { l ->
                        val emi = Stats.emi(l)
                        val paid = Stats.loanPaid(l, data.transactions)
                        val total = emi * l.tenureMonths
                        ItemCard(Icons.Rounded.AccountBalance, cs.tertiary, l.name, "${l.lender.ifBlank { "Lender" }} · ${l.annualRate}% · ${l.tenureMonths} months", { editing = l.id }) {
                            Row {
                                Column(Modifier.weight(1f)) { Text("EMI", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant); MoneyText(emi) }
                                Column(horizontalAlignment = Alignment.End) { Text("Remaining", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant); MoneyText((total - paid).coerceAtLeast(0), color = fin.expense) }
                            }
                            ProgressPill(if (total > 0) paid.toFloat() / total else 0f, cs.tertiary)
                            FilledTonalButton(onClick = { nav.navigate(TxEditRoute(type = "EXPENSE", loanId = l.id)) }) { Text("Pay EMI") }
                        }
                    }
                    Kinds.RECURRING -> list(data.recurring, Icons.Rounded.Repeat, "No recurring transactions", "Rent, salary, subscriptions…") { r ->
                        ItemCard(Icons.Rounded.Repeat, if (r.type == TxType.INCOME) fin.income else fin.expense, r.title,
                            "${r.frequency.name.cap()} · next ${r.nextAt.fmtFull()}${if (!r.active) " · paused" else ""}", { editing = r.id }) {
                            MoneyText(r.amount, color = if (r.type == TxType.INCOME) fin.income else fin.expense)
                        }
                    }
                    Kinds.ASSETS -> {
                        item {
                            Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainerHigh) {
                                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                    Text("Total assets", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                                    MoneyText(data.assets.sumOf { it.value }, style = MaterialTheme.typography.headlineSmall, color = fin.income)
                                }
                            }
                        }
                        list(data.assets, Icons.Rounded.Diamond, "No assets yet", "Gold, FDs, property, investments") { a ->
                            ItemCard(Icons.Rounded.Diamond, fin.warn, a.name, a.kind + if (a.note.isNotBlank()) " · ${a.note}" else "", { editing = a.id }) { MoneyText(a.value) }
                        }
                    }
                    Kinds.SPLITS -> list(data.splitBills, Icons.AutoMirrored.Rounded.CallSplit, "No split bills", "Split a dinner or trip with friends") { s ->
                        val shares = data.splitShares.filter { it.splitId == s.id }
                        ItemCard(Icons.AutoMirrored.Rounded.CallSplit, cs.primary, s.title, "${shares.size} people · ${s.date.fmtFull()}", { editing = s.id }) {
                            MoneyText(s.total)
                            shares.forEach { sh ->
                                Surface(onClick = { repo.launch { upsertSplitShare(sh.copy(settled = !sh.settled)) } }, shape = RoundedCornerShape(12.dp), color = Color.Transparent) {
                                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(if (sh.settled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = if (sh.settled) fin.income else cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                        Text("  ${sh.person}", Modifier.weight(1f))
                                        Text(money.format(sh.amount), style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                        }
                    }
                    Kinds.TEMPLATES -> list(data.templates, Icons.Rounded.StickyNote2, "No templates", "Save frequent transactions for one-tap entry") { t ->
                        val cat = t.categoryId?.let { data.categoryById[it] }
                        ItemCard(AppIcons.category(cat?.icon), cat?.color?.asColor() ?: cs.primary, t.title,
                            "${t.type.name.cap()} · ${data.accountById[t.accountId ?: -1]?.name ?: "Any account"}", { editing = t.id }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MoneyText(t.amount, Modifier.weight(1f))
                                FilledTonalButton(onClick = { nav.navigate(TxEditRoute(templateId = t.id)) }) { Text("Use") }
                            }
                        }
                    }
                    Kinds.LABELS -> list(data.labels, Icons.AutoMirrored.Rounded.Label, "No labels", "Tag transactions like #trip or #office") { l ->
                        val n = data.txLabels.count { it.labelId == l.id }
                        SimpleRow(Icons.AutoMirrored.Rounded.Label, l.color.asColor(), l.name, "$n transactions", { nav.navigate(SearchRoute(labelId = l.id, title = l.name)) }) { editing = l.id }
                    }
                    Kinds.CATEGORIES -> {
                        val ym = java.time.YearMonth.now()
                        val spend = Stats.byCategory(Stats.inMonth(data.transactions, ym), data, TxType.EXPENSE).associateBy { it.category?.id } +
                            Stats.byCategory(Stats.inMonth(data.transactions, ym), data, TxType.INCOME).associateBy { it.category?.id }
                        listOf(TxType.EXPENSE, TxType.INCOME).forEach { t ->
                            item { Text(t.name.cap(), style = MaterialTheme.typography.titleMedium, color = cs.primary, modifier = Modifier.padding(start = 4.dp, top = 8.dp)) }
                            items(data.categories.filter { it.type == t }, key = { "c${it.id}" }) { c ->
                                val inBudget = data.budgets.filter { c.id in Stats.budgetCategoryIds(it) }.joinToString { it.name }
                                SimpleRow(AppIcons.category(c.icon), c.color.asColor(), c.name,
                                    "This month: ${money.format(spend[c.id]?.amount ?: 0)}" + if (inBudget.isNotEmpty()) " · In budget: $inBudget" else "",
                                    { nav.navigate(SearchRoute(categoryId = c.id, title = c.name)) }) { editing = c.id }
                            }
                        }
                    }
                    Kinds.PLACES -> list(data.places, Icons.Rounded.Place, "No places", "Add places from the transaction form") { p ->
                        val total = data.transactions.filter { it.placeId == p.id && it.type == TxType.EXPENSE }.sumOf { it.amount }
                        SimpleRow(Icons.Rounded.Place, cs.primary, p.name, p.address.ifBlank { "Spent ${money.format(total)}" }, { nav.navigate(SearchRoute(placeId = p.id, title = p.name)) }) { editing = p.id }
                    }
                    Kinds.PEOPLE -> {
                        val ledgers = data.people.associate { it.id to Stats.personLedger(it.id, data.transactions) }
                        val net = ledgers.values.sumOf { it.balance }
                        if (data.people.isNotEmpty()) item {
                            Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainerHigh) {
                                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                    Text("Net with everyone", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                                    MoneyText(net, style = MaterialTheme.typography.headlineSmall, color = balanceColor(net))
                                    Text(balanceLabel(net, "Others owe you", "You owe others"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                        list(data.people, Icons.Rounded.People, "No people", "Add payees from the transaction form") { p ->
                            val l = ledgers.getValue(p.id)
                            PersonRow(p.name, l, { nav.navigate(SearchRoute(personId = p.id, title = p.name)) }) { editing = p.id }
                        }
                    }
                }
            }
            if (txLinked) {
                com.spendly.app.ui.components.ContextAddBar(
                    "Add expense", { nav.navigate(TxEditRoute(type = "EXPENSE")) },
                    Modifier.align(Alignment.BottomCenter),
                    padNavBar = false, // the Scaffold padding already includes the nav bar
                )
            } else {
                ExtendedFloatingActionButton(
                    onClick = { editing = 0L },
                    icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("Add") },
                    containerColor = cs.secondary, contentColor = cs.onSecondary, shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                )
            }
        }
    }

    editing?.let { id -> EditorDialog(kind, id) { editing = null } }
    addMoneyTo?.let { g -> GoalMoneyDialog(g, TxType.EXPENSE, Stats.goalSaved(g, data.transactions)) { addMoneyTo = null } }
}

private fun catNames(ids: String, map: Map<Long, Category>): String =
    ids.split(',').mapNotNull { it.trim().toLongOrNull()?.let(map::get)?.name }.joinToString().ifBlank { "All expenses" }

private fun <T : Any> LazyListScope.list(items: List<T>, icon: ImageVector, empty: String, hint: String, row: @Composable (T) -> Unit) {
    if (items.isEmpty()) item { EmptyState(icon, empty, hint) }
    items(items) { row(it) }
}

@Composable
private fun ItemCard(icon: ImageVector, color: Color, title: String, sub: String, onEdit: () -> Unit, onClick: (() -> Unit)? = null, body: @Composable () -> Unit) {
    Surface(onClick = onClick ?: {}, enabled = onClick != null, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon, color, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit") }
            }
            body()
        }
    }
}

@Composable
private fun SimpleRow(icon: ImageVector, color: Color, title: String, sub: String, onClick: () -> Unit, onEdit: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, color, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit") }
        }
    }
}

@Composable
private fun balanceColor(b: Long): Color = when {
    b > 0 -> LocalFinance.current.income
    b < 0 -> LocalFinance.current.expense
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun balanceLabel(b: Long, positive: String = "owes you", negative: String = "you owe") = when {
    b > 0 -> positive
    b < 0 -> negative
    else -> "Settled up"
}

/** Person with running balance: gave − got back. */
@Composable
private fun PersonRow(name: String, l: Stats.PersonLedger, onClick: () -> Unit, onEdit: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val money = LocalMoney.current
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = cs.surfaceContainer) {
        Row(Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(cs.tertiary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = cs.tertiary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                com.spendly.app.ui.components.FitText(name, style = MaterialTheme.typography.titleMedium, minFontSize = 12.sp)
                Text("Gave ${money.compact(l.gave)} · Received ${money.compact(l.got)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(kotlin.math.abs(l.balance), color = balanceColor(l.balance), style = MaterialTheme.typography.titleMedium)
                Text(balanceLabel(l.balance), style = MaterialTheme.typography.labelSmall, color = balanceColor(l.balance))
            }
            IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit") }
        }
    }
}

// ------------------------------------------------------------------ editors

@Composable
private fun EditorDialog(kind: String, id: Long, close: () -> Unit) {
    val data = appData()
    val repo = LocalRepo.current
    val title = (if (id == 0L) "New " else "Edit ") + (titles[kind] ?: "").removeSuffix("s").lowercase()

    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var amount2 by remember { mutableStateOf("") }
    var text2 by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(Seed.palette.first()) }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var pickDate by remember { mutableStateOf(false) }
    var flag by remember { mutableStateOf(false) }
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    var debtType by remember { mutableStateOf(DebtType.LEND) }
    var freq by remember { mutableStateOf(Frequency.MONTHLY) }
    var icon by remember { mutableStateOf("info") }
    var accountId by remember { mutableStateOf<Long?>(data.accounts.firstOrNull()?.id) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var cats by remember { mutableStateOf(setOf<Long>()) }
    var init by remember { mutableStateOf(false) }

    if (!init) {
        init = true
        if (id != 0L) when (kind) {
            Kinds.BUDGETS -> data.budgets.find { it.id == id }?.let { name = it.name; amount = Money.toInput(it.limit); color = it.color; freq = it.period; cats = it.categoryIds.split(',').mapNotNull { s -> s.trim().toLongOrNull() }.toSet() }
            Kinds.GOALS -> data.goals.find { it.id == id }?.let { name = it.name; amount = Money.toInput(it.target); amount2 = Money.toInput(it.saved); color = it.color; date = it.deadline?.toLocalDate() }
            Kinds.DEBTS -> data.debts.find { it.id == id }?.let { name = it.personName; amount = Money.toInput(it.amount); text2 = it.note; debtType = it.type; flag = it.settled; date = it.date.toLocalDate() }
            Kinds.LOANS -> data.loans.find { it.id == id }?.let { name = it.name; text2 = it.lender; amount = Money.toInput(it.principal); amount2 = it.annualRate.toString() + "|" + it.tenureMonths; date = it.startDate.toLocalDate() }
            Kinds.RECURRING -> data.recurring.find { it.id == id }?.let { name = it.title; amount = Money.toInput(it.amount); type = it.type; freq = it.frequency; accountId = it.accountId; categoryId = it.categoryId; date = it.nextAt.toLocalDate(); flag = !it.active }
            Kinds.ASSETS -> data.assets.find { it.id == id }?.let { name = it.name; amount = Money.toInput(it.value); text2 = it.kind; amount2 = it.note }
            Kinds.SPLITS -> data.splitBills.find { it.id == id }?.let { s -> name = s.title; amount = Money.toInput(s.total); text2 = data.splitShares.filter { it.splitId == s.id }.joinToString(", ") { it.person } }
            Kinds.TEMPLATES -> data.templates.find { it.id == id }?.let { name = it.title; amount = Money.toInput(it.amount); type = it.type; accountId = it.accountId; categoryId = it.categoryId }
            Kinds.LABELS -> data.labels.find { it.id == id }?.let { name = it.name; color = it.color }
            Kinds.CATEGORIES -> data.categories.find { it.id == id }?.let { name = it.name; color = it.color; icon = it.icon; type = it.type }
            Kinds.PLACES -> data.places.find { it.id == id }?.let { name = it.name; text2 = it.address }
            Kinds.PEOPLE -> data.people.find { it.id == id }?.let { name = it.name }
        }
        if (kind == Kinds.LOANS && amount2.isEmpty()) amount2 = "9.5|60"
    }
    // loans pack rate|tenure into amount2 for brevity
    var rate by remember { mutableStateOf(amount2.substringBefore('|', "")) }
    var tenure by remember { mutableStateOf(amount2.substringAfter('|', "")) }

    val amt = Money.parse(amount)
    val needsAmount = kind !in setOf(Kinds.LABELS, Kinds.CATEGORIES, Kinds.PLACES, Kinds.PEOPLE)
    val valid = name.isNotBlank() && (!needsAmount || (amt != null && amt > 0))

    fun save() {
        val d = date
        when (kind) {
            Kinds.BUDGETS -> repo.launch { upsertBudget(Budget(id, name, amt!!, cats.joinToString(","), freq, color)) }
            Kinds.GOALS -> repo.launch { upsertGoal(Goal(id, name, amt!!, Money.parse(amount2) ?: 0, d?.startMillis(), color)) }
            Kinds.DEBTS -> repo.launch { upsertDebt(Debt(id, name, debtType, amt!!, text2, d?.startMillis() ?: System.currentTimeMillis(), null, flag)) }
            Kinds.LOANS -> repo.launch { upsertLoan(Loan(id, name, text2, amt!!, rate.toDoubleOrNull() ?: 0.0, tenure.toIntOrNull() ?: 12, d?.startMillis() ?: System.currentTimeMillis())) }
            Kinds.RECURRING -> accountId?.let { acc ->
                repo.launch { upsertRecurring(Recurring(id, name, amt!!, type, acc, categoryId, freq, (d ?: LocalDate.now()).atTime(9, 0).millis(), !flag)) }
            }
            Kinds.ASSETS -> repo.launch { upsertAsset(Asset(id, name, text2.ifBlank { "Other" }, amt!!, amount2)) }
            Kinds.SPLITS -> {
                val people = text2.split(',').map { it.trim() }.filter { it.isNotBlank() }
                if (people.isNotEmpty()) {
                    val each = amt!! / people.size
                    val rem = amt - each * people.size
                    repo.launch { saveSplit(SplitBill(id, name, amt), people.mapIndexed { i, p -> SplitShare(splitId = id, person = p, amount = each + if (i == 0) rem else 0) }) }
                }
            }
            Kinds.TEMPLATES -> repo.launch { upsertTemplate(Template(id, name, amt!!, type, accountId, categoryId)) }
            Kinds.LABELS -> repo.launch { upsertLabel(Label(id, name, color)) }
            Kinds.CATEGORIES -> repo.launch { upsertCategory(Category(id, name, icon, color, if (type == TxType.TRANSFER) TxType.EXPENSE else type)) }
            Kinds.PLACES -> repo.launch { upsertPlace(Place(id, name, text2)) }
            Kinds.PEOPLE -> repo.launch { upsertPerson(Person(id, name)) }
        }
        close()
    }

    fun delete() {
        when (kind) {
            Kinds.BUDGETS -> data.budgets.find { it.id == id }?.let { repo.launch { deleteBudget(it) } }
            Kinds.GOALS -> data.goals.find { it.id == id }?.let { repo.launch { unlinkGoal(it.id); deleteGoal(it) } }
            Kinds.DEBTS -> data.debts.find { it.id == id }?.let { repo.launch { deleteDebt(it) } }
            Kinds.LOANS -> data.loans.find { it.id == id }?.let { repo.launch { deleteLoan(it) } }
            Kinds.RECURRING -> data.recurring.find { it.id == id }?.let { repo.launch { deleteRecurring(it) } }
            Kinds.ASSETS -> data.assets.find { it.id == id }?.let { repo.launch { deleteAsset(it) } }
            Kinds.SPLITS -> data.splitBills.find { it.id == id }?.let { repo.launch { deleteSharesFor(it.id); deleteSplitBill(it) } }
            Kinds.TEMPLATES -> data.templates.find { it.id == id }?.let { repo.launch { deleteTemplate(it) } }
            Kinds.LABELS -> data.labels.find { it.id == id }?.let { repo.launch { clearLabelLinks(it.id); deleteLabel(it) } }
            Kinds.CATEGORIES -> data.categories.find { it.id == id }?.let { cat ->
                // Also drop the category from any budget that tracked it, so the budget doesn't silently stop counting.
                val budgets = data.budgets.filter { cat.id in Stats.budgetCategoryIds(it) }
                repo.launch {
                    budgets.forEach { b -> upsertBudget(b.copy(categoryIds = (Stats.budgetCategoryIds(b) - cat.id).joinToString(","))) }
                    unlinkCategory(cat.id); deleteCategory(cat)
                }
            }
            Kinds.PLACES -> data.places.find { it.id == id }?.let { repo.launch { deletePlace(it) } }
            Kinds.PEOPLE -> data.people.find { it.id == id }?.let { repo.launch { deletePerson(it) } }
        }
        close()
    }

    FormDialog(title, close, ::save, valid, if (id != 0L) ::delete else null) {
        val nameLabel = when (kind) { Kinds.DEBTS -> "Person name"; Kinds.SPLITS -> "What was it for?"; else -> "Name" }
        FilledField(name, { name = it }, nameLabel)
        if (needsAmount) {
            FilledField(amount, { amount = it }, when (kind) {
                Kinds.BUDGETS -> "Limit"; Kinds.GOALS -> "Target amount"; Kinds.LOANS -> "Principal"; Kinds.ASSETS -> "Current value"; Kinds.SPLITS -> "Total bill"; else -> "Amount"
            }, keyboard = KeyboardType.Decimal)
        }
        when (kind) {
            Kinds.BUDGETS -> {
                Text("Period", style = MaterialTheme.typography.labelLarge)
                ChipFlow { listOf(Frequency.WEEKLY, Frequency.MONTHLY, Frequency.YEARLY).forEach { f -> SelectChip(f.name.cap(), freq == f, { freq = f }) } }
                Text("Which categories count toward this budget?", style = MaterialTheme.typography.labelLarge)
                Text("Expenses in these categories reduce the budget automatically. Pick none to count all expenses.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ChipFlow {
                    data.categories.filter { it.type == TxType.EXPENSE }.forEach { c ->
                        SelectChip(c.name, c.id in cats, { cats = if (c.id in cats) cats - c.id else cats + c.id }, AppIcons.category(c.icon), c.color.asColor())
                    }
                }
                ColorPicker(Seed.palette, color) { color = it }
            }
            Kinds.GOALS -> {
                FilledField(amount2, { amount2 = it }, "Already saved (before using Pana)", keyboard = KeyboardType.Decimal,
                    supporting = "Optional starting amount. Add new savings with \"Add money\" so they're recorded.")
                DateRow("Deadline", date) { pickDate = true }
                ColorPicker(Seed.palette, color) { color = it }
            }
            Kinds.DEBTS -> {
                ChipFlow {
                    SelectChip("I lent", debtType == DebtType.LEND, { debtType = DebtType.LEND })
                    SelectChip("I borrowed", debtType == DebtType.BORROW, { debtType = DebtType.BORROW })
                }
                FilledField(text2, { text2 = it }, "Note")
                DateRow("Date", date) { pickDate = true }
                SwitchRow("Settled", flag) { flag = it }
            }
            Kinds.LOANS -> {
                FilledField(text2, { text2 = it }, "Lender (bank)")
                FilledField(rate, { rate = it }, "Interest rate % per year", keyboard = KeyboardType.Decimal)
                FilledField(tenure, { tenure = it.filter { c -> c.isDigit() } }, "Tenure (months)", keyboard = KeyboardType.Number)
                DateRow("Start date", date) { pickDate = true }
                val p = Money.parse(amount); val r = rate.toDoubleOrNull(); val n = tenure.toIntOrNull()
                if (p != null && r != null && n != null && n > 0) {
                    Text("EMI ≈ ${LocalMoney.current.format(Stats.emi(Loan(name = "", principal = p, annualRate = r, tenureMonths = n, startDate = 0)))}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Kinds.RECURRING, Kinds.TEMPLATES -> {
                ChipFlow { listOf(TxType.EXPENSE, TxType.INCOME).forEach { t -> SelectChip(t.name.cap(), type == t, { type = t; categoryId = null }) } }
                if (kind == Kinds.RECURRING) {
                    ChipFlow { Frequency.entries.forEach { f -> SelectChip(f.name.cap(), freq == f, { freq = f }) } }
                    DateRow("Next on", date ?: LocalDate.now()) { pickDate = true }
                }
                Text("Account", style = MaterialTheme.typography.labelLarge)
                ChipFlow { data.accounts.forEach { a -> SelectChip(a.name, accountId == a.id, { accountId = a.id }, AppIcons.account(a.type), a.color.asColor()) } }
                Text("Category", style = MaterialTheme.typography.labelLarge)
                ChipFlow { data.categories.filter { it.type == type }.forEach { c -> SelectChip(c.name, categoryId == c.id, { categoryId = c.id }, AppIcons.category(c.icon), c.color.asColor()) } }
                if (kind == Kinds.RECURRING) SwitchRow("Paused", flag) { flag = it }
            }
            Kinds.ASSETS -> {
                ChipFlow { listOf("Gold", "FD", "Stocks", "Mutual Funds", "Property", "Vehicle", "Other").forEach { k -> SelectChip(k, text2 == k, { text2 = k }) } }
                FilledField(amount2, { amount2 = it }, "Note")
            }
            Kinds.SPLITS -> FilledField(text2, { text2 = it }, "People (comma separated)", supporting = "Split equally. Include yourself if you shared.")
            Kinds.LABELS -> ColorPicker(Seed.palette, color) { color = it }
            Kinds.CATEGORIES -> {
                ChipFlow { listOf(TxType.EXPENSE, TxType.INCOME).forEach { t -> SelectChip(t.name.cap(), type == t, { type = t }) } }
                Text("Icon", style = MaterialTheme.typography.labelLarge)
                ChipFlow {
                    AppIcons.categoryIcons.forEach { (k, v) ->
                        Surface(onClick = { icon = k }, shape = RoundedCornerShape(12.dp), color = if (icon == k) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest) {
                            Icon(v, k, Modifier.padding(8.dp).size(20.dp), tint = if (icon == k) MaterialTheme.colorScheme.onPrimary else color.asColor())
                        }
                    }
                }
                ColorPicker(Seed.palette, color) { color = it }
            }
            Kinds.PLACES -> FilledField(text2, { text2 = it }, "Address / area (optional)")
        }
    }
    if (pickDate) DatePickDialog(date ?: LocalDate.now(), { pickDate = false }) { date = it }
}

@Composable
private fun DateRow(label: String, date: LocalDate?, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Event, null, tint = MaterialTheme.colorScheme.primary)
            Text("  $label", Modifier.weight(1f))
            Text(date?.fmtFull() ?: "Not set", style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun SwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(on, onChange)
    }
}

@Suppress("unused") private val h = Modifier.height(1.dp)
