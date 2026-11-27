package com.spendly.app

import android.app.Application
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.spendly.app.data.Prefs
import com.spendly.app.data.Repository
import com.spendly.app.data.SpendlyDatabase
import com.spendly.app.work.RecurringWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val db: SpendlyDatabase by lazy { SpendlyDatabase.create(app) }
    val dao get() = db.dao()
    val prefs = Prefs(app)
    val repo: Repository by lazy { Repository(app, dao, prefs, appScope) }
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
