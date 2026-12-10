package com.spendly.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.basicMarquee
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendly.app.data.AppData
import com.spendly.app.data.Repository
import com.spendly.app.data.Settings
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxType
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.ui.theme.MoneyStyle
import com.spendly.app.util.Money
import com.spendly.app.util.fmtTime
import com.spendly.app.util.toLocalDate

val LocalRepo = staticCompositionLocalOf<Repository> { error("No repository") }
val LocalMoney = compositionLocalOf { Money() }

/** Overrides used by @Preview renders; null in the real app (data comes from the repository). */
val LocalPreviewData = staticCompositionLocalOf<AppData?> { null }
val LocalPreviewSettings = staticCompositionLocalOf<Settings?> { null }

@Composable
fun appData(): AppData = LocalPreviewData.current ?: LocalRepo.current.data.collectAsStateWithLifecycle().value

@Composable
fun appSettings(): Settings = LocalPreviewSettings.current ?: LocalRepo.current.settings.collectAsStateWithLifecycle().value

fun Int.asColor() = Color(this)

@Composable
fun SpendlyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        onClick = onClick ?: {},
        enabled = onClick != null,
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Dp = 44.dp, corner: Dp = 14.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Surface(onClick = onAction, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    action,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
fun CardTitle(icon: ImageVector, title: String, chevron: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (chevron) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun txColor(type: TxType): Color = when (type) {
    TxType.INCOME -> LocalFinance.current.income
    TxType.EXPENSE -> LocalFinance.current.expense
    TxType.TRANSFER -> LocalFinance.current.transfer
}

/**
 * Money never gets cut off: it shrinks (down to 60% of its normal size) to fit the space it has.
 */
@Composable
fun MoneyText(
    minor: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    compact: Boolean = false,
) {
    val money = LocalMoney.current
    val s = style.merge(MoneyStyle)
    FitText(
        if (compact) money.compact(minor) else money.format(minor),
        modifier = modifier,
        style = s,
        color = color,
        minFontSize = s.fontSize.orDefault() * 0.6f,
        marquee = false,
    )
}

private fun androidx.compose.ui.unit.TextUnit.orDefault() =
    if (this == androidx.compose.ui.unit.TextUnit.Unspecified) 14.sp else this

/**
 * Responsive single-line text used across the app:
 *  1. shrinks step by step to fit the available width (down to [minFontSize]);
 *  2. if it still doesn't fit, scrolls sideways a few times (marquee) and then rests on the start.
 * With [marquee] = false it stops at step 1 and ends with "…" in the extreme case.
 */
@Composable
fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = androidx.compose.material3.LocalTextStyle.current,
    color: Color = Color.Unspecified,
    minFontSize: androidx.compose.ui.unit.TextUnit = 12.sp,
    marquee: Boolean = true,
) {
    val contentColor = androidx.compose.material3.LocalContentColor.current
    val resolved = if (color != Color.Unspecified) color else if (style.color != Color.Unspecified) style.color else contentColor
    val maxSize = style.fontSize.orDefault()
    val min = if (minFontSize > maxSize) maxSize else minFontSize
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val maxW = constraints.maxWidth
        val fitsAtMin = remember(text, style, maxW, min) {
            maxW == androidx.compose.ui.unit.Constraints.Infinity ||
                measurer.measure(text, style.copy(fontSize = min), maxLines = 1, softWrap = false).size.width <= maxW
        }
        if (fitsAtMin || !marquee) {
            androidx.compose.foundation.text.BasicText(
                text,
                style = style.copy(color = resolved),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = min, maxFontSize = maxSize, stepSize = 0.5.sp),
            )
        } else {
            androidx.compose.foundation.text.BasicText(
                text,
                style = style.copy(color = resolved, fontSize = min),
                maxLines = 1,
                softWrap = false,
                // A few passes, then it rests on the beginning: no endless animation draining the battery.
                modifier = Modifier.basicMarquee(iterations = 4, initialDelayMillis = 1200, repeatDelayMillis = 2000),
            )
        }
    }
}

