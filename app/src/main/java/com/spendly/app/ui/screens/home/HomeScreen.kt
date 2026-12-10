package com.spendly.app.ui.screens.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.spendly.app.data.AppData
import com.spendly.app.data.HomeSection
import com.spendly.app.data.Stats
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.CalendarHeatmap
import com.spendly.app.ui.components.CardTitle
import com.spendly.app.ui.components.ChartSeries
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.Legend
import com.spendly.app.ui.components.LineChart
import com.spendly.app.ui.components.LineStyle
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.SpendlyCard
import com.spendly.app.ui.components.TransactionDayGroup
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.appSettings
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.components.groupByDay
import com.spendly.app.ui.nav.AccountsRoute
import com.spendly.app.ui.nav.CalendarRoute
import com.spendly.app.ui.nav.CustomizeRoute
import com.spendly.app.ui.nav.Kinds
import com.spendly.app.ui.nav.ManageRoute
import com.spendly.app.ui.nav.SearchRoute
import com.spendly.app.ui.nav.SmsInboxRoute
import com.spendly.app.ui.nav.TrendRoute
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.ui.theme.MoneyStyle
import com.spendly.app.util.fmtShort
import com.spendly.app.util.greeting
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(nav: NavController, openProfile: () -> Unit) {
    val data = appData()
    val settings = appSettings()
    val repo = LocalRepo.current
    val ym = YearMonth.now()

    val month = remember(data.transactions) { Stats.flow(Stats.inMonth(data.transactions, ym)) }
    val prev = remember(data.transactions) { Stats.flow(Stats.inMonth(data.transactions, ym.minusMonths(1))) }
    val total = remember(data) { Stats.totalBalance(data) }

    LazyColumn(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---------- header: avatar + greeting on the left, actions on the right
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(settings.userName, openProfile)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(greeting(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    com.spendly.app.ui.components.FitText(settings.userName.ifBlank { "there" }, style = MaterialTheme.typography.titleLarge, minFontSize = 14.sp)
                }
                if (data.pendingSms.isNotEmpty()) {
                    Surface(onClick = { nav.navigate(SmsInboxRoute) }, shape = CircleShape, color = MaterialTheme.colorScheme.secondary) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Sms, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondary)
                            Text(" ${data.pendingSms.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondary)
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Surface(onClick = { nav.navigate(CustomizeRoute) }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Tune, "Customize home") }
                }
            }
        }

        item {
            BalanceHero(
                total = total, income = month.income, expense = month.expense,
                prevIncome = prev.income, prevExpense = prev.expense, accounts = data.accounts.size,
                hidden = settings.hideAmounts,
                onToggleHide = { repo.settings { setHideAmounts(!settings.hideAmounts) } },
                onOpen = { nav.navigate(AccountsRoute) },
            )
        }

        // Backup reminder: shown once there's real data and no backup in 14 days (or ever). "Later" = 7 days.
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        if (data.transactions.size >= 10 && now - settings.lastBackupAt > 14 * day && now > settings.backupSnoozeUntil) item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, end = 12.dp, bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudUpload, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Back up your data", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text(
                                if (settings.lastBackupAt == 0L) "You haven't made a backup yet" else "Last backup ${(now - settings.lastBackupAt) / day} days ago",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                    // Buttons get their own row so the message never gets squeezed on small phones.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        androidx.compose.material3.TextButton(onClick = { repo.settings { snoozeBackupReminder(now + 7 * day) } }) {
                            Text("Later", color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        androidx.compose.material3.FilledTonalButton(onClick = { nav.navigate(com.spendly.app.ui.nav.BackupRoute) }) { Text("Back up now") }
                    }
                }
            }
        }

        settings.sections.filter { it.enabled }.forEach { section ->
            when (section.key) {
                HomeSection.OVERVIEW -> bento(settings.cards.filter { it.enabled }.map { it.key }, data, nav)

                HomeSection.SMS -> if (data.pendingSms.isNotEmpty()) item {
                    Surface(onClick = { nav.navigate(SmsInboxRoute) }, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${data.pendingSms.size} new from your bank", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                Text("Detected on-device · tap to review", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }

                HomeSection.TEMPLATES -> item {
                    Column {
                        SectionLabel("Quick add", "Edit") { nav.navigate(ManageRoute(Kinds.TEMPLATES)) }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(data.templates, key = { it.id }) { t ->
                                val cat = t.categoryId?.let { data.categoryById[it] }
                                Bubble(AppIcons.category(cat?.icon), cat?.color?.asColor() ?: MaterialTheme.colorScheme.primary, t.title, LocalMoney.current.compact(t.amount)) {
                                    nav.navigate(TxEditRoute(templateId = t.id))
                                }
                            }
                            item { Bubble(Icons.Rounded.Add, MaterialTheme.colorScheme.onSurfaceVariant, "New", "") { nav.navigate(ManageRoute(Kinds.TEMPLATES)) } }
                        }
                    }
                }

                HomeSection.CALENDAR -> item {
                    SpendlyCard(onClick = { nav.navigate(CalendarRoute) }) {
                        CardTitle(Icons.Rounded.CalendarMonth, ym.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " at a glance")
                        Spacer(Modifier.height(12.dp))
                        CalendarHeatmap(ym, remember(data.transactions) { Stats.dailyExpense(data.transactions, ym) })
                    }
                }

                HomeSection.TREND -> item { TrendCard(data, onClick = { nav.navigate(TrendRoute) }) }

                HomeSection.BUDGETS -> if (data.budgets.isNotEmpty()) item {
                    Column {
                        SectionLabel("Budgets", "All") { nav.navigate(ManageRoute(Kinds.BUDGETS)) }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(data.budgets, key = { it.id }) { b ->
                                val spent = Stats.budgetSpent(b, data.transactions)
                                BudgetRingCard(
                                    b.name, spent, b.limit, b.color.asColor(),
                                    onClick = { nav.navigate(com.spendly.app.ui.nav.BudgetDetailRoute(b.id)) },
                                    // "+" adds an expense pre-set to this budget's category, so it counts here.
                                    onAdd = { nav.navigate(TxEditRoute(type = "EXPENSE", categoryId = Stats.budgetCategoryIds(b).firstOrNull() ?: 0)) },
                                )
                            }
                        }
                    }
                }

                HomeSection.RECENT -> {
                    item { SectionLabel("Activity", "See all") { nav.navigate(SearchRoute(title = "All transactions")) } }
                    val recent = data.transactions.take(8)
                    if (recent.isEmpty()) item { EmptyState(Icons.Rounded.AutoAwesome, "No transactions yet", "Tap + below to add your first one") }
                    groupByDay(recent).forEach { (day, list) ->
                        item(key = "day$day") { TransactionDayGroup(day, list, data) { nav.navigate(TxEditRoute(id = it.id)) } }
                    }
                }
            }
        }
    }
}

