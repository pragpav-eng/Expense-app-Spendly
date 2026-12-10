package com.spendly.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/** Snapshot of everything the UI needs. Personal finance data is small, so we keep it in memory. */
data class AppData(
    val loaded: Boolean = false,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val labels: List<Label> = emptyList(),
    val people: List<Person> = emptyList(),
    val places: List<Place> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val txLabels: List<TxLabel> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val loans: List<Loan> = emptyList(),
    val recurring: List<Recurring> = emptyList(),
    val templates: List<Template> = emptyList(),
    val assets: List<Asset> = emptyList(),
    val splitBills: List<SplitBill> = emptyList(),
    val splitShares: List<SplitShare> = emptyList(),
    val pendingSms: List<PendingSms> = emptyList(),
) {
    val accountById by lazy { accounts.associateBy { it.id } }
    val categoryById by lazy { categories.associateBy { it.id } }
    val personById by lazy { people.associateBy { it.id } }
    val placeById by lazy { places.associateBy { it.id } }
    val labelById by lazy { labels.associateBy { it.id } }
    val labelsByTx by lazy { txLabels.groupBy({ it.txId }, { it.labelId }) }
}

@Serializable
data class BackupData(
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val labels: List<Label> = emptyList(),
    val people: List<Person> = emptyList(),
    val places: List<Place> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val txLabels: List<TxLabel> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val loans: List<Loan> = emptyList(),
    val recurring: List<Recurring> = emptyList(),
    val templates: List<Template> = emptyList(),
    val assets: List<Asset> = emptyList(),
    val splitBills: List<SplitBill> = emptyList(),
    val splitShares: List<SplitShare> = emptyList(),
)

class Repository(
    private val context: Context,
    val dao: SpendlyDao,
    val prefs: Prefs,
    /** Writes run on the app scope so they survive leaving a screen. */
    val appScope: CoroutineScope,
    settingsSource: Flow<Settings> = prefs.settings,
) {
    /**
     * Set when the encrypted database can't be opened (e.g. the Keystore key was wiped by a phone
     * reset / security update). The UI then shows a recovery screen instead of crashing in a loop.
     */
    val storageError = kotlinx.coroutines.flow.MutableStateFlow<Throwable?>(null)

    @Suppress("UNCHECKED_CAST")
    val data: StateFlow<AppData> = combine(
        listOf<Flow<List<Any>>>(
            dao.accounts(), dao.categories(), dao.labels(), dao.people(), dao.places(),
            dao.transactions(), dao.txLabels(), dao.budgets(), dao.goals(), dao.debts(),
            dao.loans(), dao.recurring(), dao.templates(), dao.assets(), dao.splitBills(),
            dao.splitShares(), dao.pendingSms(),
        ),
    ) { a ->
        AppData(
            loaded = true,
            accounts = a[0] as List<Account>, categories = a[1] as List<Category>,
            labels = a[2] as List<Label>, people = a[3] as List<Person>, places = a[4] as List<Place>,
            transactions = a[5] as List<Transaction>, txLabels = a[6] as List<TxLabel>,
            budgets = a[7] as List<Budget>, goals = a[8] as List<Goal>, debts = a[9] as List<Debt>,
            loans = a[10] as List<Loan>, recurring = a[11] as List<Recurring>,
            templates = a[12] as List<Template>, assets = a[13] as List<Asset>,
            splitBills = a[14] as List<SplitBill>, splitShares = a[15] as List<SplitShare>,
            pendingSms = a[16] as List<PendingSms>,
        )
    }.catch { e -> storageError.value = e }
        .stateIn(appScope, SharingStarted.Eagerly, AppData())

    val settings: StateFlow<Settings> = settingsSource.stateIn(appScope, SharingStarted.Eagerly, Settings())

    /** Text shared into Pana from another app, waiting to be turned into a transaction. */
    val incomingShare = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /**
     * Parses shared text. Returns the pending id to open in the transaction form, or null when no
     * amount could be found. Sharing the same message twice re-opens the same entry.
     */
    suspend fun handleSharedText(text: String): Long? = withContext(Dispatchers.IO) {
        val parsed = com.spendly.app.sms.SmsParser.parseShared(text) ?: return@withContext null
        val id = dao.insertPendingSmsIfNew(parsed)
        if (id > 0) id else dao.pendingSmsByFingerprint(parsed.fingerprint)?.let {
            if (it.status != SmsStatus.PENDING) dao.setSmsStatus(it.id, SmsStatus.PENDING)
            it.id
        }
    }

    fun launch(block: suspend SpendlyDao.() -> Unit) {
        appScope.launch(Dispatchers.IO) { dao.block() }
    }

    fun settings(block: suspend Prefs.() -> Unit) {
        appScope.launch { prefs.block() }
    }

    // ---------- transactions
    fun saveTransaction(tx: Transaction, labelIds: List<Long>, pendingSmsId: Long? = null) = launch {
        saveTransactionWithLabels(tx, labelIds)
        if (pendingSmsId != null) setSmsStatus(pendingSmsId, SmsStatus.ACCEPTED)
    }

    fun deleteTransaction(tx: Transaction) = launch {
        clearTxLabels(tx.id)
        deleteTransaction(tx)
        tx.attachments.lines().filter { it.isNotBlank() }.forEach { File(attachmentsDir(), it).delete() }
    }

    // ---------- attachments (copied into app-private storage, never referenced externally)
    fun attachmentsDir(): File = File(context.filesDir, "attachments").apply { mkdirs() }

    suspend fun importAttachment(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val type = context.contentResolver.getType(uri) ?: ""
            val ext = when {
                type.contains("pdf") -> "pdf"
                type.contains("png") -> "png"
                type.startsWith("image") -> "jpg"
                else -> "bin"
            }
            val name = "${UUID.randomUUID()}.$ext"
            context.contentResolver.openInputStream(uri)?.use { input ->
                File(attachmentsDir(), name).outputStream().use { input.copyTo(it) }
            } ?: return@runCatching null
            name
        }.getOrNull()
    }

    // ---------- backup
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun exportBackupJson(): ByteArray = withContext(Dispatchers.IO) {
        val b = BackupData(
            accounts = dao.allAccounts(), categories = dao.allCategories(), labels = dao.allLabels(),
            people = dao.allPeople(), places = dao.allPlaces(), transactions = dao.allTransactions(),
            txLabels = dao.allTxLabels(), budgets = dao.allBudgets(), goals = dao.allGoals(),
            debts = dao.allDebts(), loans = dao.allLoans(), recurring = dao.allRecurring(),
            templates = dao.allTemplates(), assets = dao.allAssets(), splitBills = dao.allSplitBills(),
            splitShares = dao.allSplitShares(),
        )
        json.encodeToString(BackupData.serializer(), b).toByteArray()
    }

    suspend fun restoreBackupJson(bytes: ByteArray) = withContext(Dispatchers.IO) {
        val b = json.decodeFromString(BackupData.serializer(), bytes.decodeToString())
        dao.replaceAll(b)
    }

    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.accountCount() == 0 && dao.allCategories().isEmpty()) Seed.insert(dao)
    }
}
