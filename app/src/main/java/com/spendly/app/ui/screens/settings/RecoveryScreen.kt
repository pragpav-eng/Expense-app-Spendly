package com.spendly.app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.spendly.app.security.StorageReset

/**
 * Shown instead of crashing when the encrypted data can't be unlocked.
 * Reset needs the word RESET typed in, so nobody wipes their data by accident.
 */
@Composable
fun RecoveryScreen(onRetry: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var confirm by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().background(cs.background).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(80.dp).clip(RoundedCornerShape(26.dp)).background(cs.errorContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.LockReset, null, Modifier.size(40.dp), tint = cs.onErrorContainer)
        }
        Spacer(Modifier.height(20.dp))
        Text("Pana can't unlock your data", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(10.dp))
        Text(
            "Your data is encrypted with a key kept in this phone's secure hardware, and that key is no longer available. " +
                "This can happen after a phone reset, a security update, or restoring the phone from a cloud backup.",
            style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "If you have a Pana backup file (.pana), reset the app and then use Data & backup → Restore. " +
                "Without a backup, the old data can't be recovered — this is what keeps it private.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(28.dp))
        OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Try again") }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { confirm = true },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
        ) { Text("Reset and start fresh") }
    }

    if (confirm) {
        var typed by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Reset Pana?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("This deletes the locked data on this phone. You can then restore a backup file. Type RESET to confirm.")
                    OutlinedTextField(typed, { typed = it }, singleLine = true, label = { Text("Type RESET") })
                }
            },
            confirmButton = {
                TextButton(onClick = { StorageReset.wipeAndRestart(ctx) }, enabled = typed.trim() == "RESET") {
                    Text("Reset", color = cs.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}
