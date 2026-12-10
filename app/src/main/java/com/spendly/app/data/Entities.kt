package com.spendly.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** All money values are stored as Long minor units (paise / cents) to avoid floating point errors. */

enum class TxType { EXPENSE, INCOME, TRANSFER }
enum class AccountType { BANK, CASH, WALLET, CREDIT_CARD, INVESTMENT }
enum class DebtType { LEND, BORROW }
enum class Frequency { DAILY, WEEKLY, MONTHLY, YEARLY }
enum class SmsStatus { PENDING, ACCEPTED, DISMISSED }

@Serializable
@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val holder: String = "",
    val type: AccountType = AccountType.BANK,
    val initialBalance: Long = 0,
    val color: Int,
    /** Last digits used to match bank SMS, e.g. "1234". */
    val smsHint: String = "",
    val archived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val color: Int,
    val type: TxType = TxType.EXPENSE,
)

@Serializable
@Entity(tableName = "labels")
data class Label(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Int,
)

@Serializable
@Entity(tableName = "people")
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Serializable
@Entity(tableName = "places")
data class Place(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
)

@Serializable
@Entity(
    tableName = "transactions",
    indices = [Index("timestamp"), Index("accountId"), Index("categoryId")],
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val type: TxType,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val personId: Long? = null,
    val placeId: Long? = null,
    val debtId: Long? = null,
    val loanId: Long? = null,
    val note: String = "",
    val timestamp: Long,
    /** Excluded transactions still move account balances but are left out of stats & reports. */
    val excluded: Boolean = false,
    /** Newline separated file names inside the app-private attachments dir. */
    val attachments: String = "",
    val source: String = "manual",
    /** Money moved into (EXPENSE) or out of (INCOME) a savings goal. Added in DB version 2. */
    val goalId: Long? = null,
)

@Serializable
@Entity(tableName = "tx_labels", primaryKeys = ["txId", "labelId"], indices = [Index("labelId")])
data class TxLabel(val txId: Long, val labelId: Long)

@Serializable
@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val limit: Long,
    /** Comma separated category ids; empty = all expenses. */
    val categoryIds: String = "",
    val period: Frequency = Frequency.MONTHLY,
    val color: Int,
)

@Serializable
@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val target: Long,
    val saved: Long = 0,
    val deadline: Long? = null,
    val color: Int,
)

@Serializable
@Entity(tableName = "debts")
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val type: DebtType,
    val amount: Long,
    val note: String = "",
    val date: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val settled: Boolean = false,
)

@Serializable
@Entity(tableName = "loans")
data class Loan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val lender: String = "",
    val principal: Long,
    val annualRate: Double,
    val tenureMonths: Int,
    val startDate: Long,
)

@Serializable
@Entity(tableName = "recurring")
data class Recurring(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val type: TxType,
    val accountId: Long,
    val categoryId: Long? = null,
    val frequency: Frequency,
    val nextAt: Long,
    val active: Boolean = true,
)

@Serializable
@Entity(tableName = "templates")
data class Template(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val type: TxType,
    val accountId: Long? = null,
    val categoryId: Long? = null,
)

@Serializable
@Entity(tableName = "assets")
data class Asset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String = "Other",
    val value: Long,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "split_bills")
data class SplitBill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val total: Long,
    val date: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "split_shares", indices = [Index("splitId")])
data class SplitShare(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val splitId: Long,
    val person: String,
    val amount: Long,
    val settled: Boolean = false,
)

/**
 * A transaction detected from a bank SMS, waiting for the user to confirm.
 * SECURITY: the raw SMS body is never stored — only the parsed fields.
 */
@Serializable
@Entity(tableName = "pending_sms", indices = [Index(value = ["fingerprint"], unique = true)])
data class PendingSms(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val amount: Long,
    val type: TxType,
    val accountHint: String = "",
    val merchant: String = "",
    val timestamp: Long,
    val fingerprint: String,
    val status: SmsStatus = SmsStatus.PENDING,
)
