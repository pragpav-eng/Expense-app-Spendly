package com.spendly.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction as RoomTransaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SpendlyDao {
    // ---- observe
    @Query("SELECT * FROM accounts ORDER BY sortOrder, id") fun accounts(): Flow<List<Account>>
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE") fun categories(): Flow<List<Category>>
    @Query("SELECT * FROM labels ORDER BY name COLLATE NOCASE") fun labels(): Flow<List<Label>>
    @Query("SELECT * FROM people ORDER BY name COLLATE NOCASE") fun people(): Flow<List<Person>>
    @Query("SELECT * FROM places ORDER BY name COLLATE NOCASE") fun places(): Flow<List<Place>>
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC") fun transactions(): Flow<List<Transaction>>
    @Query("SELECT * FROM tx_labels") fun txLabels(): Flow<List<TxLabel>>
    @Query("SELECT * FROM budgets") fun budgets(): Flow<List<Budget>>
    @Query("SELECT * FROM goals") fun goals(): Flow<List<Goal>>
    @Query("SELECT * FROM debts ORDER BY date DESC") fun debts(): Flow<List<Debt>>
    @Query("SELECT * FROM loans") fun loans(): Flow<List<Loan>>
    @Query("SELECT * FROM recurring ORDER BY nextAt") fun recurring(): Flow<List<Recurring>>
    @Query("SELECT * FROM templates") fun templates(): Flow<List<Template>>
    @Query("SELECT * FROM assets") fun assets(): Flow<List<Asset>>
    @Query("SELECT * FROM split_bills ORDER BY date DESC") fun splitBills(): Flow<List<SplitBill>>
    @Query("SELECT * FROM split_shares") fun splitShares(): Flow<List<SplitShare>>
    @Query("SELECT * FROM pending_sms WHERE status = 'PENDING' ORDER BY timestamp DESC") fun pendingSms(): Flow<List<PendingSms>>

    // ---- one-shot reads
    @Query("SELECT COUNT(*) FROM accounts") suspend fun accountCount(): Int
    @Query("SELECT * FROM accounts") suspend fun allAccounts(): List<Account>
    @Query("SELECT * FROM categories") suspend fun allCategories(): List<Category>
    @Query("SELECT * FROM labels") suspend fun allLabels(): List<Label>
    @Query("SELECT * FROM people") suspend fun allPeople(): List<Person>
    @Query("SELECT * FROM places") suspend fun allPlaces(): List<Place>
    @Query("SELECT * FROM transactions") suspend fun allTransactions(): List<Transaction>
    @Query("SELECT * FROM tx_labels") suspend fun allTxLabels(): List<TxLabel>
    @Query("SELECT * FROM budgets") suspend fun allBudgets(): List<Budget>
    @Query("SELECT * FROM goals") suspend fun allGoals(): List<Goal>
    @Query("SELECT * FROM debts") suspend fun allDebts(): List<Debt>
    @Query("SELECT * FROM loans") suspend fun allLoans(): List<Loan>
    @Query("SELECT * FROM recurring") suspend fun allRecurring(): List<Recurring>
    @Query("SELECT * FROM templates") suspend fun allTemplates(): List<Template>
    @Query("SELECT * FROM assets") suspend fun allAssets(): List<Asset>
    @Query("SELECT * FROM split_bills") suspend fun allSplitBills(): List<SplitBill>
    @Query("SELECT * FROM split_shares") suspend fun allSplitShares(): List<SplitShare>
    @Query("SELECT * FROM pending_sms") suspend fun allPendingSms(): List<PendingSms>
    @Query("SELECT * FROM recurring WHERE active = 1 AND nextAt <= :now") suspend fun dueRecurring(now: Long): List<Recurring>
    @Query("SELECT * FROM pending_sms WHERE id = :id") suspend fun pendingSmsById(id: Long): PendingSms?
    @Query("SELECT * FROM pending_sms WHERE fingerprint = :fp LIMIT 1") suspend fun pendingSmsByFingerprint(fp: String): PendingSms?
    @Query("SELECT * FROM transactions WHERE id = :id") suspend fun transaction(id: Long): Transaction?
    @Query("SELECT labelId FROM tx_labels WHERE txId = :txId") suspend fun labelIdsFor(txId: Long): List<Long>

    // ---- writes
    @Upsert suspend fun upsertAccount(a: Account): Long
    @Upsert suspend fun upsertCategory(c: Category): Long
    @Upsert suspend fun upsertLabel(l: Label): Long
    @Upsert suspend fun upsertPerson(p: Person): Long
    @Upsert suspend fun upsertPlace(p: Place): Long
    @Upsert suspend fun upsertTransaction(t: Transaction): Long
    @Upsert suspend fun upsertBudget(b: Budget): Long
    @Upsert suspend fun upsertGoal(g: Goal): Long
    @Upsert suspend fun upsertDebt(d: Debt): Long
    @Upsert suspend fun upsertLoan(l: Loan): Long
    @Upsert suspend fun upsertRecurring(r: Recurring): Long
    @Upsert suspend fun upsertTemplate(t: Template): Long
    @Upsert suspend fun upsertAsset(a: Asset): Long
    @Upsert suspend fun upsertSplitBill(s: SplitBill): Long
    @Upsert suspend fun upsertSplitShare(s: SplitShare): Long
    @Upsert suspend fun upsertPendingSms(p: PendingSms): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertPendingSmsIfNew(p: PendingSms): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertTxLabels(l: List<TxLabel>)

    @Delete suspend fun deleteAccount(a: Account)
    @Delete suspend fun deleteCategory(c: Category)
    @Delete suspend fun deleteLabel(l: Label)
    @Delete suspend fun deletePerson(p: Person)
    @Delete suspend fun deletePlace(p: Place)
    @Delete suspend fun deleteTransaction(t: Transaction)
    @Delete suspend fun deleteBudget(b: Budget)
    @Delete suspend fun deleteGoal(g: Goal)
    @Delete suspend fun deleteDebt(d: Debt)
    @Delete suspend fun deleteLoan(l: Loan)
    @Delete suspend fun deleteRecurring(r: Recurring)
    @Delete suspend fun deleteTemplate(t: Template)
    @Delete suspend fun deleteAsset(a: Asset)
    @Delete suspend fun deleteSplitBill(s: SplitBill)
    @Query("DELETE FROM split_shares WHERE splitId = :splitId") suspend fun deleteSharesFor(splitId: Long)
    @Query("DELETE FROM tx_labels WHERE txId = :txId") suspend fun clearTxLabels(txId: Long)
    @Query("DELETE FROM tx_labels WHERE labelId = :labelId") suspend fun clearLabelLinks(labelId: Long)
    @Query("DELETE FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId") suspend fun deleteTransactionsOf(accountId: Long)
    @Query("UPDATE transactions SET categoryId = NULL WHERE categoryId = :categoryId") suspend fun unlinkCategory(categoryId: Long)
    @Query("UPDATE transactions SET goalId = NULL WHERE goalId = :goalId") suspend fun unlinkGoal(goalId: Long)
    @Query("UPDATE pending_sms SET status = :status WHERE id = :id") suspend fun setSmsStatus(id: Long, status: SmsStatus)

    @RoomTransaction
    suspend fun saveTransactionWithLabels(t: Transaction, labelIds: List<Long>): Long {
        val id = upsertTransaction(t).let { if (it == -1L) t.id else it }
        clearTxLabels(id)
        if (labelIds.isNotEmpty()) insertTxLabels(labelIds.map { TxLabel(id, it) })
        return id
    }

    @RoomTransaction
    suspend fun saveSplit(bill: SplitBill, shares: List<SplitShare>) {
        val id = upsertSplitBill(bill).let { if (it == -1L) bill.id else it }
        deleteSharesFor(id)
        shares.forEach { upsertSplitShare(it.copy(id = 0, splitId = id)) }
    }

    // ---- wipe (used by restore)
    @Query("DELETE FROM accounts") suspend fun wipeAccounts()
    @Query("DELETE FROM categories") suspend fun wipeCategories()
    @Query("DELETE FROM labels") suspend fun wipeLabels()
    @Query("DELETE FROM people") suspend fun wipePeople()
    @Query("DELETE FROM places") suspend fun wipePlaces()
    @Query("DELETE FROM transactions") suspend fun wipeTransactions()
    @Query("DELETE FROM tx_labels") suspend fun wipeTxLabels()
    @Query("DELETE FROM budgets") suspend fun wipeBudgets()
    @Query("DELETE FROM goals") suspend fun wipeGoals()
    @Query("DELETE FROM debts") suspend fun wipeDebts()
    @Query("DELETE FROM loans") suspend fun wipeLoans()
    @Query("DELETE FROM recurring") suspend fun wipeRecurring()
    @Query("DELETE FROM templates") suspend fun wipeTemplates()
    @Query("DELETE FROM assets") suspend fun wipeAssets()
    @Query("DELETE FROM split_bills") suspend fun wipeSplitBills()
    @Query("DELETE FROM split_shares") suspend fun wipeSplitShares()
    @Query("DELETE FROM pending_sms") suspend fun wipePendingSms()

    @Insert suspend fun insertAccounts(l: List<Account>)
    @Insert suspend fun insertCategories(l: List<Category>)
    @Insert suspend fun insertLabels(l: List<Label>)
    @Insert suspend fun insertPeople(l: List<Person>)
    @Insert suspend fun insertPlaces(l: List<Place>)
    @Insert suspend fun insertTransactions(l: List<Transaction>)
    @Insert suspend fun insertBudgets(l: List<Budget>)
    @Insert suspend fun insertGoals(l: List<Goal>)
    @Insert suspend fun insertDebts(l: List<Debt>)
    @Insert suspend fun insertLoans(l: List<Loan>)
    @Insert suspend fun insertRecurring(l: List<Recurring>)
    @Insert suspend fun insertTemplates(l: List<Template>)
    @Insert suspend fun insertAssets(l: List<Asset>)
    @Insert suspend fun insertSplitBills(l: List<SplitBill>)
    @Insert suspend fun insertSplitShares(l: List<SplitShare>)
    @Insert suspend fun insertPendingSmsList(l: List<PendingSms>)

    @RoomTransaction
    suspend fun replaceAll(b: BackupData) {
        wipeTxLabels(); wipeTransactions(); wipeAccounts(); wipeCategories(); wipeLabels(); wipePeople()
        wipePlaces(); wipeBudgets(); wipeGoals(); wipeDebts(); wipeLoans(); wipeRecurring(); wipeTemplates()
        wipeAssets(); wipeSplitShares(); wipeSplitBills(); wipePendingSms()
        insertAccounts(b.accounts); insertCategories(b.categories); insertLabels(b.labels); insertPeople(b.people)
        insertPlaces(b.places); insertTransactions(b.transactions); insertTxLabels(b.txLabels)
        insertBudgets(b.budgets); insertGoals(b.goals); insertDebts(b.debts); insertLoans(b.loans)
        insertRecurring(b.recurring); insertTemplates(b.templates); insertAssets(b.assets)
        insertSplitBills(b.splitBills); insertSplitShares(b.splitShares)
    }
}
