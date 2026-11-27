package com.spendly.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.spendly.app.security.KeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        Account::class, Category::class, Label::class, Person::class, Place::class,
        Transaction::class, TxLabel::class, Budget::class, Goal::class, Debt::class,
        Loan::class, Recurring::class, Template::class, Asset::class, SplitBill::class,
        SplitShare::class, PendingSms::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class SpendlyDatabase : RoomDatabase() {
    abstract fun dao(): SpendlyDao

    companion object {
        /**
         * SECURITY: the whole database file is encrypted with SQLCipher (AES-256).
         * The random passphrase is itself encrypted by a non-exportable Android Keystore key.
         */
        fun create(context: Context): SpendlyDatabase {
            System.loadLibrary("sqlcipher")
            val passphrase = KeyManager.databasePassphrase(context)
            return Room.databaseBuilder(context, SpendlyDatabase::class.java, "spendly.db")
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .build()
        }
    }
}
