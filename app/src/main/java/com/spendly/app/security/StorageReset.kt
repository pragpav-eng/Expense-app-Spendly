package com.spendly.app.security

import android.content.Context
import android.content.Intent
import java.io.File
import java.security.KeyStore
import kotlin.system.exitProcess

/**
 * Last-resort recovery when the encrypted database can no longer be opened — typically because
 * Android wiped the Keystore key (phone reset, some OEM security updates). The data file is
 * unreadable without that key, so the only way forward is a fresh, empty database; the user then
 * restores their password-protected backup file.
 */
object StorageReset {
    fun wipeAndRestart(context: Context) {
        val app = context.applicationContext
        listOf("spendly.db", "spendly.db-wal", "spendly.db-shm", "spendly.db-journal").forEach {
            app.getDatabasePath(it).delete()
        }
        app.getSharedPreferences("spendly_keys", Context.MODE_PRIVATE).edit().clear().commit()
        runCatching {
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("spendly_db_wrap_key")
        }
        File(app.filesDir, "attachments").deleteRecursively()

        // Relaunch cleanly in a fresh process.
        app.packageManager.getLaunchIntentForPackage(app.packageName)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            app.startActivity(it)
        }
        exitProcess(0)
    }
}
