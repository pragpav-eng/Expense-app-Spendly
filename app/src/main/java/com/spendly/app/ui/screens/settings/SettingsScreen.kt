package com.spendly.app.ui.screens.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.security.AppLock
import com.spendly.app.security.findActivity
import com.spendly.app.sms.SmsScanner
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.NameDialog
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.SelectChip
import com.spendly.app.ui.components.appData
import com.spendly.app.ui.components.appSettings
import com.spendly.app.ui.nav.Kinds
import com.spendly.app.ui.nav.ManageRoute
import com.spendly.app.ui.nav.SmsInboxRoute
import com.spendly.app.ui.nav.ImportRoute
import com.spendly.app.ui.screens.transaction.ChipFlow
import com.spendly.app.ui.theme.LocalFinance
import com.spendly.app.util.SupportedCurrencies
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(nav: NavController) {
    val repo = LocalRepo.current
    val s = appSettings()
    val data = appData()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }

    fun scan() {
        scanning = true
        scope.launch {
            val n = SmsScanner.scan(ctx, repo.dao, 30)
            scanning = false
            Toast.makeText(ctx, if (n > 0) "$n new transactions found" else "No new bank transactions found", Toast.LENGTH_SHORT).show()
        }
    }

    val smsPerms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        val ok = res[Manifest.permission.READ_SMS] == true && res[Manifest.permission.RECEIVE_SMS] == true
        repo.settings { setSmsEnabled(ok) }
        if (ok) scan() else Toast.makeText(ctx, "SMS permission denied", Toast.LENGTH_SHORT).show()
    }

    ScreenScaffold("Settings", { nav.popBackStack() }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 40.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Group("Profile") }
            item { Nav(Icons.Rounded.Person, "Name", s.userName.ifBlank { "Not set" }) { dialog = "name" } }
            item { Nav(Icons.Rounded.CurrencyRupee, "Currency", s.currency) { dialog = "currency" } }

            item { Group("Security & privacy") }
            item {
                Toggle(Icons.Rounded.Fingerprint, "App lock", "Fingerprint, face or device PIN on open", s.appLock) { on ->
                    val act = ctx.findActivity()
                    if (act == null || !AppLock.canAuthenticate(ctx)) {
                        Toast.makeText(ctx, "Set up a screen lock on your phone first", Toast.LENGTH_LONG).show()
                    } else {
                        // Require auth both to enable and to disable the lock.
                        AppLock.authenticate(act, if (on) "Enable app lock" else "Disable app lock") { ok, _ ->
                            if (ok) repo.settings { setAppLock(on) }
                        }
                    }
                }
            }
            item {
                Toggle(Icons.Rounded.ScreenLockPortrait, "Block screenshots", "Hides app content in recents & screen recordings", s.secureScreen) { on ->
                    repo.settings { setSecureScreen(on) }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Check("Database encrypted with SQLCipher (AES-256)")
                        Check("Encryption key protected by Android Keystore")
                        Check("No internet permission – data never leaves this phone")
                        Check("Cloud / ADB backups disabled")
                        Check("Backups are password-encrypted (AES-GCM, PBKDF2)")
                        Check(if (com.spendly.app.BuildConfig.SMS_AUTO_DETECT) "SMS text is never stored – only amount & account digits" else "No SMS permission – only messages you choose to share are read")
                    }
                }
            }

            item { Group("Add transactions faster") }
            item { Nav(Icons.Rounded.Upload, "Import bank statement", "CSV from your bank's net banking") { nav.navigate(ImportRoute) } }
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        Icon(Icons.Rounded.Share, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text("Share to Pana", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "In Messages, long-press a bank or UPI SMS → Share → \"Add to Pana\". The amount, type and merchant are filled in for you.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            // Automatic SMS detection exists only in the Pana+ APK (Play's SMS policy).
            if (com.spendly.app.BuildConfig.SMS_AUTO_DETECT) {
                item {
                    Toggle(Icons.Rounded.Sms, "Detect bank SMS automatically", "Parses debit/credit alerts on-device. You confirm each one.", s.smsEnabled) { on ->
                        if (on) dialog = "sms" else repo.settings { setSmsEnabled(false) }
                    }
                }
                if (s.smsEnabled) {
                    item { Nav(Icons.Rounded.Sync, if (scanning) "Scanning…" else "Scan inbox now", "Look at the last 30 days of bank SMS") { if (!scanning) scan() } }
                }
            }
            if (data.pendingSms.isNotEmpty() || s.smsEnabled) {
                item { Nav(Icons.Rounded.Inbox, "Review detected", "${data.pendingSms.size} waiting") { nav.navigate(SmsInboxRoute) } }
            }

            item { Group("Manage") }
            item { Nav(Icons.Rounded.Category, "Categories", "${data.categories.size}") { nav.navigate(ManageRoute(Kinds.CATEGORIES)) } }
            item { Nav(Icons.AutoMirrored.Rounded.Label, "Labels", "${data.labels.size}") { nav.navigate(ManageRoute(Kinds.LABELS)) } }
            item { Nav(Icons.Rounded.People, "People", "${data.people.size}") { nav.navigate(ManageRoute(Kinds.PEOPLE)) } }
            item { Nav(Icons.Rounded.Place, "Places", "${data.places.size}") { nav.navigate(ManageRoute(Kinds.PLACES)) } }
            item { Nav(Icons.Rounded.StickyNote2, "Templates", "${data.templates.size}") { nav.navigate(ManageRoute(Kinds.TEMPLATES)) } }
            item { Nav(Icons.Rounded.Repeat, "Recurring", "${data.recurring.size}") { nav.navigate(ManageRoute(Kinds.RECURRING)) } }

            item {
                Text(
                    "Pana 1.0.0 · Offline-first · Made with Jetpack Compose",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 24.dp).fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }

    when (dialog) {
        "name" -> NameDialog("Your name", s.userName, onDismiss = { dialog = null }) { repo.settings { setName(it) }; dialog = null }
        "currency" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Currency") },
            text = {
                ChipFlow {
                    SupportedCurrencies.forEach { c ->
                        SelectChip("${c.symbol.trim()} ${c.code}", s.currency == c.code, { repo.settings { setCurrency(c.code) }; dialog = null })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("Close") } },
        )
        "sms" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Sms, null) },
            title = { Text("Allow SMS access?") },
            text = {
                Text(
                    "Pana reads bank & UPI alerts to suggest transactions.\n\n" +
                        "• Processing happens only on this phone – the app has no internet access.\n" +
                        "• Only messages from bank sender IDs are parsed; personal chats and OTPs are ignored.\n" +
                        "• The SMS text is never saved – only amount, type, merchant and last 4 digits.\n" +
                        "• Nothing is added without your confirmation.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    val perms = buildList {
                        add(Manifest.permission.READ_SMS); add(Manifest.permission.RECEIVE_SMS)
                        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    smsPerms.launch(perms.toTypedArray())
                }) { Text("Allow") }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Not now") } },
        )
    }
}

@Composable
private fun Group(t: String) = Text(t, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 2.dp))

@Composable
private fun Check(t: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CheckCircle, null, tint = LocalFinance.current.income, modifier = Modifier.padding(end = 10.dp))
        Text(t, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Nav(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
        }
    }
}

@Composable
private fun Toggle(icon: ImageVector, title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, onClick = { onChange(!on) }) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(on, onChange)
        }
    }
}

private val unusedColor = Color.Unspecified
