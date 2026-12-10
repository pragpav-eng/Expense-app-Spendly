package com.spendly.app.ui.screens.accounts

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.spendly.app.data.Account
import com.spendly.app.data.AppData
import com.spendly.app.data.Stats
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.ChartSeries
import com.spendly.app.ui.components.LineChart
import com.spendly.app.ui.components.LineStyle
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.appSettings
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.nav.AccountDetailRoute
import com.spendly.app.ui.nav.AccountEditRoute
import com.spendly.app.ui.screens.home.Avatar
import com.spendly.app.ui.theme.MoneyStyle
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun AccountsScreen(nav: NavController, openProfile: () -> Unit) {
    val data = appData()
    val settings = appSettings()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    com.spendly.app.ui.components.FitText("Wallets", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f), minFontSize = 18.sp)
                    Surface(onClick = { nav.navigate(AccountEditRoute()) }, shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AddCard, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("  New", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Avatar(settings.userName, openProfile)
                }
            }
            item {
                Row {
                    Column(Modifier.weight(1f)) {
                        Text("Net worth", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(Stats.totalBalance(data) + data.assets.sumOf { it.value }, style = MaterialTheme.typography.headlineSmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${data.accounts.size} accounts", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(Stats.totalBalance(data), compact = true, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            items(data.accounts, key = { it.id }) { acc ->
                AccountCard(acc, data) { nav.navigate(AccountDetailRoute(acc.id)) }
            }
        }
    }
}

/** Gradient bank-card style tile with this-month vs last-month balance lines. */
@Composable
fun AccountCard(acc: Account, data: AppData, compactChart: Boolean = false, onClick: (() -> Unit)? = null) {
    val ym = YearMonth.now()
    val today = LocalDate.now().dayOfMonth
    val base = acc.color.asColor()
    val onCard = Color.White
    val money = LocalMoney.current
    val bal = remember(data.transactions, acc) { Stats.accountBalance(acc, data.transactions) }
    val series = remember(data.transactions, acc) {
        val days = ym.lengthOfMonth()
        val prev = Stats.balanceSeries(acc, data.transactions, ym.minusMonths(1), ym.minusMonths(1).lengthOfMonth())
        val cur = Stats.balanceSeries(acc, data.transactions, ym, today)
        listOf(
            ChartSeries(List(days) { prev.getOrNull(it) ?: prev.lastOrNull() }, onCard.copy(alpha = 0.55f), LineStyle.DOTTED),
            ChartSeries(cur + List(days - cur.size) { null }, onCard, LineStyle.SOLID),
        )
    }
    val flow = remember(data.transactions, acc) {
        Stats.flow(Stats.inMonth(data.transactions, ym).filter { it.accountId == acc.id })
    }
    Surface(onClick = onClick ?: {}, enabled = onClick != null, shape = RoundedCornerShape(28.dp), color = base) {
        Box(Modifier.background(Brush.linearGradient(listOf(base, lerpDark(base))))) {
            // decorative rings, like an embossed card
            androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                drawCircle(Color.White.copy(alpha = 0.07f), radius = size.height * 0.75f, center = androidx.compose.ui.geometry.Offset(size.width * 1.02f, size.height * 0.05f))
                drawCircle(Color.White.copy(alpha = 0.05f), radius = size.height * 0.5f, center = androidx.compose.ui.geometry.Offset(size.width * 0.86f, size.height * 1.1f))
            }
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(onCard.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.account(acc.type), null, tint = onCard, modifier = Modifier.size(14.dp))
                        Text(
                            " " + acc.type.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelMedium, color = onCard,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (acc.smsHint.isNotBlank()) "••••  ${acc.smsHint}" else "",
                        style = MaterialTheme.typography.titleSmall.merge(MoneyStyle), color = onCard.copy(alpha = 0.85f),
                    )
                }
                Spacer(Modifier.height(14.dp))
                com.spendly.app.ui.components.FitText(acc.name, style = MaterialTheme.typography.titleMedium, color = onCard.copy(alpha = 0.9f), minFontSize = 12.sp)
                com.spendly.app.ui.components.FitText(money.format(bal), style = MaterialTheme.typography.headlineMedium.merge(MoneyStyle), color = onCard, minFontSize = 18.sp, marquee = false)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.width(130.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.TrendingUp, null, Modifier.size(14.dp), tint = onCard.copy(alpha = 0.8f))
                            Text("  " + money.compact(flow.income), style = MaterialTheme.typography.labelLarge.merge(MoneyStyle), color = onCard)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.TrendingDown, null, Modifier.size(14.dp), tint = onCard.copy(alpha = 0.8f))
                            Text("  " + money.compact(flow.expense), style = MaterialTheme.typography.labelLarge.merge(MoneyStyle), color = onCard)
                        }
                        Text(acc.holder.ifBlank { "This month" }, style = MaterialTheme.typography.labelSmall, color = onCard.copy(alpha = 0.7f))
                    }
                    LineChart(series, Modifier.weight(1f).height(if (compactChart) 44.dp else 56.dp), markerIndex = null)
                }
            }
        }
    }
}

private fun lerpDark(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.Black, 0.45f)
