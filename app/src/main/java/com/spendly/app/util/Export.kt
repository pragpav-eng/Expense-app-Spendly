package com.spendly.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.spendly.app.data.AppData
import com.spendly.app.data.Transaction
import java.io.File
import java.time.format.DateTimeFormatter

object Export {
    /** Escapes a CSV cell and neutralises spreadsheet formula injection (=, +, -, @). */
    private fun cell(v: String): String {
        var s = v.replace("\r", " ").replace("\n", " ")
        if (s.isNotEmpty() && s[0] in "=+-@\t") s = "'$s"
        return if (s.any { it == ',' || it == '"' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
    }

    fun csv(txs: List<Transaction>, d: AppData): String = buildString {
        appendLine("Date,Time,Title,Type,Amount,Account,To account,Category,Labels,Payee,Place,Excluded,Note")
        val df = DateTimeFormatter.ISO_LOCAL_DATE
        val tf = DateTimeFormatter.ofPattern("HH:mm")
        txs.forEach { t ->
            val dt = t.timestamp.toLocalDateTime()
            appendLine(
                listOf(
                    dt.format(df), dt.format(tf), t.title, t.type.name,
                    java.math.BigDecimal(t.amount).movePointLeft(2).toPlainString(),
                    d.accountById[t.accountId]?.name.orEmpty(),
                    t.toAccountId?.let { d.accountById[it]?.name }.orEmpty(),
                    t.categoryId?.let { d.categoryById[it]?.name }.orEmpty(),
                    d.labelsByTx[t.id]?.mapNotNull { d.labelById[it]?.name }?.joinToString(";").orEmpty(),
                    t.personId?.let { d.personById[it]?.name }.orEmpty(),
                    t.placeId?.let { d.placeById[it]?.name }.orEmpty(),
                    if (t.excluded) "yes" else "no",
                    t.note,
                ).joinToString(",") { cell(it) },
            )
        }
    }

    /** Writes into app cache and opens the share sheet. The file is only readable via a one-time URI grant. */
    fun share(context: Context, name: String, content: String, mime: String = "text/csv") {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // don't leave old exports lying around
        val f = File(dir, name).apply { writeText(content) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", f)
        val send = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "Export").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
