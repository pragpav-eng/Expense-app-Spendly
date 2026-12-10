package com.spendly.app.ui.screens.search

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.spendly.app.data.Stats
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.SelectChip
import com.spendly.app.ui.components.SpendlyCard
import com.spendly.app.ui.components.StatPair
import com.spendly.app.ui.components.ContextAddBar
import com.spendly.app.ui.components.TransactionDayGroup
import com.spendly.app.ui.components.TransactionRow
import com.spendly.app.ui.components.groupByDay
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.appSettings
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.nav.SearchRoute
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.screens.home.Avatar
import com.spendly.app.ui.screens.transaction.ChipFlow
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.Export
import com.spendly.app.util.endMillis
import com.spendly.app.util.startMillis
import java.time.LocalDate
import java.time.YearMonth

enum class Sort(val label: String) { NEW("Date (new-old)"), OLD("Date (old-new)"), HIGH("Amount (high-low)"), LOW("Amount (low-high)") }
enum class Range(val label: String) { ALL("All time"), THIS_MONTH("This month"), LAST_MONTH("Last month"), THREE_MONTHS("Last 3 months"), THIS_YEAR("This year") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(nav: NavController, route: SearchRoute, openProfile: () -> Unit) {
    val data = appData()
    val settings = appSettings()
    val fin = LocalFinance.current
    val ctx = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(Sort.NEW) }
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var type by rememberSaveable { mutableStateOf<TxType?>(null) }
    var range by rememberSaveable { mutableStateOf(Range.ALL) }
    var accountIds by rememberSaveable { mutableStateOf(if (route.accountId > 0) setOf(route.accountId) else emptySet()) }
    var categoryIds by rememberSaveable { mutableStateOf(if (route.categoryId > 0) setOf(route.categoryId) else emptySet()) }
    var includeExcluded by rememberSaveable { mutableStateOf(true) }
    val subScreen = route.title.isNotEmpty()

