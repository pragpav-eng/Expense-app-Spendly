package com.spendly.app.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.spendly.app.data.SpendlyDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Scans the SMS inbox (last [days] days) for bank transactions. Runs only on user request. */
object SmsScanner {
    suspend fun scan(context: Context, dao: SpendlyDao, days: Int = 30): Int = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext 0
        }
        val since = System.currentTimeMillis() - days * 86_400_000L
        var added = 0
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            "${Telephony.Sms.DATE} >= ?",
            arrayOf(since.toString()),
            "${Telephony.Sms.DATE} DESC",
        )?.use { c ->
            val iA = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val iB = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val iD = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
            while (c.moveToNext()) {
                val parsed = SmsParser.parse(c.getString(iA) ?: continue, c.getString(iB) ?: continue, c.getLong(iD)) ?: continue
                if (dao.insertPendingSmsIfNew(parsed) > 0) added++
            }
        }
        added
    }
}
