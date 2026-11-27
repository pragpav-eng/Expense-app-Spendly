package com.spendly.app.ui.screens.sms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.data.SmsStatus
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.IconBadge
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.nav.TxEditRoute
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.fmtShort
import com.spendly.app.util.fmtTime

@Composable
fun SmsInboxScreen(nav: NavController) {
    val data = appData()
    val repo = LocalRepo.current
    val fin = LocalFinance.current
    ScreenScaffold("Detected from SMS", { nav.popBackStack() }, actions = {
        if (data.pendingSms.isNotEmpty()) TextButton(onClick = {
            val ids = data.pendingSms.map { it.id }
            repo.launch { ids.forEach { setSmsStatus(it, SmsStatus.DISMISSED) } }
        }) { Text("Dismiss all") }
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(
                    "Parsed on-device from bank alerts. Only amount, type, merchant and card/account digits are kept – never the message text.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp),
                )
            }
            if (data.pendingSms.isEmpty()) item { EmptyState(Icons.Rounded.MarkEmailRead, "All caught up", "New bank SMS will show up here") }
            items(data.pendingSms, key = { it.id }) { s ->
                val exp = s.type == TxType.EXPENSE
                val acc = data.accounts.firstOrNull { a -> a.smsHint.isNotBlank() && s.accountHint.endsWith(a.smsHint) }
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(if (exp) Icons.AutoMirrored.Rounded.TrendingDown else Icons.AutoMirrored.Rounded.TrendingUp, if (exp) fin.expense else fin.income)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.merchant.ifBlank { if (exp) "Debit" else "Credit" }, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${s.timestamp.fmtTime()} • ${s.timestamp.fmtShort()} • ${s.sender}" +
                                        (if (s.accountHint.isNotBlank()) " • ••${s.accountHint}" else "") + (acc?.let { " → ${it.name}" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            MoneyText(s.amount, color = if (exp) fin.expense else fin.income)
                        }
                        Spacer(Modifier.padding(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { repo.launch { setSmsStatus(s.id, SmsStatus.DISMISSED) } }, modifier = Modifier.weight(1f)) { Text("Dismiss") }
                            Button(onClick = { nav.navigate(TxEditRoute(smsId = s.id)) }, modifier = Modifier.weight(1f)) { Text("Review & add") }
                        }
                    }
                }
            }
        }
    }
}
