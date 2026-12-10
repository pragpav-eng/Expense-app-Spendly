package com.spendly.app.ui.screens.transaction

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.spendly.app.data.Category
import com.spendly.app.data.DebtType
import com.spendly.app.data.Label
import com.spendly.app.data.Person
import com.spendly.app.data.Place
import com.spendly.app.data.Seed
import com.spendly.app.data.Stats
import com.spendly.app.data.Template
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.ConfirmDialog
import com.spendly.app.ui.components.DatePickDialog
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.NameDialog
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.SelectChip
import com.spendly.app.ui.components.TimePickDialog
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.components.dayLabel
import com.spendly.app.ui.components.txColor
import com.spendly.app.ui.nav.AccountEditRoute
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.theme.MoneyStyle
import com.spendly.app.util.Money
import com.spendly.app.util.millis
import com.spendly.app.util.toLocalDateTime
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import com.spendly.app.util.fmt as fmtTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditScreen(nav: NavController, route: TxEditRoute) {
    val repo = LocalRepo.current
    val data = appData()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val money = LocalMoney.current
    val cs = MaterialTheme.colorScheme

    var loaded by rememberSaveable { mutableStateOf(false) }
    var type by rememberSaveable { mutableStateOf(runCatching { TxType.valueOf(route.type) }.getOrDefault(TxType.EXPENSE)) }
    var title by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(if (route.epochDay != Long.MIN_VALUE) LocalDate.ofEpochDay(route.epochDay) else LocalDate.now()) }
    var time by rememberSaveable { mutableStateOf(LocalTime.now().withSecond(0).withNano(0)) }
    var accountId by rememberSaveable { mutableStateOf(route.accountId.takeIf { it > 0 }) }
    var toAccountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var categoryId by rememberSaveable { mutableStateOf(route.categoryId.takeIf { it > 0 }) }
    var personId by rememberSaveable { mutableStateOf(route.personId.takeIf { it > 0 }) }
    var placeId by rememberSaveable { mutableStateOf(route.placeId.takeIf { it > 0 }) }
    var debtId by rememberSaveable { mutableStateOf(route.debtId.takeIf { it > 0 }) }
    var loanId by rememberSaveable { mutableStateOf(route.loanId.takeIf { it > 0 }) }
    var excluded by rememberSaveable { mutableStateOf(false) }
    var goalId by rememberSaveable { mutableStateOf<Long?>(null) } // kept when editing a goal contribution
    var source by rememberSaveable { mutableStateOf("manual") }
    val labelIds = remember { mutableStateListOf<Long>() }
    val attachments = remember { mutableStateListOf<String>() }

    var dialog by remember { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // ---------- prefill: edit / template / sms
    LaunchedEffect(route, data.loaded) {
        if (loaded || !data.loaded) return@LaunchedEffect
        if (route.id > 0) {
            repo.dao.transaction(route.id)?.let { t ->
                type = t.type; title = t.title; amountText = Money.toInput(t.amount); note = t.note
                t.timestamp.toLocalDateTime().let { date = it.toLocalDate(); time = it.toLocalTime() }
                accountId = t.accountId; toAccountId = t.toAccountId; categoryId = t.categoryId
                personId = t.personId; placeId = t.placeId; debtId = t.debtId; loanId = t.loanId
                excluded = t.excluded; source = t.source; goalId = t.goalId
                labelIds.clear(); labelIds.addAll(repo.dao.labelIdsFor(t.id))
                attachments.clear(); attachments.addAll(t.attachments.lines().filter { it.isNotBlank() })
            }
        } else if (route.templateId > 0) {
            data.templates.firstOrNull { it.id == route.templateId }?.let { t ->
                type = t.type; title = t.title; amountText = Money.toInput(t.amount)
                accountId = t.accountId; categoryId = t.categoryId
            }
        } else if (route.smsId > 0) {
            repo.dao.pendingSmsById(route.smsId)?.let { s ->
                type = s.type; amountText = Money.toInput(s.amount); source = if (s.sender == "Shared") "share" else "sms"
                title = s.merchant.ifBlank { if (s.type == TxType.EXPENSE) "Payment" else "Received" }
                s.timestamp.toLocalDateTime().let { date = it.toLocalDate(); time = it.toLocalTime().withSecond(0).withNano(0) }
                accountId = data.accounts.firstOrNull { a -> s.accountHint.isNotBlank() && a.smsHint.isNotBlank() && s.accountHint.endsWith(a.smsHint) }?.id
                note = if (s.sender == "Shared") "Added from a shared message" else "Detected from ${s.sender}"
            }
        }
        if (route.id == 0L && route.labelId > 0 && route.labelId !in labelIds) labelIds.add(route.labelId)
        if (route.id == 0L && route.debtId > 0 && title.isBlank()) {
            data.debts.firstOrNull { it.id == route.debtId }?.let { d ->
                title = if (d.type == DebtType.LEND) "${d.personName} paid back" else "Paid back ${d.personName}"
            }
        }
        if (accountId == null) accountId = data.accounts.firstOrNull()?.id
        loaded = true
    }

    val attachPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { repo.importAttachment(uri)?.let { attachments.add(it) } }
    }

    val parsed = Money.parse(amountText)
    val isExpression = amountText.any { it in "+-*/" }
    val accent by animateColorAsState(txColor(type), label = "accent")

    fun buildTx(): Transaction? {
        val amt = parsed
        when {
            amt == null || amt <= 0 -> { error = "Enter a valid amount"; return null }
            accountId == null -> { error = "Pick an account"; return null }
            type == TxType.TRANSFER && (toAccountId == null || toAccountId == accountId) -> { error = "Pick a different destination account"; return null }
        }
        return Transaction(
            id = route.id,
            title = title.trim().ifBlank { data.categoryById[categoryId ?: -1]?.name ?: type.name.lowercase().replaceFirstChar { it.uppercase() } },
            amount = amt!!, type = type, accountId = accountId!!,
            toAccountId = if (type == TxType.TRANSFER) toAccountId else null,
            categoryId = if (type == TxType.TRANSFER) null else categoryId,
            personId = personId, placeId = placeId,
            debtId = debtId, loanId = if (type == TxType.EXPENSE) loanId else null,
            note = note.trim(), timestamp = LocalDateTime.of(date, time).millis(),
            excluded = excluded, attachments = attachments.joinToString("\n"), source = source, goalId = goalId,
        )
    }

    fun save(another: Boolean) {
        val tx = buildTx() ?: return
        repo.saveTransaction(tx, labelIds.toList(), route.smsId.takeIf { it > 0 })
        if (another) { title = ""; amountText = ""; note = ""; labelIds.clear(); attachments.clear(); error = null } else nav.popBackStack()
    }

    val typeName = type.name.lowercase()
    ScreenScaffold(
        title = if (route.id > 0) "Edit $typeName" else "New $typeName",
        onBack = { nav.popBackStack() },
        actions = { if (route.id > 0) IconButton(onClick = { dialog = "delete" }) { Icon(Icons.Rounded.Delete, "Delete") } },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 16.dp).padding(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TypeSwitch(type) { type = it; categoryId = null }

                // ---------- amount hero
                Surface(shape = RoundedCornerShape(32.dp), color = Color.Transparent) {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.16f), cs.surfaceContainer)))
                            .padding(vertical = 22.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(if (type == TxType.INCOME) "You received" else if (type == TxType.TRANSFER) "You moved" else "You spent", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(money.symbol, style = MaterialTheme.typography.displaySmall.merge(MoneyStyle), color = accent.copy(alpha = 0.7f))
                            BasicTextField(
                                value = amountText,
                                onValueChange = { v -> amountText = v.filter { it.isDigit() || it in ".+-*/()" }.take(24); error = null },
                                textStyle = MaterialTheme.typography.displayMedium.merge(MoneyStyle).copy(color = accent, textAlign = TextAlign.Start),
                                singleLine = true,
                                cursorBrush = SolidColor(accent),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.width((amountText.length.coerceAtLeast(1) * 30 + 20).coerceAtMost(280).dp),
                                decorationBox = { inner ->
                                    Box { if (amountText.isEmpty()) Text("0", style = MaterialTheme.typography.displayMedium.merge(MoneyStyle), color = accent.copy(alpha = 0.35f)); inner() }
                                },
                            )
                        }
                        Text(
                            if (isExpression && parsed != null) "= ${money.format(parsed)}" else "Tip: type 250+120 to add up",
                            style = MaterialTheme.typography.labelMedium, color = if (isExpression) accent else cs.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniPill(Icons.Rounded.Event, dayLabel(date)) { dialog = "date" }
                            MiniPill(Icons.Rounded.Schedule, time.fmtTime()) { dialog = "time" }
                        }
                    }
                }

                // ---------- what & notes in one quiet card
                Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainer) {
                    Column {
                        PlainField(title, { title = it }, when (type) { TxType.EXPENSE -> "What was it for?"; TxType.INCOME -> "Where from?"; TxType.TRANSFER -> "Note (optional)" })
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant)
                        PlainField(note, { note = it }, "Add a note", singleLine = false)
                    }
                }

                // ---------- accounts carousel
                Label(if (type == TxType.TRANSFER) "From" else if (type == TxType.INCOME) "Into" else "Paid with")
                AccountCarousel(data, accountId, exclude = null, onAdd = { nav.navigate(AccountEditRoute()) }) { accountId = it }
                if (type == TxType.TRANSFER) {
                    Label("To")
                    AccountCarousel(data, toAccountId, exclude = accountId, onAdd = null) { toAccountId = it }
                } else {
                    // ---------- category bubbles
                    Label("Category")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 5) {
                        data.categories.filter { it.type == type }.forEach { c ->
                            CategoryBubble(AppIcons.category(c.icon), c.color.asColor(), c.name, categoryId == c.id, Modifier.weight(1f)) {
                                categoryId = if (categoryId == c.id) null else c.id
                            }
                        }
                        CategoryBubble(Icons.Rounded.Add, cs.onSurfaceVariant, "New", false, Modifier.weight(1f)) { dialog = "category" }
                    }
                }

                // ---------- which budget this expense will count toward (live)
                if (type == TxType.EXPENSE) {
                    val budget = Stats.budgetsForCategory(categoryId, data.budgets).firstOrNull()
                    if (budget != null) {
                        val already = Stats.budgetSpent(budget, data.transactions.filter { it.id != route.id })
                        val after = budget.limit - already - (parsed ?: 0L)
                        val over = after < 0
                        Surface(
                            onClick = { nav.navigate(com.spendly.app.ui.nav.BudgetDetailRoute(budget.id)) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (over) cs.errorContainer else cs.secondaryContainer,
                        ) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Savings, null, Modifier.size(18.dp), tint = if (over) cs.onErrorContainer else cs.onSecondaryContainer)
                                Text(
                                    "  Counts toward ${budget.name} · " + if (over) "${money.format(-after)} over" else "${money.format(after)} left",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (over) cs.onErrorContainer else cs.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                // ---------- extra details as chips that open sheets
                Label("Details")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailChip(Icons.AutoMirrored.Rounded.Label, labelIds.mapNotNull { data.labelById[it]?.name }.joinToString().ifBlank { null }, "Labels") { sheet = "label" }
                    if (type == TxType.EXPENSE && data.budgets.isNotEmpty()) {
                        DetailChip(Icons.Rounded.Savings, Stats.budgetsForCategory(categoryId, data.budgets).firstOrNull()?.let { "Budget · ${it.name}" }, "Budget") { sheet = "budget" }
                    }
                    DetailChip(Icons.Rounded.Person, data.personById[personId ?: -1]?.name, "Payee") { sheet = "person" }
                    DetailChip(Icons.Rounded.Place, data.placeById[placeId ?: -1]?.name, "Place") { sheet = "place" }
                    DetailChip(Icons.Rounded.CurrencyExchange, data.debts.firstOrNull { it.id == debtId }?.personName?.let { "Debt · $it" }, "Lend / borrow") { sheet = "debt" }
                    if (type == TxType.EXPENSE && data.loans.isNotEmpty()) {
                        DetailChip(Icons.Rounded.AccountBalance, data.loans.firstOrNull { it.id == loanId }?.name?.let { "EMI · $it" }, "Loan EMI") { sheet = "loan" }
                    }
                    DetailChip(Icons.Rounded.AttachFile, if (attachments.isEmpty()) null else "${attachments.size} attached", "Attach") {
                        attachPicker.launch(arrayOf("image/*", "application/pdf"))
                    }
                    DetailChip(Icons.Rounded.VisibilityOff, if (excluded) "Excluded from stats" else null, "Exclude from stats") { excluded = !excluded }
                }
                attachments.forEach { name ->
                    Surface(
                        onClick = {
                            val f = File(repo.attachmentsDir(), name)
                            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, ctx.contentResolver.getType(uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                        },
                        shape = RoundedCornerShape(16.dp), color = cs.surfaceContainer,
                    ) {
                        Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AttachFile, null, Modifier.size(18.dp), tint = cs.primary)
                            Text("  ${if (name.endsWith("pdf")) "PDF document" else "Photo"} · private", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = { attachments.remove(name) }) { Icon(Icons.Rounded.Close, "Remove") }
                        }
                    }
                }
                error?.let { Text(it, color = cs.error, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp)) }
            }

            // ---------- save bar
            // No navigationBarsPadding here: the Scaffold's content padding already includes the nav bar.
            Row(
                Modifier.align(Alignment.BottomCenter).imePadding().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { save(false) },
                    modifier = Modifier.weight(1f).height(60.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (com.spendly.app.ui.theme.LocalFinance.current.dark) Color(0xFF0B1115) else Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Check, null)
                    // Shrinks to fit instead of cutting off the amount ("Update expense · ₹5…").
                    com.spendly.app.ui.components.FitText(
                        "  ${if (route.id > 0) "Update" else "Save"} $typeName" + (parsed?.takeIf { it > 0 }?.let { " · ${money.format(it)}" } ?: ""),
                        style = MaterialTheme.typography.titleMedium, minFontSize = 11.sp, marquee = false,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box {
                    Surface(onClick = { menu = true }, shape = RoundedCornerShape(22.dp), color = cs.surfaceContainerHighest, modifier = Modifier.size(60.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MoreVert, "More save options") }
                    }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(text = { Text("Save & add another") }, onClick = { menu = false; save(true) })
                        DropdownMenuItem(text = { Text("Save as quick-add template") }, onClick = {
                            menu = false
                            buildTx()?.let { t ->
                                repo.launch { upsertTemplate(Template(title = t.title, amount = t.amount, type = t.type, accountId = t.accountId, categoryId = t.categoryId)) }
                                error = null
                            }
                        })
                    }
                }
            }
        }
    }

    // ---------- pickers as sheets
    sheet?.let { s ->
        ModalBottomSheet(onDismissRequest = { sheet = null }) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    when (s) { "label" -> "Labels"; "person" -> "Payee"; "place" -> "Place"; "debt" -> "Link to lend / borrow"; "budget" -> "Count toward a budget"; else -> "Loan EMI" },
                    style = MaterialTheme.typography.headlineSmall,
                )
                ChipFlow {
                    when (s) {
                        "label" -> {
                            data.labels.forEach { l -> SelectChip(l.name, l.id in labelIds, { if (l.id in labelIds) labelIds.remove(l.id) else labelIds.add(l.id) }, Icons.AutoMirrored.Rounded.Label, l.color.asColor()) }
                            AddChip { dialog = "label" }
                        }
                        "budget" -> {
                            Text(
                                "Budgets follow categories: picking a budget selects its category, so this expense counts toward it.",
                                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                            )
                            data.budgets.forEach { b ->
                                val ids = Stats.budgetCategoryIds(b)
                                val left = b.limit - Stats.budgetSpent(b, data.transactions)
                                SelectChip(
                                    "${b.name} · ${money.compact(left)} left",
                                    categoryId != null && categoryId in ids,
                                    {
                                        // Keep the current category if it already belongs to this budget.
                                        if (ids.isNotEmpty() && categoryId !in ids) categoryId = ids.first()
                                        sheet = null
                                    },
                                    Icons.Rounded.Savings, b.color.asColor(),
                                )
                            }
                        }
                        "person" -> {
                            data.people.forEach { p -> SelectChip(p.name, personId == p.id, { personId = if (personId == p.id) null else p.id; sheet = null }, Icons.Rounded.Person) }
                            AddChip { dialog = "person" }
                        }
                        "place" -> {
                            data.places.forEach { p -> SelectChip(p.name, placeId == p.id, { placeId = if (placeId == p.id) null else p.id; sheet = null }, Icons.Rounded.Place) }
                            AddChip { dialog = "place" }
                        }
                        "debt" -> {
                            val open = data.debts.filter { !Stats.debtSettled(it, data.transactions) }
                            if (open.isEmpty()) Text("Nothing open. Add one from Home › Lend & Borrow.", color = cs.onSurfaceVariant)
                            else Text(
                                "This records a repayment: money coming back for what you lent, or money you pay back for what you borrowed.",
                                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                            )
                            open.forEach { d ->
                                SelectChip("${if (d.type == DebtType.LEND) "Lent to" else "Borrowed from"} ${d.personName} · ${money.compact(Stats.debtRemaining(d, data.transactions))} left",
                                    debtId == d.id, {
                                        debtId = if (debtId == d.id) null else d.id
                                        if (debtId != null) {
                                            // Repayment direction: LEND is repaid by income, BORROW by an expense.
                                            val repay = if (d.type == DebtType.LEND) TxType.INCOME else TxType.EXPENSE
                                            if (type != repay) { type = repay; categoryId = null }
                                            if (personId == null) personId = data.people.firstOrNull { it.name.equals(d.personName, ignoreCase = true) }?.id
                                            if (title.isBlank()) title = if (d.type == DebtType.LEND) "${d.personName} paid back" else "Paid back ${d.personName}"
                                        }
                                        sheet = null
                                    })
                            }
                        }
                        else -> data.loans.forEach { l ->
                            SelectChip("${l.name} · EMI ${money.compact(Stats.emi(l))}", loanId == l.id, {
                                loanId = if (loanId == l.id) null else l.id
                                if (loanId != null && amountText.isBlank()) amountText = Money.toInput(Stats.emi(l))
                                sheet = null
                            })
                        }
                    }
                }
            }
        }
    }

    when (dialog) {
        "date" -> DatePickDialog(date, { dialog = null }) { date = it }
        "time" -> TimePickDialog(time, { dialog = null }) { time = it }
        "delete" -> ConfirmDialog("Delete this transaction?", "This can't be undone.", onDismiss = { dialog = null }) {
            // App scope: the screen closes immediately, which would cancel a screen-scoped job mid-delete.
            repo.launch { transaction(route.id)?.let { repo.deleteTransaction(it) } }
            dialog = null; nav.popBackStack()
        }
        "category" -> NameDialog("New category", onDismiss = { dialog = null }) { n ->
            repo.launch { categoryId = upsertCategory(Category(name = n, icon = "info", color = Seed.palette.random(), type = type)) }
            dialog = null
        }
        "label" -> NameDialog("New label", onDismiss = { dialog = null }) { n ->
            repo.launch { labelIds.add(upsertLabel(Label(name = n, color = Seed.palette.random()))) }
            dialog = null
        }
        "place" -> NameDialog("New place", onDismiss = { dialog = null }) { n ->
            repo.launch { placeId = upsertPlace(Place(name = n)) }
            dialog = null; sheet = null
        }
        "person" -> NameDialog("New person", onDismiss = { dialog = null }) { n ->
            repo.launch { personId = upsertPerson(Person(name = n)) }
            dialog = null; sheet = null
        }
    }
}

