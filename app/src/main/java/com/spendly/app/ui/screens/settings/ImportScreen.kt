package com.spendly.app.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.data.Transaction
import com.spendly.app.data.TxType
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.EmptyState
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.MoneyText
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.SelectChip
import com.spendly.app.ui.components.SpendlyCard
import com.spendly.app.ui.components.Tag
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.asColor
import com.spendly.app.ui.screens.transaction.ChipFlow
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.StatementImport
import com.spendly.app.util.millis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Import a bank statement CSV: pick file → confirm columns → choose account → preview → import. */
@Composable
fun ImportScreen(nav: NavController) {
    val repo = LocalRepo.current
    val data = appData()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val fin = LocalFinance.current
    val cs = MaterialTheme.colorScheme
    val money = LocalMoney.current

    var table by remember { mutableStateOf<StatementImport.Table?>(null) }
    var fileName by remember { mutableStateOf("") }
    var mapping by remember { mutableStateOf(StatementImport.Mapping()) }
    var accountId by remember { mutableStateOf(data.accounts.firstOrNull()?.id) }
    var error by remember { mutableStateOf<String?>(null) }
    var imported by remember { mutableStateOf<Int?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        error = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    // Read on-device only; the file is never copied or stored by Pana.
                    // (readNBytes() is Android 13+ only; read with a size cap that works on Android 8+.)
                    val bytes = ctx.contentResolver.openInputStream(uri)!!.use { input ->
                        val buf = java.io.ByteArrayOutputStream()
                        val chunk = ByteArray(64 * 1024)
                        while (buf.size() < 5 * 1024 * 1024) {
                            val n = input.read(chunk); if (n < 0) break
                            buf.write(chunk, 0, n)
                        }
                        buf.toByteArray()
                    }
                    StatementImport.parseCsv(bytes.decodeToString())
                }.getOrNull()
            }
            if (result == null) {
                error = "Couldn't find a header row with Date and Amount columns. Make sure the file is a CSV export (not PDF / Excel)."
            } else {
                table = result
                mapping = StatementImport.autoMap(result.header)
                fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "statement.csv"
                if (!mapping.isUsable) error = "Please choose which columns hold the date and the amounts."
            }
        }
    }

    val drafts = remember(table, mapping, accountId, data.transactions, data.categories) {
        val t = table; val acc = accountId
        if (t == null || acc == null || !mapping.isUsable) emptyList()
        else StatementImport.buildDrafts(t, mapping, acc, data.transactions, data.categories)
    }
    val fresh = drafts.filter { !it.duplicate }

    ScreenScaffold("Import statement", { nav.popBackStack() }, bottomBar = {
        if (table != null && imported == null && fresh.isNotEmpty()) {
            com.spendly.app.ui.components.ContextAddBar("Import ${fresh.size} transactions", {
                val acc = accountId ?: return@ContextAddBar
                val list = fresh.map {
                    Transaction(
                        title = it.title, amount = it.amount, type = it.type, accountId = acc,
                        categoryId = it.categoryId, timestamp = it.date.atTime(12, 0).millis(), source = "import",
                    )
                }
                repo.launch { insertTransactions(list) }
                imported = list.size
            }, icon = Icons.Rounded.Upload)
        }
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                imported != null -> item {
                    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.CheckCircle, null, Modifier.size(72.dp), tint = fin.income)
                        Spacer(Modifier.height(12.dp))
                        Text("Imported $imported transactions", style = MaterialTheme.typography.headlineSmall)
                        Text("Duplicates were skipped. You can edit any entry from Search.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = { nav.popBackStack() }) { Text("Done") }
                    }
                }

                table == null -> {
                    item {
                        SpendlyCard {
                            Text("Bring in a whole month at once", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            listOf(
                                "Open your bank's net banking or app.",
                                "Download the account statement as CSV (if you only get Excel, open it and Save As → CSV).",
                                "Tap Choose file below and pick it.",
                            ).forEachIndexed { i, s -> Text("${i + 1}.  $s", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp)) }
                        }
                    }
                    item {
                        Button(onClick = { picker.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "*/*")) }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(20.dp)) {
                            Icon(Icons.Rounded.Description, null); Text("  Choose file")
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Icon(Icons.Rounded.Lock, null, Modifier.size(16.dp), tint = cs.onSurfaceVariant)
                            Text("  Read on your phone only. The file isn't copied or uploaded.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                    error?.let { item { Text(it, color = cs.error) } }
                }

                else -> {
                    val t = table!!
                    item {
                        SpendlyCard {
                            Text(fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${t.rows.size} rows · check the columns below", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            ColumnPicker("Date", t.header, mapping.date) { mapping = mapping.copy(date = it) }
                            ColumnPicker("Description", t.header, mapping.description) { mapping = mapping.copy(description = it) }
                            ColumnPicker("Withdrawal / Debit", t.header, mapping.debit) { mapping = mapping.copy(debit = it) }
                            ColumnPicker("Deposit / Credit", t.header, mapping.credit) { mapping = mapping.copy(credit = it) }
                            ColumnPicker("Amount (single column)", t.header, mapping.amount) { mapping = mapping.copy(amount = it) }
                            ColumnPicker("Dr / Cr", t.header, mapping.type) { mapping = mapping.copy(type = it) }
                        }
                    }
                    item {
                        Text("Into account", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 4.dp))
                        Spacer(Modifier.height(6.dp))
                        ChipFlow {
                            data.accounts.forEach { a -> SelectChip(a.name, accountId == a.id, { accountId = a.id }, AppIcons.account(a.type), a.color.asColor()) }
                        }
                    }
                    item {
                        val out = fresh.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
                        val inc = fresh.filter { it.type == TxType.INCOME }.sumOf { it.amount }
                        SpendlyCard(padding = PaddingValues(16.dp)) {
                            Text("${fresh.size} new · ${drafts.size - fresh.size} duplicates skipped", style = MaterialTheme.typography.titleMedium)
                            Row(Modifier.padding(top = 6.dp)) {
                                Text("Out ", color = cs.onSurfaceVariant); MoneyText(out, color = fin.expense, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.width(16.dp))
                                Text("In ", color = cs.onSurfaceVariant); MoneyText(inc, color = fin.income, style = MaterialTheme.typography.titleSmall)
                            }
                            if (!mapping.isUsable) Text("Choose the Date and Amount (or Debit / Credit) columns.", color = cs.error)
                        }
                    }
                    if (drafts.isEmpty() && mapping.isUsable) item { EmptyState(Icons.Rounded.Description, "No transactions recognised", "Check the column choices above") }
                    item { if (drafts.isNotEmpty()) Text("Preview", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 4.dp)) }
                    items(drafts.take(60)) { d ->
                        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(d.date.format(fmt), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.width(52.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    d.categoryId?.let { id -> data.categoryById[id]?.let { Tag(it.name) } }
                                    if (d.duplicate) Tag("Duplicate – skipped", cs.error)
                                }
                            }
                            Text(
                                (if (d.type == TxType.INCOME) "+" else "−") + money.format(d.amount),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (d.duplicate) cs.onSurfaceVariant else if (d.type == TxType.INCOME) fin.income else fin.expense,
                            )
                        }
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    }
                    if (drafts.size > 60) item { Text("…and ${drafts.size - 60} more", color = cs.onSurfaceVariant, modifier = Modifier.padding(4.dp)) }
                    item { OutlinedButton(onClick = { table = null; error = null }, modifier = Modifier.fillMaxWidth()) { Text("Choose a different file") } }
                }
            }
        }
    }
}

@Composable
private fun ColumnPicker(label: String, header: List<String>, selected: Int, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Box {
            Surface(onClick = { open = true }, shape = RoundedCornerShape(12.dp), color = if (selected >= 0) cs.primaryContainer else cs.surfaceContainerHighest) {
                Row(Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        header.getOrNull(selected)?.ifBlank { "Column ${selected + 1}" } ?: "None",
                        style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(120.dp),
                        color = if (selected >= 0) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    )
                    Icon(Icons.Rounded.ExpandMore, null)
                }
            }
            DropdownMenu(open, { open = false }) {
                DropdownMenuItem(text = { Text("None") }, onClick = { onPick(-1); open = false })
                header.forEachIndexed { i, h -> DropdownMenuItem(text = { Text(h.ifBlank { "Column ${i + 1}" }) }, onClick = { onPick(i); open = false }) }
            }
        }
    }
}
