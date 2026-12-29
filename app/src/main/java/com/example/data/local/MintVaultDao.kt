package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetCategoryDao {
    @Query("SELECT * FROM budget_categories ORDER BY name ASC")
    fun observeAll(): Flow<List<BudgetCategoryEntity>>

    @Query("SELECT * FROM budget_categories WHERE id = :id")
    suspend fun getById(id: Long): BudgetCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: BudgetCategoryEntity): Long

    @Update
    suspend fun update(category: BudgetCategoryEntity)

    @Query("DELETE FROM budget_categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM budget_categories")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE timestampMillis >= :startMillis AND timestampMillis < :endMillis ORDER BY timestampMillis DESC")
    fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amountUsd), 0.0) FROM expenses WHERE categoryId = :categoryId AND timestampMillis >= :startMillis AND timestampMillis < :endMillis")
    suspend fun sumForCategoryBetween(categoryId: Long, startMillis: Long, endMillis: Long): Double

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expenses WHERE categoryId = :categoryId")
    suspend fun deleteByCategoryId(categoryId: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface IncomeDao {
    @Query("SELECT * FROM incomes ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM incomes WHERE timestampMillis >= :startMillis AND timestampMillis < :endMillis ORDER BY timestampMillis DESC")
    fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<IncomeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(income: IncomeEntity): Long

    @Update
    suspend fun update(income: IncomeEntity)

    @Query("DELETE FROM incomes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM incomes")
    suspend fun deleteAll()
}

@Dao
interface RecurringExpenseDao {
    @Query("SELECT * FROM recurring_expenses ORDER BY nextDueDateMillis ASC")
    fun observeAll(): Flow<List<RecurringExpenseEntity>>

    @Query("SELECT * FROM recurring_expenses WHERE isActive = 1")
    suspend fun getActiveOnce(): List<RecurringExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RecurringExpenseEntity): Long

    @Update
    suspend fun update(item: RecurringExpenseEntity)

    @Query("DELETE FROM recurring_expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recurring_expenses WHERE categoryId = :categoryId")
    suspend fun deleteByCategoryId(categoryId: Long)

    @Query("DELETE FROM recurring_expenses")
    suspend fun deleteAll()
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY id DESC")
    fun observeAll(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE linkedDebtId = :debtId")
    suspend fun getByLinkedDebtId(debtId: Long): List<SavingsGoalEntity>

    @Query("UPDATE savings_goals SET linkedDebtId = NULL WHERE linkedDebtId = :debtId")
    suspend fun unlinkDebtId(debtId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(goal: SavingsGoalEntity): Long

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAll()
}

@Dao
interface WealthAccountDao {
    @Query("SELECT * FROM wealth_accounts ORDER BY accountType ASC, name ASC")
    fun observeAll(): Flow<List<WealthAccountEntity>>

    @Query("SELECT * FROM wealth_accounts")
    suspend fun getAllOnce(): List<WealthAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: WealthAccountEntity): Long

    @Update
    suspend fun update(account: WealthAccountEntity)

    @Query("DELETE FROM wealth_accounts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM wealth_accounts")
    suspend fun deleteAll()
}

@Dao
interface StockHoldingDao {
    @Query("SELECT * FROM stock_holdings ORDER BY symbol ASC")
    fun observeAll(): Flow<List<StockHoldingEntity>>

    @Query("SELECT * FROM stock_holdings")
    suspend fun getAllOnce(): List<StockHoldingEntity>

    @Query("SELECT * FROM stock_holdings WHERE symbol = :symbol LIMIT 1")
    suspend fun getBySymbol(symbol: String): StockHoldingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(holding: StockHoldingEntity): Long

    @Update
    suspend fun update(holding: StockHoldingEntity)

    @Query("DELETE FROM stock_holdings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM stock_holdings")
    suspend fun deleteAll()
}

@Dao
interface NetWorthSnapshotDao {
    @Query("SELECT * FROM net_worth_snapshots ORDER BY timestampMillis ASC")
    fun observeAll(): Flow<List<NetWorthSnapshotEntity>>

    @Query("SELECT * FROM net_worth_snapshots ORDER BY timestampMillis ASC")
    suspend fun getAllOnce(): List<NetWorthSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: NetWorthSnapshotEntity)

    @Query("DELETE FROM net_worth_snapshots")
    suspend fun deleteAll()
}

@Dao
interface DividendDao {
    @Query("SELECT * FROM dividends ORDER BY payDateMillis ASC")
    fun observeAll(): Flow<List<DividendEntity>>

    @Query("SELECT * FROM dividends ORDER BY payDateMillis ASC")
    suspend fun getAllOnce(): List<DividendEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dividend: DividendEntity): Long

    @Update
    suspend fun update(dividend: DividendEntity)

    @Query("DELETE FROM dividends WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM dividends")
    suspend fun deleteAll()
}

@Dao
interface ManualAssetDao {
    @Query("SELECT * FROM manual_assets ORDER BY assetType ASC, name ASC")
    fun observeAll(): Flow<List<ManualAssetEntity>>

    @Query("SELECT * FROM manual_assets")
    suspend fun getAllOnce(): List<ManualAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(asset: ManualAssetEntity): Long

    @Update
    suspend fun update(asset: ManualAssetEntity)

    @Query("DELETE FROM manual_assets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM manual_assets")
    suspend fun deleteAll()
}

@Dao
interface AuthAuditLogDao {
    @Query("SELECT * FROM auth_audit_logs ORDER BY timestampMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<AuthAuditLogEntity>>

    @Query("SELECT * FROM auth_audit_logs ORDER BY timestampMillis DESC")
    suspend fun getAllOnce(): List<AuthAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuthAuditLogEntity): Long

    @Query("DELETE FROM auth_audit_logs")
    suspend fun deleteAll()
}