/** Lays out overview cards as a bento grid: wide heroes, paired small tiles, and a chip strip. */
private fun androidx.compose.foundation.lazy.LazyListScope.bento(cards: List<com.spendly.app.data.HomeCard>, data: AppData, nav: NavController) {
    if (cards.isEmpty()) return
    item { SectionLabel("Overview") }
    val chips = cards.filter { tileSize(it) == TileSize.CHIP }
    var chipsPlaced = false
    val pending = mutableListOf<com.spendly.app.data.HomeCard>()
    fun flushPair() {
        if (pending.isEmpty()) return
        val row = pending.toList(); pending.clear()
        item(key = "pair_" + row.joinToString { it.name }) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { SmallTile(it, data, nav, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    cards.forEach { c ->
        when (tileSize(c)) {
            // A lone small tile waits for its partner, so rows are always full.
            TileSize.CHIP -> if (!chipsPlaced) {
                chipsPlaced = true
                item(key = "chips") { StatChipStrip(chips, data, nav) }
            }
            TileSize.WIDE -> item(key = "wide_${c.name}") { WideTile(c, data, nav) }
            TileSize.SMALL -> { pending += c; if (pending.size == 2) flushPair() }
        }
    }
    flushPair()
}

@Composable
private fun SectionLabel(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Surface(onClick = onAction, shape = CircleShape, color = Color.Transparent) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun Bubble(icon: ImageVector, tint: Color, title: String, sub: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp)) {
        Surface(onClick = onClick, shape = CircleShape, color = tint.copy(alpha = 0.16f), modifier = Modifier.size(58.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, title, tint = tint, modifier = Modifier.size(26.dp)) }
        }
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.labelSmall.merge(MoneyStyle), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BudgetRingCard(name: String, spent: Long, limit: Long, color: Color, onClick: () -> Unit, onAdd: () -> Unit) {
    val fin = LocalFinance.current
    val p = if (limit > 0) spent.toFloat() / limit else 0f
    val c = if (p > 1f) fin.expense else if (p > 0.8f) fin.warn else color
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.width(250.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                val track = MaterialTheme.colorScheme.surfaceContainerHighest
                Canvas(Modifier.matchParentSize()) {
                    val s = 6.dp.toPx(); val d = size.minDimension - s
                    drawArc(track, 0f, 360f, false, Offset(s / 2, s / 2), Size(d, d), style = Stroke(s))
                    drawArc(c, -90f, 360f * p.coerceAtMost(1f), false, Offset(s / 2, s / 2), Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
                }
                Text("${(p * 100).toInt()}%", style = MaterialTheme.typography.labelMedium.merge(MoneyStyle))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                MoneyText(limit - spent, compact = true, style = MaterialTheme.typography.titleMedium, color = if (spent > limit) fin.expense else MaterialTheme.colorScheme.onSurface)
                Text(if (spent > limit) "over budget" else "left", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(onClick = onAdd, shape = CircleShape, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, "Add expense to $name", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSecondary)
                }
            }
        }
    }
}

@Composable
fun Avatar(name: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val fin = LocalFinance.current
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = Color.Transparent, modifier = Modifier.size(46.dp)) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(cs.primary, fin.income))), contentAlignment = Alignment.Center) {
            if (name.isNotBlank()) Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = cs.onPrimary)
            else Icon(Icons.Rounded.Person, "Profile", tint = cs.onPrimary)
        }
    }
}

