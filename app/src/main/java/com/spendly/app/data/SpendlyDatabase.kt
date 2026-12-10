package com.spendly.app.data

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.spendly.app.security.KeyManager
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        Account::class, Category::class, Label::class, Person::class, Place::class,
        Transaction::class, TxLabel::class, Budget::class, Goal::class, Debt::class,
        Loan::class, Recurring::class, Template::class, Asset::class, SplitBill::class,
        SplitShare::class, PendingSms::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class SpendlyDatabase : RoomDatabase() {
    abstract fun dao(): SpendlyDao

    companion object {
        private const val NAME = "spendly.db"

        /** v2: transactions can be linked to a savings goal (contributions / withdrawals). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN goalId INTEGER")
            }
        }
        private const val PREFS = "spendly_keys"
        private const val PREF_RAW = "db_raw_key"

        /**
         * SECURITY: the whole database file is encrypted with SQLCipher (AES-256).
         * The random 256-bit key is itself encrypted by a non-exportable Android Keystore key.
         *
         * PERFORMANCE: the key is handed to SQLCipher as a *raw* key (`x'…'`). Passphrases normally go
         * through PBKDF2 (256 000 rounds) on every open — ~2.3 s on a budget phone — which only helps
         * against guessable passwords. A random 256-bit key gains nothing from it, so we skip it.
         */
        fun create(context: Context): SpendlyDatabase {
            System.loadLibrary("sqlcipher")
            val secret = KeyManager.databasePassphrase(context)
            val hex = secret.joinToString("") { "%02x".format(it) }
            val rawKey = "x'$hex'".toByteArray(Charsets.US_ASCII)

            val key = when {
                migrateToRawKey(context, secret, hex) -> rawKey
                else -> secret // migration failed: keep using the legacy key this run, data stays readable
            }
            return Room.databaseBuilder(context, SpendlyDatabase::class.java, NAME)
                .openHelperFactory(SupportOpenHelperFactory(key))
                .addMigrations(MIGRATION_1_2)
                .build()
        }

        /**
         * One-time upgrade for installs created before the raw-key change: open with the old
         * (PBKDF2) passphrase and PRAGMA rekey to the raw key. Returns true when the raw key can be used.
         */
        private fun migrateToRawKey(context: Context, legacyKey: ByteArray, hex: String): Boolean {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(PREF_RAW, false)) return true
            val file = context.getDatabasePath(NAME)
            if (!file.exists()) {
                prefs.edit().putBoolean(PREF_RAW, true).commit() // brand-new install: raw key from day one
                return true
            }
            return try {
                val db = SQLiteDatabase.openDatabase(file.path, legacyKey, null, SQLiteDatabase.OPEN_READWRITE, null, null)
                db.rawQuery("PRAGMA rekey = \"x'$hex'\";", null).use { it.moveToFirst() }
                db.close()
                prefs.edit().putBoolean(PREF_RAW, true).commit()
                Log.i("Pana", "Database re-keyed to raw key")
                true
            } catch (e: Exception) {
                Log.w("Pana", "Raw-key migration failed; staying on legacy key", e)
                false
            }
        }
    }
}
