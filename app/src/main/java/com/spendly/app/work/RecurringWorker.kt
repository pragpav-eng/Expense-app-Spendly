package com.spendly.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.spendly.app.SpendlyApp
import com.spendly.app.data.SpendlyDao
import com.spendly.app.data.Stats
import com.spendly.app.data.Transaction

/** Creates transactions for recurring items that have come due. */
class RecurringWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        runDue((applicationContext as SpendlyApp).container.dao)
        return Result.success()
    }

    companion object {
        suspend fun runDue(dao: SpendlyDao) {
            val now = System.currentTimeMillis()
            dao.dueRecurring(now).forEach { r ->
                var at = r.nextAt
                var guard = 0
                while (at <= now && guard++ < 400) {
                    dao.upsertTransaction(
                        Transaction(
                            title = r.title, amount = r.amount, type = r.type, accountId = r.accountId,
                            categoryId = r.categoryId, timestamp = at, source = "recurring",
                        ),
                    )
                    at = Stats.nextOccurrence(at, r.frequency)
                }
                dao.upsertRecurring(r.copy(nextAt = at))
            }
        }
    }
}