/**
 * Pana's balance hero: deep gradient with a soft glow, the net worth on the left
 * and a cash-flow ring (share of income kept) on the right, then in/out pills.
 */
@Composable
private fun BalanceHero(
    total: Long, income: Long, expense: Long, prevIncome: Long, prevExpense: Long, accounts: Int,
    hidden: Boolean, onToggleHide: () -> Unit, onOpen: () -> Unit,
) {
    val fin = LocalFinance.current
    val cs = MaterialTheme.colorScheme
    val money = LocalMoney.current
    val heroBg = if (fin.dark) listOf(Color(0xFF0F3B3A), Color(0xFF0E1E26), Color(0xFF14261A)) else listOf(Color(0xFF0F766E), Color(0xFF115E59), Color(0xFF3F6212))
    val onHero = Color.White
    Surface(onClick = onOpen, shape = RoundedCornerShape(32.dp), color = Color.Transparent) {
        Box(Modifier.background(Brush.linearGradient(heroBg))) {
            // glow
            Canvas(Modifier.matchParentSize()) {
                drawCircle(Brush.radialGradient(listOf(Color(0x664FD1C5), Color.Transparent), center = Offset(size.width * 0.9f, 0f), radius = size.width * 0.7f), radius = size.width * 0.7f, center = Offset(size.width * 0.9f, 0f))
                drawCircle(Brush.radialGradient(listOf(Color(0x33C6F36B), Color.Transparent), center = Offset(0f, size.height), radius = size.width * 0.5f), radius = size.width * 0.5f, center = Offset(0f, size.height))
            }
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, Modifier.size(12.dp), tint = onHero.copy(alpha = 0.7f))
                            Text(" Net balance · $accounts accounts", style = MaterialTheme.typography.labelMedium, color = onHero.copy(alpha = 0.75f))
                        }
                        Spacer(Modifier.height(6.dp))
                        val (whole, frac) = money.split(total)
                        // Shrinks for big balances (e.g. ₹1,25,00,000) instead of cutting off.
                        androidx.compose.foundation.text.BasicText(
                            buildAnnotatedString {
                                append(whole)
                                withStyle(SpanStyle(fontSize = MaterialTheme.typography.titleMedium.fontSize, color = onHero.copy(alpha = 0.6f))) { append(frac) }
                            },
                            style = MaterialTheme.typography.displaySmall.merge(MoneyStyle).copy(color = onHero),
                            maxLines = 1, softWrap = false,
                            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = MaterialTheme.typography.displaySmall.fontSize, stepSize = 1.sp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            LocalDate.now().month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " so far",
                            style = MaterialTheme.typography.labelMedium, color = onHero.copy(alpha = 0.7f),
                        )
                    }
                    CashFlowRing(income, expense)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FlowPill(Icons.Rounded.ArrowDownward, "In", money.compact(income), Stats.pctChange(income, prevIncome), fin.income, Modifier.weight(1f))
                    FlowPill(Icons.Rounded.ArrowUpward, "Out", money.compact(expense), Stats.pctChange(expense, prevExpense), Color(0xFFFF9A8B), Modifier.weight(1f), invert = true)
                    Surface(onClick = onToggleHide, shape = CircleShape, color = onHero.copy(alpha = 0.12f), modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Hide amounts", tint = onHero)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CashFlowRing(income: Long, expense: Long) {
    val kept = if (income > 0) ((income - expense).toFloat() / income).coerceIn(-1f, 1f) else 0f
    val anim = remember { Animatable(0f) }
    LaunchedEffect(kept) { anim.animateTo(kept.coerceAtLeast(0f), tween(900)) }
    val fin = LocalFinance.current
    Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val s = 9.dp.toPx(); val d = size.minDimension - s
            val tl = Offset(s / 2, s / 2)
            drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
            // Nothing in or out yet → leave just the neutral track (a full red ring would read as "all spent").
            if (income == 0L && expense == 0L) return@Canvas
            drawArc(Color(0xFFFF9A8B), -90f, 360f * (1 - anim.value), false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
            drawArc(Brush.sweepGradient(listOf(Color(0xFF4FD1C5), Color(0xFFC6F36B), Color(0xFF4FD1C5))), -90f + 360f * (1 - anim.value), 360f * anim.value, false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (income == 0L) "—" else "${(kept * 100).toInt()}%",
                style = MaterialTheme.typography.titleLarge.merge(MoneyStyle), color = if (kept >= 0) Color.White else fin.expense,
            )
            Text("kept", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun FlowPill(icon: ImageVector, label: String, value: String, pct: Int?, color: Color, modifier: Modifier, invert: Boolean = false) {
    Row(
        modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.10f)).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(color.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(16.dp), tint = color)
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                pct?.let {
                    val good = if (invert) it <= 0 else it >= 0
                    Text(
                        "  ${if (it >= 0) "▲" else "▼"}${kotlin.math.abs(it)}%", style = MaterialTheme.typography.labelSmall, maxLines = 1,
                        color = if (good) Color(0xFFC6F36B) else Color(0xFFFF9A8B),
                    )
                }
            }
            Text(value, style = MaterialTheme.typography.titleSmall.merge(MoneyStyle), color = Color.White, maxLines = 1)
        }
    }
}

