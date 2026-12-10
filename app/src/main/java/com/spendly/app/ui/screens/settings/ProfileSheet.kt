package com.spendly.app.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.spendly.app.data.ThemeMode
import com.spendly.app.ui.components.LocalMoney
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.NameDialog
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.appSettings
import com.spendly.app.ui.nav.BackupRoute
import com.spendly.app.ui.nav.CustomizeRoute
import com.spendly.app.ui.nav.SettingsRoute
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.Export

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(nav: NavController, onDismiss: () -> Unit) {
    val repo = LocalRepo.current
    val settings = appSettings()
    val data = appData()
    val ctx = LocalContext.current
    val money = LocalMoney.current
    val cs = MaterialTheme.colorScheme
    val fin = LocalFinance.current
    var editName by remember { mutableStateOf(false) }
    val go = { r: Any -> onDismiss(); nav.navigate(r) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // Scrollable: on small phones (e.g. 720×1520) the menu is taller than the sheet.
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // identity
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Box(
                        Modifier.size(64.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(cs.primary, fin.income))),
                        contentAlignment = Alignment.Center,
                    ) { Text(settings.userName.take(1).uppercase().ifBlank { "?" }, style = MaterialTheme.typography.headlineLarge, color = cs.onPrimary) }
                    Surface(onClick = { editName = true }, shape = CircleShape, color = cs.surfaceContainerHighest, modifier = Modifier.size(28.dp).align(Alignment.BottomEnd)) {
                        Icon(Icons.Rounded.Edit, "Edit name", Modifier.padding(6.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                com.spendly.app.ui.components.FitText(settings.userName.ifBlank { "Add your name" }, style = MaterialTheme.typography.headlineSmall, minFontSize = 16.sp, modifier = Modifier.padding(horizontal = 24.dp))
                Text("${money.info.name} · ${data.accounts.size} accounts · ${data.transactions.size} entries", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.clip(CircleShape).background(cs.secondaryContainer).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Shield, null, Modifier.size(14.dp), tint = cs.onSecondaryContainer)
                    Text(
                        "  Encrypted · ${if (settings.appLock) "Locked" else "Lock off"} · Offline",
                        style = MaterialTheme.typography.labelMedium, color = cs.onSecondaryContainer,
                    )
                }
            }

            // theme swatches
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeMode.entries.forEach { m -> ThemeSwatch(m, settings.theme == m, Modifier.weight(1f)) { repo.settings { setTheme(m) } } }
            }

            // menu list
            Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainerHigh) {
                Column {
                    MenuRow(Icons.Rounded.VisibilityOff, "Hide amounts", "Mask balances on screen") {
                        Switch(settings.hideAmounts, { repo.settings { setHideAmounts(it) } })
                    }
                    Divider()
                    MenuRow(Icons.Rounded.Backup, "Data & backup", "Encrypted backup & restore", onClick = { go(BackupRoute) })
                    Divider()
                    MenuRow(Icons.Rounded.Upload, "Import statement", "Bank CSV → transactions", onClick = { go(com.spendly.app.ui.nav.ImportRoute) })
                    Divider()
                    MenuRow(Icons.Rounded.IosShare, "Export CSV", "All ${data.transactions.size} transactions", onClick = {
                        Export.share(ctx, "pana-all.csv", Export.csv(data.transactions, data))
                    })
                    Divider()
                    MenuRow(Icons.Rounded.Dashboard, "Customize home", "Reorder & toggle tiles", onClick = { go(CustomizeRoute) })
                    Divider()
                    MenuRow(Icons.Rounded.Settings, "Settings & security", if (com.spendly.app.BuildConfig.SMS_AUTO_DETECT) "App lock, SMS, categories" else "App lock, categories, import", onClick = { go(SettingsRoute) })
                }
            }
        }
    }
    if (editName) {
        NameDialog("Your name", settings.userName, onDismiss = { editName = false }) { n -> repo.settings { setName(n) }; editName = false }
    }
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(start = 64.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun MenuRow(icon: ImageVector, title: String, sub: String, onClick: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null) {
    Surface(onClick = onClick ?: {}, enabled = onClick != null, color = Color.Transparent) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (trailing != null) trailing() else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Tiny phone mock-ups showing each theme. */
@Composable
private fun ThemeSwatch(mode: ThemeMode, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dark = Color(0xFF0B1115); val light = Color(0xFFF3F7F6)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick, shape = RoundedCornerShape(18.dp), color = Color.Transparent,
            border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) cs.primary else cs.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(68.dp),
        ) {
            Row(Modifier.fillMaxSize()) {
                when (mode) {
                    ThemeMode.SYSTEM -> { Mock(light, Modifier.weight(1f)); Mock(dark, Modifier.weight(1f)) }
                    ThemeMode.LIGHT -> Mock(light, Modifier.weight(1f))
                    ThemeMode.DARK -> Mock(dark, Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge, color = if (selected) cs.primary else cs.onSurfaceVariant)
    }
}

@Composable
private fun Mock(bg: Color, modifier: Modifier) {
    val isDark = bg.red < 0.5f
    Column(modifier.fillMaxHeight().background(bg).padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(6.dp)).background(Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF4FD1C5)))))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(2) { Box(Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(4.dp)).background(if (isDark) Color(0xFF1B282F) else Color(0xFFE2EBE9))) }
        }
        Box(Modifier.width(26.dp).height(6.dp).clip(CircleShape).background(Color(0xFFC6F36B)))
    }
}
