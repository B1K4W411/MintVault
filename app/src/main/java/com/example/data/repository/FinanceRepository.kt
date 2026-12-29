package com.example.data.repository

import com.example.data.local.AuthAuditLogEntity
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.DividendEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.ManualAssetEntity
import com.example.data.local.MintVaultDatabase
import com.example.data.local.NetWorthSnapshotEntity
import com.example.data.local.RecurringExpenseEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.StockHoldingEntity
import com.example.data.local.WealthAccountEntity
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class FinanceRepository(private val db: MintVaultDatabase) {

    private val budgetCategoryDao = db.budgetCategoryDao()
    private val expenseDao = db.expenseDao()
    private val incomeDao = db.incomeDao()
    private val recurringExpenseDao = db.recurringExpenseDao()
    private val savingsGoalDao = db.savingsGoalDao()
    private val wealthAccountDao = db.wealthAccountDao()
    private val stockHoldingDao = db.stockHoldingDao()
    private val netWorthSnapshotDao = db.netWorthSnapshotDao()
    private val dividendDao = db.dividendDao()
    private val manualAssetDao = db.manualAssetDao()
    private val authAuditLogDao = db.authAuditLogDao()

    val categoriesFlow: Flow<List<BudgetCategoryEntity>> = budgetCategoryDao.observeAll()
    val allExpensesFlow: Flow<List<ExpenseEntity>> = expenseDao.observeAll()
    val recurringExpensesFlow: Flow<List<RecurringExpenseEntity>> = recurringExpenseDao.observeAll()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAll()
    val wealthAccountsFlow: Flow<List<WealthAccountEntity>> = wealthAccountDao.observeAll()
    val stockHoldingsFlow: Flow<List<StockHoldingEntity>> = stockHoldingDao.observeAll()
    val netWorthSnapshotsFlow: Flow<List<NetWorthSnapshotEntity>> = netWorthSnapshotDao.observeAll()
    val dividendsFlow: Flow<List<DividendEntity>> = dividendDao.observeAll()
    val manualAssetsFlow: Flow<List<ManualAssetEntity>> = manualAssetDao.observeAll()
    val authAuditLogsFlow: Flow<List<AuthAuditLogEntity>> = authAuditLogDao.observeRecent()

    fun observeCurrentMonthExpenses(): Flow<List<ExpenseEntity>> {
        val (start, end) = DateUtils.currentMonthBoundsMillis()
        return expenseDao.observeBetween(start, end)
    }

    fun observeCurrentMonthIncomes(): Flow<List<IncomeEntity>> {
        val (start, end) = DateUtils.currentMonthBoundsMillis()
        return incomeDao.observeBetween(start, end)
    }

    suspend fun upsertBudgetCategory(category: BudgetCategoryEntity): Long {
        return if (category.id == 0L) {
            budgetCategoryDao.insert(category)
        } else {
            budgetCategoryDao.update(category)
            category.id
        }
    }

    suspend fun deleteBudgetCategory(categoryId: Long) {
        expenseDao.deleteByCategoryId(categoryId)
        recurringExpenseDao.deleteByCategoryId(categoryId)
        budgetCategoryDao.deleteById(categoryId)
    }

    data class ExpenseInsertResult(
        val expenseId: Long,
        val expense: ExpenseEntity,
        val category: BudgetCategoryEntity?,
        val previousSpentUsd: Double,
        val newSpentUsd: Double,
        val isRecurring: Boolean = false
    )

    suspend fun addExpense(
        expense: ExpenseEntity,
        isRecurring: Boolean = false
    ): ExpenseInsertResult {
        val (start, end) = DateUtils.currentMonthBoundsMillis()
        val prevSpent = expenseDao.sumForCategoryBetween(expense.categoryId, start, end)
        val id = expenseDao.insert(expense)
        val newSpent = expenseDao.sumForCategoryBetween(expense.categoryId, start, end)
        val category = budgetCategoryDao.getById(expense.categoryId)
        return ExpenseInsertResult(
            expenseId = id,
            expense = expense.copy(id = id),
            category = category,
            previousSpentUsd = prevSpent,
            newSpentUsd = newSpent,
            isRecurring = isRecurring
        )
    }

    suspend fun deleteExpense(expenseId: Long) {
        expenseDao.deleteById(expenseId)
    }

    suspend fun upsertIncome(income: IncomeEntity): Long {
        return if (income.id == 0L) {
            incomeDao.insert(income)
        } else {
            incomeDao.update(income)
            income.id
        }
    }

    suspend fun deleteIncome(incomeId: Long) {
        incomeDao.deleteById(incomeId)
    }

    suspend fun upsertRecurringExpense(item: RecurringExpenseEntity): Long {
        return if (item.id == 0L) {
            recurringExpenseDao.insert(item)
        } else {
            recurringExpenseDao.update(item)
            item.id
        }
    }

    suspend fun setRecurringExpenseActive(item: RecurringExpenseEntity, active: Boolean) {
        recurringExpenseDao.update(item.copy(isActive = active))
    }

    suspend fun deleteRecurringExpense(id: Long) {
        recurringExpenseDao.deleteById(id)
    }

    suspend fun processDueRecurringExpenses(nowMillis: Long = System.currentTimeMillis()): List<ExpenseInsertResult> {
        val activeItems = recurringExpenseDao.getActiveOnce()
        val results = mutableListOf<ExpenseInsertResult>()

        for (item in activeItems) {
            if (item.nextDueDateMillis > nowMillis) continue
            val category = budgetCategoryDao.getById(item.categoryId) ?: continue

            var dueMillis = item.nextDueDateMillis
            var cycles = 0
            while (dueMillis <= nowMillis && cycles < 12) {
                val label = item.merchantOrNote.ifBlank { category.name }
                val insertResult = addExpense(
                    ExpenseEntity(
                        categoryId = item.categoryId,
                        amountUsd = item.amountUsd,
                        merchantOrNote = "$label (Recurring)",
                        timestampMillis = dueMillis
                    ),
                    isRecurring = true
                )
                results.add(insertResult)
                dueMillis = advanceDueDate(dueMillis, item.frequency)
                cycles++
            }

            if (cycles > 0) {
                recurringExpenseDao.update(
                    item.copy(
                        nextDueDateMillis = dueMillis,
                        lastProcessedMillis = nowMillis
                    )
                )
            }
        }
        return results
    }

    private fun advanceDueDate(currentDueMillis: Long, frequency: String): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentDueMillis }
        when (frequency) {
            RecurringExpenseEntity.FREQ_WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            RecurringExpenseEntity.FREQ_BIWEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 2)
            RecurringExpenseEntity.FREQ_YEARLY -> cal.add(Calendar.YEAR, 1)
            else -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun advanceDebtPaymentDate(currentDueMillis: Long?, frequency: String): Long? {
        if (currentDueMillis == null) return null
        val cal = Calendar.getInstance().apply { timeInMillis = currentDueMillis }
        when (frequency) {
            WealthAccountEntity.FREQ_WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            WealthAccountEntity.FREQ_BIWEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 2)
            else -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    suspend fun upsertSavingsGoal(
        goal: SavingsGoalEntity,
        ratesPerUsd: Map<String, Double>
    ) {
        if (goal.id == 0L) {
            savingsGoalDao.insert(goal)
        } else {
            savingsGoalDao.update(goal)
        }
        recomputeTodaySnapshot(ratesPerUsd)
    }

    suspend fun adjustSavingsGoal(
        goal: SavingsGoalEntity,
        deltaUsd: Double,
        ratesPerUsd: Map<String, Double>
    ): SavingsGoalEntity {
        var updatedGoal = goal.copy(
            currentAmountUsd = (goal.currentAmountUsd + deltaUsd).coerceAtLeast(0.0)
        )
        if (goal.isDebtPayoff && goal.linkedDebtId != null && deltaUsd != 0.0) {
            val linkedDebt = wealthAccountDao.getAllOnce().firstOrNull { it.id == goal.linkedDebtId }
            if (linkedDebt != null) {
                val deltaNative = CurrencyUtils.usdToNative(deltaUsd, linkedDebt.currencyCode, ratesPerUsd)
                val newNativeBalance = (linkedDebt.nativeBalance - deltaNative).coerceAtLeast(0.0)
                val appliedDeltaNative = if (deltaNative > 0.0) {
                    (linkedDebt.nativeBalance - newNativeBalance).coerceAtLeast(0.0)
                } else {
                    deltaNative
                }
                val newNativeAlreadyPaid = (linkedDebt.nativeAlreadyPaid + appliedDeltaNative).coerceAtLeast(0.0)
                val newBalUsd = CurrencyUtils.nativeToUsd(newNativeBalance, linkedDebt.currencyCode, ratesPerUsd)
                val newPaidUsd = CurrencyUtils.nativeToUsd(newNativeAlreadyPaid, linkedDebt.currencyCode, ratesPerUsd)
                val nextDate = if (deltaUsd > 0.0) {
                    advanceDebtPaymentDate(linkedDebt.nextPaymentDateMillis, linkedDebt.paymentFrequency)
                } else {
                    linkedDebt.nextPaymentDateMillis
                }
                wealthAccountDao.update(
                    linkedDebt.copy(
                        nativeBalance = newNativeBalance,
                        balanceUsd = newBalUsd,
                        nativeAlreadyPaid = newNativeAlreadyPaid,
                        alreadyPaidUsd = newPaidUsd,
                        nextPaymentDateMillis = nextDate,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                updatedGoal = updatedGoal.copy(
                    currentAmountUsd = newPaidUsd,
                    targetAmountUsd = (newBalUsd + newPaidUsd).coerceAtLeast(0.01)
                )
            }
        }
        savingsGoalDao.update(updatedGoal)
        recomputeTodaySnapshot(ratesPerUsd)
        return updatedGoal
    }

    suspend fun deleteSavingsGoal(goalId: Long, ratesPerUsd: Map<String, Double>) {
        savingsGoalDao.deleteById(goalId)
        recomputeTodaySnapshot(ratesPerUsd)
    }

    suspend fun upsertWealthAccount(
        account: WealthAccountEntity,
        ratesPerUsd: Map<String, Double>,
        alsoTrackInGoals: Boolean = false,
        goalTitlePrefix: String = "Pay off"
    ): Long {
        val balUsd = CurrencyUtils.nativeToUsd(account.nativeBalance, account.currencyCode, ratesPerUsd)
        val paidUsd = CurrencyUtils.nativeToUsd(account.nativeAlreadyPaid, account.currencyCode, ratesPerUsd)
        val payUsd = CurrencyUtils.nativeToUsd(account.nativeMonthlyPayment, account.currencyCode, ratesPerUsd)
        val normalized = account.copy(
            balanceUsd = balUsd.coerceAtLeast(0.0),
            alreadyPaidUsd = paidUsd.coerceAtLeast(0.0),
            monthlyPaymentUsd = payUsd.coerceAtLeast(0.0)
        )

        val savedId = if (normalized.id == 0L) {
            wealthAccountDao.insert(normalized)
        } else {
            wealthAccountDao.update(normalized)
            normalized.id
        }

        if (normalized.accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT) {
            val linkedGoals = savingsGoalDao.getByLinkedDebtId(savedId)
            val totalTargetUsd = (normalized.balanceUsd + normalized.alreadyPaidUsd).coerceAtLeast(0.01)
            if (linkedGoals.isNotEmpty()) {
                linkedGoals.forEach { goal ->
                    savingsGoalDao.update(
                        goal.copy(
                            targetAmountUsd = totalTargetUsd,
                            currentAmountUsd = normalized.alreadyPaidUsd,
                            paymentAmountUsd = if (normalized.monthlyPaymentUsd > 0.0) {
                                normalized.monthlyPaymentUsd
                            } else {
                                goal.paymentAmountUsd
                            }
                        )
                    )
                }
            } else if (alsoTrackInGoals) {
                savingsGoalDao.insert(
                    SavingsGoalEntity(
                        title = "$goalTitlePrefix ${normalized.name}",
                        targetAmountUsd = totalTargetUsd,
                        currentAmountUsd = normalized.alreadyPaidUsd,
                        targetDateMillis = null,
                        accentColorHex = 0xFF2CE59B,
                        iconKey = "housing",
                        isDebtPayoff = true,
                        linkedDebtId = savedId,
                        paymentAmountUsd = normalized.monthlyPaymentUsd
                    )
                )
            }
        }

        recomputeTodaySnapshot(ratesPerUsd)
        return savedId
    }

    suspend fun recordDebtPayment(
        debt: WealthAccountEntity,
        paymentInDebtCurrency: Double,
        logAsExpenseCategoryId: Long?,
        ratesPerUsd: Map<String, Double>
    ): ExpenseInsertResult? {
        val appliedNative = if (debt.nativeBalance > 0.0) {
            paymentInDebtCurrency.coerceAtMost(debt.nativeBalance)
        } else {
            paymentInDebtCurrency
        }
        val newNativeBalance = (debt.nativeBalance - appliedNative).coerceAtLeast(0.0)
        val newNativeAlreadyPaid = (debt.nativeAlreadyPaid + appliedNative).coerceAtLeast(0.0)
        val newBalanceUsd = CurrencyUtils.nativeToUsd(newNativeBalance, debt.currencyCode, ratesPerUsd)
        val newPaidUsd = CurrencyUtils.nativeToUsd(newNativeAlreadyPaid, debt.currencyCode, ratesPerUsd)
        val nextDate = advanceDebtPaymentDate(debt.nextPaymentDateMillis, debt.paymentFrequency)

        val updatedDebt = debt.copy(
            nativeBalance = newNativeBalance,
            balanceUsd = newBalanceUsd,
            nativeAlreadyPaid = newNativeAlreadyPaid,
            alreadyPaidUsd = newPaidUsd,
            nextPaymentDateMillis = nextDate,
            updatedAtMillis = System.currentTimeMillis()
        )
        wealthAccountDao.update(updatedDebt)

        val totalTargetUsd = (newBalanceUsd + newPaidUsd).coerceAtLeast(0.01)
        savingsGoalDao.getByLinkedDebtId(debt.id).forEach { goal ->
            savingsGoalDao.update(
                goal.copy(
                    targetAmountUsd = totalTargetUsd,
                    currentAmountUsd = newPaidUsd
                )
            )
        }

        val expenseResult = if (logAsExpenseCategoryId != null) {
            val paymentUsd = CurrencyUtils.nativeToUsd(paymentInDebtCurrency, debt.currencyCode, ratesPerUsd)
            addExpense(
                ExpenseEntity(
                    categoryId = logAsExpenseCategoryId,
                    amountUsd = paymentUsd,
                    merchantOrNote = debt.name,
                    timestampMillis = System.currentTimeMillis()
                )
            )
        } else null

        recomputeTodaySnapshot(ratesPerUsd)
        return expenseResult
    }

    suspend fun deleteWealthAccount(accountId: Long, ratesPerUsd: Map<String, Double>) {
        savingsGoalDao.unlinkDebtId(accountId)
        wealthAccountDao.deleteById(accountId)
        recomputeTodaySnapshot(ratesPerUsd)
    }

    suspend fun recomputeTodaySnapshot(ratesPerUsd: Map<String, Double>) {
        val accounts = wealthAccountDao.getAllOnce()
        val cashTotal = accounts
            .filter { it.accountType == WealthAccountEntity.TYPE_ASSET_CASH }
            .sumOf { it.effectiveBalanceUsd(ratesPerUsd) }
        val liabilitiesTotal = accounts
            .filter { it.accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT }
            .sumOf { it.effectiveBalanceUsd(ratesPerUsd) }

        val holdings = stockHoldingDao.getAllOnce()
        val portfolioTotal = holdings.sumOf { holding ->
            val unitPrice = if (holding.lastPriceNative > 0.0) holding.lastPriceNative else holding.averageCostBasisNative
            CurrencyUtils.nativeToUsd(unitPrice * holding.shares, holding.nativeCurrency, ratesPerUsd)
        }

        val manualAssets = manualAssetDao.getAllOnce()
        val manualAssetsTotal = manualAssets.sumOf { it.effectiveValuationUsd(ratesPerUsd) }

        val now = System.currentTimeMillis()
        val dateKey = DateUtils.dateKeyForMillis(now)

        val goalsTotal = db.openHelper.readableDatabase
            .query("SELECT COALESCE(SUM(currentAmountUsd), 0.0) FROM savings_goals WHERE isDebtPayoff = 0")
            .use { cursor ->
                if (cursor.moveToFirst()) cursor.getDouble(0) else 0.0
            }

        val netWorth = cashTotal + manualAssetsTotal + goalsTotal + portfolioTotal - liabilitiesTotal
        if (accounts.isNotEmpty() || holdings.isNotEmpty() || manualAssets.isNotEmpty() || goalsTotal > 0.0) {
            netWorthSnapshotDao.upsert(
                NetWorthSnapshotEntity(
                    dateKey = dateKey,
                    timestampMillis = now,
                    cashAssetsUsd = cashTotal + manualAssetsTotal,
                    savingsGoalsUsd = goalsTotal,
                    portfolioValueUsd = portfolioTotal,
                    liabilitiesUsd = liabilitiesTotal,
                    netWorthUsd = netWorth
                )
            )
        }
    }

    suspend fun upsertDividend(dividend: DividendEntity): Long {
        return if (dividend.id == 0L) {
            dividendDao.insert(dividend)
        } else {
            dividendDao.update(dividend)
            dividend.id
        }
    }

    suspend fun toggleDividendReceived(dividend: DividendEntity, received: Boolean) {
        dividendDao.update(dividend.copy(isReceived = received))
    }

    suspend fun deleteDividend(id: Long) {
        dividendDao.deleteById(id)
    }

    suspend fun upsertManualAsset(
        asset: ManualAssetEntity,
        ratesPerUsd: Map<String, Double>
    ): Long {
        val valUsd = CurrencyUtils.nativeToUsd(asset.nativeValuation, asset.currencyCode, ratesPerUsd)
        val normalized = asset.copy(
            valuationUsd = valUsd.coerceAtLeast(0.0),
            updatedAtMillis = System.currentTimeMillis()
        )
        val id = if (normalized.id == 0L) {
            manualAssetDao.insert(normalized)
        } else {
            manualAssetDao.update(normalized)
            normalized.id
        }
        recomputeTodaySnapshot(ratesPerUsd)
        return id
    }

    suspend fun deleteManualAsset(id: Long, ratesPerUsd: Map<String, Double>) {
        manualAssetDao.deleteById(id)
        recomputeTodaySnapshot(ratesPerUsd)
    }

    suspend fun logAuthEvent(eventType: String, details: String) {
        authAuditLogDao.insert(
            AuthAuditLogEntity(
                eventType = eventType,
                timestampMillis = System.currentTimeMillis(),
                details = details
            )
        )
    }

    suspend fun clearAuthAuditLogs() {
        authAuditLogDao.deleteAll()
    }

    suspend fun clearAllLocalData() {
        expenseDao.deleteAll()
        incomeDao.deleteAll()
        recurringExpenseDao.deleteAll()
        budgetCategoryDao.deleteAll()
        savingsGoalDao.deleteAll()
        wealthAccountDao.deleteAll()
        stockHoldingDao.deleteAll()
        dividendDao.deleteAll()
        manualAssetDao.deleteAll()
        netWorthSnapshotDao.deleteAll()
    }
}