    val results = remember(data, query, sort, type, range, accountIds, categoryIds, includeExcluded, route) {
        val q = query.trim().lowercase()
        val today = LocalDate.now()
        val (from, to) = when (range) {
            Range.ALL -> Long.MIN_VALUE to Long.MAX_VALUE
            Range.THIS_MONTH -> YearMonth.now().let { it.startMillis() to it.endMillis() }
            Range.LAST_MONTH -> YearMonth.now().minusMonths(1).let { it.startMillis() to it.endMillis() }
            Range.THREE_MONTHS -> YearMonth.now().minusMonths(2).startMillis() to today.endMillis()
            Range.THIS_YEAR -> today.withDayOfYear(1).startMillis() to today.endMillis()
        }
        data.transactions.asSequence()
            .filter { it.timestamp in from..to }
            .filter { type == null || it.type == type }
            .filter { includeExcluded || !it.excluded }
            .filter { accountIds.isEmpty() || it.accountId in accountIds || it.toAccountId in accountIds }
            .filter { categoryIds.isEmpty() || it.categoryId in categoryIds }
            .filter { route.labelId == 0L || data.labelsByTx[it.id]?.contains(route.labelId) == true }
            .filter { route.personId == 0L || it.personId == route.personId }
            .filter { route.placeId == 0L || it.placeId == route.placeId }
            .filter { t ->
                q.isEmpty() || t.title.lowercase().contains(q) || t.note.lowercase().contains(q) ||
                    data.categoryById[t.categoryId ?: -1]?.name?.lowercase()?.contains(q) == true ||
                    data.accountById[t.accountId]?.name?.lowercase()?.contains(q) == true ||
                    com.spendly.app.util.Money.toInput(t.amount).contains(q)
            }
            .toList()
            .let { l ->
                when (sort) {
                    Sort.NEW -> l.sortedByDescending { it.timestamp }
                    Sort.OLD -> l.sortedBy { it.timestamp }
                    Sort.HIGH -> l.sortedByDescending { it.amount }
                    Sort.LOW -> l.sortedBy { it.amount }
                }
            }
    }
    val totals = remember(results) { Stats.flow(results) }
    val activeFilters = listOf(type != null, range != Range.ALL, accountIds.isNotEmpty(), categoryIds.isNotEmpty(), !includeExcluded).count { it }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Detail pages (a person, place, category…): a simple title bar — no search box or filter.
            if (subScreen) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                    com.spendly.app.ui.components.FitText(route.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f).padding(start = 4.dp), minFontSize = 16.sp)
                    IconButton(onClick = {
                        Export.share(ctx, "pana-transactions.csv", Export.csv(results, data))
                    }) { Icon(Icons.Rounded.IosShare, "Export CSV") }
                }
            } else item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        query, { query = it },
                        placeholder = { Text("Search", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Clear") } },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(onClick = { showFilter = true }, shape = RoundedCornerShape(16.dp), color = if (activeFilters > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(52.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            BadgedBox(badge = { if (activeFilters > 0) Badge { Text("$activeFilters") } }) {
                                Icon(Icons.Rounded.FilterList, "Filter", tint = if (activeFilters > 0) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    IconButton(onClick = {
                        Export.share(ctx, "pana-transactions.csv", Export.csv(results, data))
                    }) { Icon(Icons.Rounded.IosShare, "Export CSV") }
                    Avatar(settings.userName, openProfile)
                }
            }
            item {
                SpendlyCard(padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            if (route.personId > 0) {
                                // Person ledger: what you gave minus what they paid back.
                                val bal = Stats.personLedger(route.personId, data.transactions).balance
                                Text("Balance with ${route.title}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                com.spendly.app.ui.components.MoneyText(kotlin.math.abs(bal), style = MaterialTheme.typography.headlineSmall,
                                    color = if (bal > 0) fin.income else if (bal < 0) fin.expense else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(if (bal > 0) "${route.title} owes you" else if (bal < 0) "You owe ${route.title}" else "Settled up",
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text("Net of ${results.size} results", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                com.spendly.app.ui.components.MoneyText(totals.net, style = MaterialTheme.typography.headlineSmall, color = if (totals.net >= 0) fin.income else fin.expense)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    com.spendly.app.ui.components.StackedBar(
                        listOf(com.spendly.app.ui.components.Slice(totals.income, fin.income), com.spendly.app.ui.components.Slice(totals.expense, fin.expense)),
                        Modifier.fillMaxWidth().height(10.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row {
                        StatPair("↓ In", totals.income, fin.income, Modifier.weight(1f))
                        StatPair("↑ Out", totals.expense, fin.expense)
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text("${results.size} transactions", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Surface(onClick = { sort = Sort.entries[(sort.ordinal + 1) % Sort.entries.size] }, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(sort.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
            if (results.isEmpty()) item {
                if (subScreen && query.isBlank() && activeFilters == 0) {
                    EmptyState(Icons.Rounded.SearchOff, "No transactions yet", "Tap “Add expense” below to add the first one")
                } else {
                    EmptyState(Icons.Rounded.SearchOff, "No transactions found", "Try a different search or filter")
                }
            }
            if (sort == Sort.NEW || sort == Sort.OLD) {
                groupByDay(results).forEach { (day, list) ->
                    item(key = "d$day") { TransactionDayGroup(day, list, data) { nav.navigate(TxEditRoute(id = it.id)) } }
                }
            } else if (results.isNotEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column { results.forEach { tx -> TransactionRow(tx, data) { nav.navigate(TxEditRoute(id = tx.id)) } } }
                    }
                }
            }
        }

        // Detail pages get a context-aware "add" bar so new entries are pre-linked.
        if (subScreen) {
            fun add(type: String) = nav.navigate(
                TxEditRoute(
                    type = type, personId = route.personId, placeId = route.placeId,
                    categoryId = route.categoryId, labelId = route.labelId, accountId = route.accountId,
                ),
            )
            // One button; the form's Expense/Income switch covers repayments ("got back").
            val catIsIncome = route.categoryId > 0 && data.categoryById[route.categoryId]?.type == TxType.INCOME
            ContextAddBar(
                if (catIsIncome) "Add income" else "Add expense",
                { add(if (catIsIncome) "INCOME" else "EXPENSE") },
                Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    if (showFilter) {
        ModalBottomSheet(onDismissRequest = { showFilter = false }) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Filters", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { type = null; range = Range.ALL; accountIds = emptySet(); categoryIds = emptySet(); includeExcluded = true }) { Text("Reset") }
                }
                Text("Type", style = MaterialTheme.typography.titleSmall)
                ChipFlow {
                    SelectChip("All", type == null, { type = null })
                    TxType.entries.forEach { t -> SelectChip(t.name.lowercase().replaceFirstChar { it.uppercase() }, type == t, { type = t }) }
                }
                Text("Date", style = MaterialTheme.typography.titleSmall)
                ChipFlow { Range.entries.forEach { r -> SelectChip(r.label, range == r, { range = r }) } }
                Text("Accounts", style = MaterialTheme.typography.titleSmall)
                ChipFlow {
                    data.accounts.forEach { a ->
                        SelectChip(a.name, a.id in accountIds, { accountIds = if (a.id in accountIds) accountIds - a.id else accountIds + a.id }, AppIcons.account(a.type), a.color.asColor())
                    }
                }
                Text("Categories", style = MaterialTheme.typography.titleSmall)
                ChipFlow {
                    data.categories.forEach { c ->
                        SelectChip(c.name, c.id in categoryIds, { categoryIds = if (c.id in categoryIds) categoryIds - c.id else categoryIds + c.id }, AppIcons.category(c.icon), c.color.asColor())
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Include excluded transactions", Modifier.weight(1f))
                    Switch(includeExcluded, { includeExcluded = it })
                }
                Spacer(Modifier.height(4.dp))
                Button(onClick = { showFilter = false }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Show ${results.size} results") }
                Spacer(Modifier.width(1.dp))
            }
        }
    }
}
