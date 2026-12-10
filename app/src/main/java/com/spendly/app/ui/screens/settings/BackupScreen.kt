package com.spendly.app.ui.screens.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.spendly.app.security.BackupCrypto
import com.spendly.app.ui.components.IconBadge
import com.spendly.app.ui.components.LocalRepo
import com.spendly.app.ui.components.ScreenScaffold
import com.spendly.app.ui.components.appData
import com.spendly.app.util.Export
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun BackupScreen(nav: NavController) {
    val repo = LocalRepo.current
    val data = appData()
    val settings = com.spendly.app.ui.components.appSettings()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf<String?>(null) } // "backup" | "restore"
    var target by remember { mutableStateOf<Uri?>(null) }
    var confirmRestore by remember { mutableStateOf(false) }

    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) { target = uri; mode = "backup" }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { target = uri; mode = "restore" }
    }

    fun run(password: CharArray) {
        val uri = target ?: return
        val m = mode
        mode = null; busy = true
        scope.launch {
            val msg = runCatching {
                withContext(Dispatchers.IO) {
                    if (m == "backup") {
                        val enc = BackupCrypto.encrypt(repo.exportBackupJson(), password)
                        ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(enc) }
                        repo.prefs.setLastBackup(System.currentTimeMillis())
                        "Encrypted backup saved"
                    } else {
                        val bytes = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                        repo.restoreBackupJson(BackupCrypto.decrypt(bytes, password))
                        "Backup restored"
                    }
                }
            }.getOrElse { e -> if (e is BackupCrypto.WrongPasswordException) e.message!! else "Failed: ${e.javaClass.simpleName}" }
            password.fill('\u0000')
            busy = false
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
    }

    ScreenScaffold("Data & Backup", { nav.popBackStack() }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Backups are encrypted with your password (AES-256-GCM). Keep the file in Drive, email or a PC – without the password it can't be read. We can't recover a forgotten password. Photo / PDF attachments are not included.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            val last = settings.lastBackupAt
            val lastText = if (last == 0L) "Never backed up" else "Last backup: " + java.time.Instant.ofEpochMilli(last).atZone(java.time.ZoneId.systemDefault()).toLocalDate().let { com.spendly.app.ui.components.dayLabel(it) }
            Action(Icons.Rounded.CloudUpload, "Create encrypted backup", "${data.transactions.size} transactions, ${data.accounts.size} accounts · $lastText") {
                create.launch("pana-${LocalDate.now()}.pana")
            }
            Action(Icons.Rounded.Restore, "Restore from backup", "Replaces all current data") {
                // Never wipe data without a clear warning first.
                if (data.transactions.isEmpty() && data.accounts.size <= 2) open.launch(arrayOf("*/*")) else confirmRestore = true
            }
            Action(Icons.Rounded.TableView, "Export CSV", "Open in Excel / Google Sheets") {
                Export.share(ctx, "pana-all.csv", Export.csv(data.transactions, data))
            }
            if (busy) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
        }
    }

    if (mode != null) PasswordDialog(confirm = mode == "backup", onDismiss = { mode = null }) { run(it) }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            icon = { Icon(Icons.Rounded.Restore, null) },
            title = { Text("Replace all current data?") },
            text = {
                Text(
                    "Restoring replaces everything in Pana with the contents of the backup file.\n\n" +
                        "You currently have ${data.transactions.size} transactions in ${data.accounts.size} accounts. " +
                        "Anything added after the backup was made will be lost.\n\n" +
                        "Tip: back up your current data first, so you can always undo.",
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmRestore = false; open.launch(arrayOf("*/*")) }) {
                    Text("Restore anyway", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { confirmRestore = false; create.launch("pana-${LocalDate.now()}-before-restore.pana") }) { Text("Back up first") }
                    TextButton(onClick = { confirmRestore = false }) { Text("Cancel") }
                }
            },
        )
    }
}

@Composable
private fun Action(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PasswordDialog(confirm: Boolean, onDismiss: () -> Unit, onOk: (CharArray) -> Unit) {
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    val valid = p1.length >= 8 && (!confirm || p1 == p2)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (confirm) "Set backup password" else "Backup password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(p1, { p1 = it }, label = { Text("Password (min 8 chars)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                if (confirm) {
                    OutlinedTextField(p2, { p2 = it }, label = { Text("Confirm password") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = p2.isNotEmpty() && p1 != p2)
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = { TextButton(onClick = { onOk(p1.toCharArray()); p1 = ""; p2 = "" }, enabled = valid) { Text("Continue") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
