package com.spendly.app.ui.screens.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.data.Account
import com.spendly.app.data.AccountType
import com.spendly.app.ui.components.AppIcons
import com.spendly.app.ui.components.ColorPicker
import com.spendly.app.ui.components.ConfirmDialog
import com.spendly.app.ui.components.FilledField
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.SelectChip
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.screens.transaction.ChipFlow
import com.spendly.app.util.Money

val AccountColors = listOf(
    0xFF1F6FEB, 0xFF2E9E6A, 0xFF8B2E2E, 0xFF6D3FC0, 0xFF0F766E, 0xFFB5552B,
    0xFF2B5C8A, 0xFF7A4B12, 0xFFAD2E6B, 0xFF3D4A57, 0xFF4F7A1F, 0xFF1E3A5F,
).map { it.toInt() }

@Composable
fun AccountEditScreen(nav: NavController, id: Long) {
    val repo = LocalRepo.current
    val data = appData()
    val existing = data.accountById[id]
    var name by rememberSaveable { mutableStateOf("") }
    var holder by rememberSaveable { mutableStateOf("") }
    var balance by rememberSaveable { mutableStateOf("") }
    var hint by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(AccountType.BANK) }
    var color by rememberSaveable { mutableStateOf(AccountColors.first()) }
    var init by rememberSaveable { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }

    LaunchedEffect(existing) {
        if (!init && existing != null) {
            name = existing.name; holder = existing.holder; balance = Money.toInput(existing.initialBalance)
            hint = existing.smsHint; type = existing.type; color = existing.color; init = true
        }
    }

    ScreenScaffold(
        if (id > 0) "Edit account" else "New account", { nav.popBackStack() },
        actions = { if (id > 0) IconButton(onClick = { confirm = true }) { Icon(Icons.Rounded.Delete, "Delete") } },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AccountCard(
                Account(id = -1, name = name.ifBlank { "Account name" }, holder = holder, type = type, initialBalance = Money.parse(balance) ?: 0, color = color, smsHint = hint),
                data, compactChart = true,
            )
            FilledField(name, { name = it }, "Account name")
            FilledField(holder, { holder = it }, "Holder name (optional)")
            FilledField(balance, { balance = it }, "Opening balance", keyboard = KeyboardType.Decimal)
            FilledField(hint, { hint = it.filter { c -> c.isDigit() }.take(6) }, "Last 4 digits (for SMS matching)", keyboard = KeyboardType.Number,
                supporting = "Only digits are stored. Used to auto-assign SMS transactions.")
            Text("Type", style = MaterialTheme.typography.titleSmall)
            ChipFlow {
                AccountType.entries.forEach { t ->
                    SelectChip(t.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }, type == t, { type = t }, AppIcons.account(t))
                }
            }
            Text("Card colour", style = MaterialTheme.typography.titleSmall)
            ColorPicker(AccountColors, color) { color = it }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val acc = (existing ?: Account(name = "", color = color, sortOrder = data.accounts.size)).copy(
                        name = name.trim(), holder = holder.trim(), type = type, color = color,
                        initialBalance = Money.parse(balance) ?: 0, smsHint = hint,
                    )
                    repo.launch { upsertAccount(acc) }
                    nav.popBackStack()
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(28.dp),
            ) { Text(if (id > 0) "Save changes" else "Create account", style = MaterialTheme.typography.titleMedium) }
        }
    }
    if (confirm && existing != null) {
        ConfirmDialog("Delete ${existing.name}?", "All transactions in this account will be deleted too.", onDismiss = { confirm = false }) {
            repo.launch { deleteTransactionsOf(existing.id); deleteAccount(existing) }
            confirm = false
            nav.popBackStack(); nav.popBackStack()
        }
    }
}
