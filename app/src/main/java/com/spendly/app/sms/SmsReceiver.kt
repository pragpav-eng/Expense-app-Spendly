package com.spendly.app.sms

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.spendly.app.MainActivity
import com.spendly.app.R
import com.spendly.app.SpendlyApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives incoming SMS. Declared with android:permission="android.permission.BROADCAST_SMS"
 * so only the system telephony stack can trigger it — other apps cannot inject fake SMS.
 */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val app = context.applicationContext as SpendlyApp
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!app.container.prefs.current().smsEnabled) return@launch
                val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return@launch
                // Multi-part SMS arrive as several PDUs from the same sender.
                messages.groupBy { it.originatingAddress.orEmpty() }.forEach { (sender, parts) ->
                    val body = parts.joinToString("") { it.messageBody.orEmpty() }
                    val ts = parts.first().timestampMillis
                    val parsed = SmsParser.parse(sender, body, ts) ?: return@forEach
                    val id = app.container.dao.insertPendingSmsIfNew(parsed)
                    if (id > 0) notify(context, parsed.type == com.spendly.app.data.TxType.EXPENSE)
                }
            } catch (e: Exception) {
                android.util.Log.w("Pana", "SMS handling failed", e) // never crash on an incoming SMS
            } finally {
                pending.finish()
            }
        }
    }

    private fun notify(context: Context, expense: Boolean) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Detected transactions", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        // PRIVACY: no amounts or merchant in the notification; hidden on the lock screen.
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (expense) "New expense detected" else "New income detected")
            .setContentText("Tap to review and add it in Pana")
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("Pana").setContentText("New transaction detected").build(),
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(4201, n) }
    }

    companion object { const val CHANNEL = "detected_tx" }
}
