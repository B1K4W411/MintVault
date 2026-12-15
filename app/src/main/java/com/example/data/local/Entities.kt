package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budget_categories")
data class BudgetCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val monthlyLimitUsd: Double,
    val alertThresholdPercent: Int = 80,
    val colorHex: Long,
    val iconKey: String
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val amountUsd: Double,
    val merchantOrNote: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "incomes")
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceName: String,
    val amountUsd: Double,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "recurring_expenses")
data class RecurringExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val amountUsd: Double,
    val merchantOrNote: String,
    val frequency: String = FREQ_MONTHLY, // WEEKLY, BIWEEKLY, MONTHLY, YEARLY
    val nextDueDateMillis: Long,
    val isActive: Boolean = true,
    val lastProcessedMillis: Long? = null
) {
    companion object {
        const val FREQ_WEEKLY = "WEEKLY"
        const val FREQ_BIWEEKLY = "BIWEEKLY"
        const val FREQ_MONTHLY = "MONTHLY"
        const val FREQ_YEARLY = "YEARLY"
    }
}

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetAmountUsd: Double,
    val currentAmountUsd: Double,
    val targetDateMillis: Long? = null,
    val accentColorHex: Long,
    val iconKey: String,
    val isDebtPayoff: Boolean = false,
    val linkedDebtId: Long? = null,
    val paymentAmountUsd: Double = 0.0
)

@Entity(tableName = "wealth_accounts")
data class WealthAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val accountType: String, // "ASSET_CASH" or "LIABILITY_DEBT"
    val balanceUsd: Double,
    val currencyCode: String = "USD",
    val nativeBalance: Double = balanceUsd,
    val alreadyPaidUsd: Double = 0.0,
    val nativeAlreadyPaid: Double = alreadyPaidUsd,
    val monthlyPaymentUsd: Double = 0.0,
    val nativeMonthlyPayment: Double = monthlyPaymentUsd,
    val paymentFrequency: String = FREQ_MONTHLY, // WEEKLY, BIWEEKLY, MONTHLY
    val nextPaymentDateMillis: Long? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun effectiveBalanceUsd(ratesPerUsd: Map<String, Double>): Double {
        return com.example.util.CurrencyUtils.nativeToUsd(nativeBalance, currencyCode, ratesPerUsd)
    }

    fun effectiveAlreadyPaidUsd(ratesPerUsd: Map<String, Double>): Double {
        return com.example.util.CurrencyUtils.nativeToUsd(nativeAlreadyPaid, currencyCode, ratesPerUsd)
    }

    fun effectiveMonthlyPaymentUsd(ratesPerUsd: Map<String, Double>): Double {
        return com.example.util.CurrencyUtils.nativeToUsd(nativeMonthlyPayment, currencyCode, ratesPerUsd)
    }

    companion object {
        const val TYPE_ASSET_CASH = "ASSET_CASH"
        const val TYPE_LIABILITY_DEBT = "LIABILITY_DEBT"
        const val FREQ_WEEKLY = "WEEKLY"
        const val FREQ_BIWEEKLY = "BIWEEKLY"
        const val FREQ_MONTHLY = "MONTHLY"
    }
}

@Entity(tableName = "stock_holdings")
data class StockHoldingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val companyName: String,
    val shares: Double,
    val averageCostBasisNative: Double,
    val nativeCurrency: String = "USD",
    val lastPriceNative: Double = 0.0,
    val previousCloseNative: Double = 0.0,
    val sparklineClosesCsv: String = "",
    val lastUpdatedMillis: Long = 0L
)

@Entity(tableName = "net_worth_snapshots")
data class NetWorthSnapshotEntity(
    @PrimaryKey val dateKey: String, // YYYY-MM-DD
    val timestampMillis: Long,
    val cashAssetsUsd: Double,
    val savingsGoalsUsd: Double,
    val portfolioValueUsd: Double,
    val liabilitiesUsd: Double,
    val netWorthUsd: Double
)