@Composable
fun TrendCard(data: AppData, onClick: (() -> Unit)?, tall: Boolean = false) {
    val ym = YearMonth.now()
    val today = LocalDate.now().dayOfMonth
    val money = LocalMoney.current
    val cs = MaterialTheme.colorScheme
    val fin = LocalFinance.current
    val days = ym.lengthOfMonth()
    val series = remember(data.transactions, data.recurring) {
        val prev = Stats.cumulativeNet(data.transactions, ym.minusMonths(1)).let { l -> List(days) { l.getOrNull(it) ?: l.lastOrNull() } }
        val cur = Stats.cumulativeNet(data.transactions, ym, today)
        val up = Stats.upcomingThisMonth(data, ym)
        var run = cur.lastOrNull() ?: 0L
        val upcoming = List(days) { i ->
            val d = i + 1
            when {
                d < today -> null
                d == today -> run
                else -> { run += up[d] ?: 0L; run }
            }
        }
        listOf(
            ChartSeries(prev, cs.onSurfaceVariant.copy(alpha = 0.7f), LineStyle.DOTTED),
            ChartSeries(cur + List(days - cur.size) { null }, cs.primary, LineStyle.SOLID, fill = true),
            ChartSeries(upcoming, fin.income, LineStyle.DASHED),
        )
    }
    SpendlyCard(onClick = onClick) {
        CardTitle(Icons.AutoMirrored.Rounded.TrendingUp, "Cash-flow trend", chevron = onClick != null)
        Spacer(Modifier.height(10.dp))
        Legend(
            listOf(ym.minusMonths(1).month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) to cs.onSurfaceVariant, "Now" to cs.primary, "Projected" to fin.income),
            listOf(LineStyle.DOTTED, LineStyle.SOLID, LineStyle.DASHED),
        )
        Spacer(Modifier.height(12.dp))
        LineChart(
            series,
            Modifier.fillMaxWidth().height(if (tall) 300.dp else 200.dp),
            xCount = days,
            yFormatter = { money.compact(it) },
            xLabels = listOf(1, 8, 15, 22, 29).filter { it <= days }.map { it - 1 to "$it" },
            markerIndex = today - 1,
        )
        Spacer(Modifier.height(4.dp))
        Text("Running net (income − expense) through ${System.currentTimeMillis().fmtShort()}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    }
}

@Suppress("unused") @Composable private fun keep() = IconButton(onClick = {}) {}
