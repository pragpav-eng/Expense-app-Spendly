package com.spendly.app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.spendly.app.ui.components.FilledField
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.SelectChip
import com.spendly.app.ui.screens.transaction.ChipFlow
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.SupportedCurrencies

@Composable
fun OnboardingScreen() {
    val repo = LocalRepo.current
    val fin = LocalFinance.current
    var name by rememberSaveable { mutableStateOf("") }
    var currency by rememberSaveable { mutableStateOf("INR") }
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().background(cs.background).safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(cs.primary, fin.income))),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Wallet, null, Modifier.size(36.dp), tint = cs.onPrimary) }
        Text("Welcome to Spendly", style = MaterialTheme.typography.displaySmall)
        Text("Track every rupee, privately.", style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant)
        Feature(Icons.Rounded.Lock, "Encrypted on your phone", "AES-256 encrypted database with a hardware-backed key")
        Feature(Icons.Rounded.WifiOff, "100% offline", "No internet permission. No accounts. No tracking.")
        Feature(Icons.Rounded.Fingerprint, "App lock", "Turn on fingerprint / PIN lock in Settings")
        Spacer(Modifier.height(8.dp))
        FilledField(name, { name = it }, "What should we call you?")
        Text("Currency", style = MaterialTheme.typography.titleSmall)
        ChipFlow { SupportedCurrencies.forEach { c -> SelectChip("${c.symbol.trim()} ${c.code}", currency == c.code, { currency = c.code }) } }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { repo.settings { setName(name.trim()); setCurrency(currency); setOnboarded(true) } },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(29.dp),
        ) { Text("Get started", style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, sub: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.padding(start = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun LockScreen(error: String?, onUnlock: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().background(cs.background).safeDrawingPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(88.dp).clip(RoundedCornerShape(30.dp)).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Lock, null, Modifier.size(40.dp), tint = cs.onPrimaryContainer)
        }
        Spacer(Modifier.height(20.dp))
        Text("Spendly is locked", style = MaterialTheme.typography.headlineSmall)
        Text("Your data is encrypted", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        error?.let { Text(it, color = cs.error, modifier = Modifier.padding(top = 12.dp)) }
        Spacer(Modifier.height(28.dp))
        Button(onClick = onUnlock, modifier = Modifier.height(56.dp), shape = RoundedCornerShape(28.dp)) {
            Icon(Icons.Rounded.Fingerprint, null)
            Text("  Unlock", style = MaterialTheme.typography.titleMedium)
        }
    }
}
