package com.spendly.app

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.spendly.app.data.Prefs
import com.spendly.app.data.Repository
import com.spendly.app.data.SpendlyDatabase
import com.spendly.app.work.RecurringWorker
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class AppContainer(app: Application) {
    private var repoRef: Repository? = null

    /** Background failures are logged, never crash the app; storage/key failures show the recovery screen. */
    private val errors = CoroutineExceptionHandler { _, e ->
        Log.w("Pana", "Background task failed", e)
        if (isStorageFailure(e)) repoRef?.storageError?.value = e
    }
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + errors)
    val db: SpendlyDatabase by lazy { SpendlyDatabase.create(app) }
    val dao get() = db.dao()
    val prefs = Prefs(app)
    val repo: Repository by lazy { Repository(app, dao, prefs, appScope).also { repoRef = it } }

    companion object {
        /** True for "the encrypted data / its key can't be used" errors, as opposed to ordinary bugs. */
        fun isStorageFailure(e: Throwable): Boolean {
            var t: Throwable? = e
            while (t != null) {
                val name = t.javaClass.name
                val msg = t.message.orEmpty().lowercase()
                if (t is java.security.GeneralSecurityException || name.startsWith("android.security.keystore") ||
                    (name.endsWith("SQLiteException") && ("not a database" in msg || "encrypted" in msg || "file is not" in msg))
                ) return true
                t = t.cause
            }
            return false
        }
    }
}

class SpendlyApp : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch(Dispatchers.IO) {
            runCatching { container.repo }.onFailure { return@launch } // MainActivity shows recovery
            container.repo.seedIfEmpty()
            RecurringWorker.runDue(container.dao)
        }
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "recurring",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RecurringWorker>(12, TimeUnit.HOURS).build(),
        )
    }
}
