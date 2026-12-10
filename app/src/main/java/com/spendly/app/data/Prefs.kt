package com.spendly.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class HomeCard(val title: String) {
    BUDGETS("Budgets"), ASSETS("Assets"), BILL_SPLITTER("Bill Splitter"), LEND_BORROW("Lend & Borrow"),
    GOALS("Goals"), LABELS("Labels"), ANALYTICS("Analytics"), RECURRING("Recurring"),
    CATEGORIES("Categories"), WEEKLY("Weekly"), LAST_30_DAYS("Last 30 Days"), PLACES("Places"),
    PEOPLE("People"), SPENDING_HABITS("Spending Habits"), ACCOUNTS("Accounts"), REPORTS("Reports"),
    LOANS("Loans"),
}

enum class HomeSection(val title: String) {
    OVERVIEW("Overview cards"), SMS("Detected from SMS"), TEMPLATES("Templates"),
    CALENDAR("Calendar heatmap"), TREND("Trend Graph"), BUDGETS("Track budgets"),
    RECENT("Recent transactions"),
}

data class HomeItem<T>(val key: T, val enabled: Boolean)

data class Settings(
    /** false until DataStore has been read — UI renders nothing (no unlocked flash) until then. */
    val loaded: Boolean = false,
    val userName: String = "",
    val currency: String = "INR",
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val hideAmounts: Boolean = false,
    val appLock: Boolean = false,
    val secureScreen: Boolean = true,
    val smsEnabled: Boolean = false,
    val onboarded: Boolean = false,
    /** Epoch millis of the last successful encrypted backup (0 = never). */
    val lastBackupAt: Long = 0,
    /** Backup reminder hidden until this time ("Later"). */
    val backupSnoozeUntil: Long = 0,
    val cards: List<HomeItem<HomeCard>> = defaultCards(),
    val sections: List<HomeItem<HomeSection>> = HomeSection.entries.map { HomeItem(it, true) },
)

private fun defaultCards(): List<HomeItem<HomeCard>> {
    val off = setOf(HomeCard.ASSETS, HomeCard.BILL_SPLITTER, HomeCard.RECURRING)
    return HomeCard.entries.map { HomeItem(it, it !in off) }
}

private val Context.dataStore by preferencesDataStore(name = "settings")

class Prefs(private val context: Context) {
    private object K {
        val name = stringPreferencesKey("name")
        val currency = stringPreferencesKey("currency")
        val theme = stringPreferencesKey("theme")
        val hide = booleanPreferencesKey("hide")
        val lock = booleanPreferencesKey("lock")
        val secure = booleanPreferencesKey("secure")
        val sms = booleanPreferencesKey("sms")
        val onboarded = booleanPreferencesKey("onboarded")
        val lastBackup = longPreferencesKey("last_backup")
        val backupSnooze = longPreferencesKey("backup_snooze")
        val cards = stringPreferencesKey("cards")
        val sections = stringPreferencesKey("sections")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { it.toSettings() }

    suspend fun current(): Settings = settings.first()

    private fun Preferences.toSettings() = Settings(
        loaded = true,
        userName = this[K.name] ?: "",
        currency = this[K.currency] ?: "INR",
        theme = this[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
        hideAmounts = this[K.hide] ?: false,
        appLock = this[K.lock] ?: false,
        // Release builds block screenshots by default; debug builds don't, so testing tools can capture screens.
        secureScreen = this[K.secure] ?: !com.spendly.app.BuildConfig.DEBUG,
        smsEnabled = this[K.sms] ?: false,
        onboarded = this[K.onboarded] ?: false,
        lastBackupAt = this[K.lastBackup] ?: 0,
        backupSnoozeUntil = this[K.backupSnooze] ?: 0,
        cards = decode(this[K.cards], HomeCard.entries, defaultCards()),
        sections = decode(this[K.sections], HomeSection.entries, HomeSection.entries.map { HomeItem(it, true) }),
    )

    /** Decodes "KEY:1,KEY:0" keeping user order, appending any new keys added in app updates. */
    private fun <T : Enum<T>> decode(raw: String?, all: List<T>, default: List<HomeItem<T>>): List<HomeItem<T>> {
        if (raw.isNullOrBlank()) return default
        val parsed = raw.split(',').mapNotNull { part ->
            val (k, v) = part.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
            all.firstOrNull { it.name == k }?.let { HomeItem(it, v == "1") }
        }
        val missing = all.filter { e -> parsed.none { it.key == e } }.map { HomeItem(it, true) }
        return parsed + missing
    }

    private fun <T : Enum<T>> encode(items: List<HomeItem<T>>) =
        items.joinToString(",") { "${it.key.name}:${if (it.enabled) 1 else 0}" }

    suspend fun setName(v: String) = context.dataStore.edit { it[K.name] = v }
    suspend fun setCurrency(v: String) = context.dataStore.edit { it[K.currency] = v }
    suspend fun setTheme(v: ThemeMode) = context.dataStore.edit { it[K.theme] = v.name }
    suspend fun setHideAmounts(v: Boolean) = context.dataStore.edit { it[K.hide] = v }
    suspend fun setAppLock(v: Boolean) = context.dataStore.edit { it[K.lock] = v }
    suspend fun setSecureScreen(v: Boolean) = context.dataStore.edit { it[K.secure] = v }
    suspend fun setSmsEnabled(v: Boolean) = context.dataStore.edit { it[K.sms] = v }
    suspend fun setOnboarded(v: Boolean) = context.dataStore.edit { it[K.onboarded] = v }
    suspend fun setLastBackup(v: Long) = context.dataStore.edit { it[K.lastBackup] = v }
    suspend fun snoozeBackupReminder(until: Long) = context.dataStore.edit { it[K.backupSnooze] = until }
    suspend fun setCards(v: List<HomeItem<HomeCard>>) = context.dataStore.edit { it[K.cards] = encode(v) }
    suspend fun setSections(v: List<HomeItem<HomeSection>>) = context.dataStore.edit { it[K.sections] = encode(v) }
}