@Composable
fun TransactionRow(tx: Transaction, data: AppData, onClick: () -> Unit) {
    val cat = tx.categoryId?.let { data.categoryById[it] }
    val acc = data.accountById[tx.accountId]
    val isGoalMove = tx.goalId != null
    val color = when {
        tx.type == TxType.TRANSFER || isGoalMove -> LocalFinance.current.transfer
        cat != null -> cat.color.asColor()
        else -> MaterialTheme.colorScheme.primary
    }
    val icon = when {
        tx.type == TxType.TRANSFER -> Icons.Rounded.SwapHoriz
        isGoalMove -> Icons.Rounded.TrackChanges
        else -> AppIcons.category(cat?.icon)
    }
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(tx.title.ifBlank { cat?.name ?: "Transaction" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = buildString {
                    append(tx.timestamp.fmtTime())
                    if (acc != null) { append("  ·  "); append(acc.name) }
                    if (tx.type == TxType.TRANSFER) tx.toAccountId?.let { data.accountById[it] }?.let { append(" → "); append(it.name) }
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val tags = buildList {
                    if (tx.excluded && !isGoalMove) add("Excluded") // goal moves are excluded by design
                    if (tx.source == "sms") add("SMS")
                    if (tx.source == "recurring") add("Recurring")
                    tx.goalId?.let { gid -> data.goals.firstOrNull { it.id == gid }?.let { add("Goal · ${it.name}") } }
                    data.labelsByTx[tx.id]?.mapNotNull { data.labelById[it]?.name }?.let { addAll(it) }
                }
                if (tags.isNotEmpty()) {
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        tags.take(3).forEach { Tag(it) }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            val sign = when (tx.type) { TxType.INCOME -> "+"; TxType.EXPENSE -> "−"; else -> "" }
            val money = LocalMoney.current
            Text(
                sign + money.format(tx.amount),
                style = MaterialTheme.typography.titleMedium.merge(MoneyStyle),
                color = if (isGoalMove) LocalFinance.current.transfer else txColor(tx.type),
            )
        }
    }
}

fun dayLabel(d: java.time.LocalDate): String {
    val today = java.time.LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> d.format(java.time.format.DateTimeFormatter.ofPattern(if (d.year == today.year) "EEEE, d MMM" else "d MMM yyyy", java.util.Locale.ENGLISH))
    }
}

/** One card per day: a header with the day's net, then the transactions separated by hairlines. */
@Composable
fun TransactionDayGroup(date: java.time.LocalDate, txs: List<Transaction>, data: AppData, onClick: (Transaction) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val money = LocalMoney.current
    val counted = txs.filter { !it.excluded && it.type != TxType.TRANSFER }
    val net = counted.sumOf { if (it.type == TxType.INCOME) it.amount else -it.amount }
    Column {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(dayLabel(date), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
            // Days with only transfers / goal moves / excluded items have no spending total to show.
            if (counted.isNotEmpty()) Text(
                (if (net > 0) "+" else "") + money.format(net),
                style = MaterialTheme.typography.labelLarge.merge(MoneyStyle),
                color = if (net >= 0) LocalFinance.current.income else cs.onSurfaceVariant,
            )
        }
        Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainer) {
            Column {
                txs.forEachIndexed { i, tx ->
                    if (i > 0) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 72.dp, end = 14.dp), color = cs.outlineVariant.copy(alpha = 0.6f))
                    TransactionRow(tx, data) { onClick(tx) }
                }
            }
        }
    }
}

/** Groups (already sorted) transactions by calendar day. */
fun groupByDay(txs: List<Transaction>): List<Pair<java.time.LocalDate, List<Transaction>>> =
    txs.groupBy { it.timestamp.toLocalDate() }.toList()

/**
 * Bottom action bar used on detail pages (person, place, category, label, calendar day):
 * a wide primary "add" button plus a compact secondary one, e.g. "Gave" / "Got back".
 */
@Composable
fun ContextAddBar(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = androidx.compose.material.icons.Icons.Rounded.Add,
    /** false when the parent Scaffold already pads for the system navigation bar. */
    padNavBar: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier.fillMaxWidth()
            .then(if (padNavBar) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = cs.secondary, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = cs.onSecondary)
                Text("  $label", style = MaterialTheme.typography.titleSmall, color = cs.onSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
fun Tag(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Pill segmented control (Expense / Income / Transfer, Daily / Weekly …). */
@Composable
fun <T> PillSegmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o ->
            val sel = o == selected
            val bg by animateColorAsState(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh, label = "seg")
            Surface(
                onClick = { onSelect(o) },
                shape = RoundedCornerShape(if (sel) 50 else 16),
                color = bg,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        label(o),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun SelectChip(text: String, selected: Boolean, onClick: () -> Unit, icon: ImageVector? = null, tint: Color? = null) {
    val cs = MaterialTheme.colorScheme
    // Border goes on the Surface itself (not as an outer modifier): clickable Surfaces are padded
    // out to a 48dp touch target, so an outer border would float above/below the pill.
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) cs.primary else cs.surfaceContainerHighest,
        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = cs.onPrimary)
                Spacer(Modifier.width(6.dp))
            } else if (icon != null) {
                Icon(icon, null, Modifier.size(16.dp), tint = tint ?: cs.primary)
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, color = if (selected) cs.onPrimary else cs.onSurface)
        }
    }
}

@Composable
fun ColorPicker(palette: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        palette.forEach { c ->
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(3.dp, if (c == selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                    .clickable { onSelect(c) },
            )
        }
    }
}

@Composable
fun ProgressPill(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(CircleShape)
                .background(color),
        )
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String = "", modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (subtitle.isNotBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    floating: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
                actions = actions,
                scrollBehavior = scroll,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        floatingActionButton = floating,
        bottomBar = bottomBar,
        content = content,
    )
}

@Composable
fun StatPair(label: String, value: Long, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MoneyText(value, color = color, compact = true, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Box(Modifier.size(size).clip(CircleShape).background(color))

@Composable
fun FullCenter(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