@Composable
private fun TypeSwitch(type: TxType, onChange: (TxType) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceContainer) {
        Row(Modifier.padding(5.dp)) {
            TxType.entries.forEach { t ->
                val sel = t == type
                val c = txColor(t)
                val bg by animateColorAsState(if (sel) c.copy(alpha = 0.22f) else Color.Transparent, label = "t")
                Surface(onClick = { onChange(t) }, shape = RoundedCornerShape(16.dp), color = bg, modifier = Modifier.weight(1f).height(44.dp)) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        if (sel) { Box(Modifier.size(8.dp).clip(CircleShape).background(c)); Spacer(Modifier.width(8.dp)) }
                        Text(t.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge, color = if (sel) c else cs.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPill(icon: ImageVector, text: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text("  $text", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PlainField(value: String, onChange: (String) -> Unit, placeholder: String, singleLine: Boolean = true) {
    TextField(
        value, onChange, placeholder = { Text(placeholder) }, singleLine = singleLine,
        modifier = Modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
}

@Composable
private fun AccountCarousel(data: com.spendly.app.data.AppData, selected: Long?, exclude: Long?, onAdd: (() -> Unit)?, onSelect: (Long) -> Unit) {
    val money = LocalMoney.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
        items(data.accounts.filter { !it.archived && it.id != exclude }, key = { it.id }) { a ->
            val sel = a.id == selected
            val c = a.color.asColor()
            Surface(
                onClick = { onSelect(a.id) },
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = if (sel) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface) else null,
                modifier = Modifier.width(138.dp).height(84.dp),
            ) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(c, androidx.compose.ui.graphics.lerp(c, Color.Black, 0.4f)))).padding(12.dp)) {
                    Icon(AppIcons.account(a.type), null, Modifier.size(18.dp).align(Alignment.TopStart), tint = Color.White.copy(alpha = 0.85f))
                    if (sel) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp).align(Alignment.TopEnd), tint = Color.White)
                    Column(Modifier.align(Alignment.BottomStart)) {
                        Text(a.name, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(money.compact(Stats.accountBalance(a, data.transactions)), style = MaterialTheme.typography.labelMedium.merge(MoneyStyle), color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
        if (onAdd != null) item {
            Surface(onClick = onAdd, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.width(84.dp).height(84.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Add", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun CategoryBubble(icon: ImageVector, tint: Color, name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick, shape = CircleShape,
            color = if (selected) tint else tint.copy(alpha = 0.14f),
            border = if (selected) BorderStroke(3.dp, cs.onSurface.copy(alpha = 0.9f)) else null,
            modifier = Modifier.size(54.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(if (selected) Icons.Rounded.Check else icon, name, Modifier.size(24.dp), tint = if (selected) Color(0xFF0B1115) else tint)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (selected) cs.onSurface else cs.onSurfaceVariant)
    }
}

@Composable
private fun DetailChip(icon: ImageVector, value: String?, placeholder: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val set = value != null
    Surface(
        onClick = onClick, shape = RoundedCornerShape(14.dp),
        color = if (set) cs.primaryContainer else cs.surfaceContainer,
        border = if (set) null else BorderStroke(1.dp, cs.outlineVariant),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(16.dp), tint = if (set) cs.onPrimaryContainer else cs.primary)
            Text("  ${value ?: placeholder}", style = MaterialTheme.typography.labelLarge, color = if (set) cs.onPrimaryContainer else cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ChipFlow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
fun AddChip(onClick: () -> Unit) {
    SelectChip("Add", false, onClick, Icons.Rounded.Add)
}
