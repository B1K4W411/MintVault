package com.example.data.demo

import androidx.room.withTransaction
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
import com.example.util.DateUtils
import java.util.Calendar

/**
 * Seeds completely fictional demonstration records exclusively into the isolated
 * `mintvault_ghost_demo.db` database. Never touches real user data.
 */
object GhostModeSeeder {

    suspend fun ensureSeeded(ghostDb: MintVaultDatabase) {
        val existing = ghostDb.wealthAccountDao().getAllOnce()
        if (existing.isEmpty()) {
            resetAndSeed(ghostDb)
        }
    }

    suspend fun resetAndSeed(ghostDb: MintVaultDatabase) {
        val now = System.currentTimeMillis()
        ghostDb.withTransaction {
            ghostDb.expenseDao().deleteAll()
            ghostDb.incomeDao().deleteAll()
            ghostDb.recurringExpenseDao().deleteAll()
            ghostDb.budgetCategoryDao().deleteAll()
            ghostDb.savingsGoalDao().deleteAll()
            ghostDb.wealthAccountDao().deleteAll()
            ghostDb.stockHoldingDao().deleteAll()
            ghostDb.dividendDao().deleteAll()
            ghostDb.manualAssetDao().deleteAll()
            ghostDb.netWorthSnapshotDao().deleteAll()

            val housingId = ghostDb.budgetCategoryDao().insert(
                BudgetCategoryEntity(name = "Housing", monthlyLimitUsd = 1850.0, alertThresholdPercent = 90, colorHex = 0xFF4DA6FF, iconKey = "housing")
            )
            val foodId = ghostDb.budgetCategoryDao().insert(
                BudgetCategoryEntity(name = "Groceries & Dining", monthlyLimitUsd = 650.0, alertThresholdPercent = 80, colorHex = 0xFF2CE59B, iconKey = "food")
            )
            val transportId = ghostDb.budgetCategoryDao().insert(
                BudgetCategoryEntity(name = "Transport", monthlyLimitUsd = 320.0, alertThresholdPercent = 80, colorHex = 0xFFF5C451, iconKey = "transport")
            )
            val lifestyleId = ghostDb.budgetCategoryDao().insert(
                BudgetCategoryEntity(name = "Entertainment", monthlyLimitUsd = 280.0, alertThresholdPercent = 75, colorHex = 0xFFFF6B9D, iconKey = "fun")
            )

            // Sample monthly income
            ghostDb.incomeDao().insert(IncomeEntity(sourceName = "Sample Salary", amountUsd = 5400.0, timestampMillis = daysAgo(now, 10)))
            ghostDb.incomeDao().insert(IncomeEntity(sourceName = "Consulting (Demo)", amountUsd = 950.0, timestampMillis = daysAgo(now, 4)))

            // Sample expenses
            ghostDb.expenseDao().insert(ExpenseEntity(categoryId = housingId, amountUsd = 1650.0, merchantOrNote = "Demo Apartment Mortgage", timestampMillis = daysAgo(now, 12)))
            ghostDb.expenseDao().insert(ExpenseEntity(categoryId = foodId, amountUsd = 148.50, merchantOrNote = "Fresh Market", timestampMillis = daysAgo(now, 6)))
            ghostDb.expenseDao().insert(ExpenseEntity(categoryId = foodId, amountUsd = 92.20, merchantOrNote = "Corner Bistro", timestampMillis = daysAgo(now, 2)))
            ghostDb.expenseDao().insert(ExpenseEntity(categoryId = transportId, amountUsd = 115.00, merchantOrNote = "EV Charging & Transit", timestampMillis = daysAgo(now, 5)))
            ghostDb.expenseDao().insert(ExpenseEntity(categoryId = lifestyleId, amountUsd = 64.99, merchantOrNote = "Cinema & Streaming", timestampMillis = daysAgo(now, 3)))

            // Sample recurring bills
            ghostDb.recurringExpenseDao().insert(
                RecurringExpenseEntity(
                    categoryId = lifestyleId,
                    amountUsd = 18.99,
                    merchantOrNote = "Music & Cloud Plan",
                    frequency = RecurringExpenseEntity.FREQ_MONTHLY,
                    nextDueDateMillis = daysAhead(now, 14)
                )
            )
            ghostDb.recurringExpenseDao().insert(
                RecurringExpenseEntity(
                    categoryId = transportId,
                    amountUsd = 89.0,
                    merchantOrNote = "Auto Insurance",
                    frequency = RecurringExpenseEntity.FREQ_MONTHLY,
                    nextDueDateMillis = daysAhead(now, 21)
                )
            )

            // Sample multi-currency accounts & debts
            ghostDb.wealthAccountDao().insert(
                WealthAccountEntity(name = "Main Checking (Demo)", accountType = WealthAccountEntity.TYPE_ASSET_CASH, balanceUsd = 14200.0, currencyCode = "USD", nativeBalance = 14200.0)
            )
            ghostDb.wealthAccountDao().insert(
                WealthAccountEntity(name = "Euro Travel Wallet", accountType = WealthAccountEntity.TYPE_ASSET_CASH, balanceUsd = 3500.0, currencyCode = "EUR", nativeBalance = 3220.0)
            )
            ghostDb.wealthAccountDao().insert(
                WealthAccountEntity(name = "Tokyo Savings (JPY)", accountType = WealthAccountEntity.TYPE_ASSET_CASH, balanceUsd = 1800.0, currencyCode = "JPY", nativeBalance = 273600.0)
            )

            val mortgageId = ghostDb.wealthAccountDao().insert(
                WealthAccountEntity(
                    name = "Home Mortgage (Demo)",
                    accountType = WealthAccountEntity.TYPE_LIABILITY_DEBT,
                    balanceUsd = 218000.0,
                    currencyCode = "USD",
                    nativeBalance = 218000.0,
                    alreadyPaidUsd = 62000.0,
                    nativeAlreadyPaid = 62000.0,
                    monthlyPaymentUsd = 1650.0,
                    nativeMonthlyPayment = 1650.0,
                    paymentFrequency = WealthAccountEntity.FREQ_MONTHLY,
                    nextPaymentDateMillis = daysAhead(now, 18)
                )
            )
            ghostDb.wealthAccountDao().insert(
                WealthAccountEntity(
                    name = "Electric Car Loan",
                    accountType = WealthAccountEntity.TYPE_LIABILITY_DEBT,
                    balanceUsd = 12400.0,
                    currencyCode = "USD",
                    nativeBalance = 12400.0,
                    alreadyPaidUsd = 9600.0,
                    nativeAlreadyPaid = 9600.0,
                    monthlyPaymentUsd = 420.0,
                    nativeMonthlyPayment = 420.0,
                    paymentFrequency = WealthAccountEntity.FREQ_MONTHLY,
                    nextPaymentDateMillis = daysAhead(now, 9)
                )
            )

            // Sample goals
            ghostDb.savingsGoalDao().insert(
                SavingsGoalEntity(
                    title = "Emergency Fund",
                    targetAmountUsd = 25000.0,
                    currentAmountUsd = 18400.0,
                    accentColorHex = 0xFF2CE59B,
                    iconKey = "savings"
                )
            )
            ghostDb.savingsGoalDao().insert(
                SavingsGoalEntity(
                    title = "Pay off Home Mortgage (Demo)",
                    targetAmountUsd = 280000.0,
                    currentAmountUsd = 62000.0,
                    accentColorHex = 0xFF4DA6FF,
                    iconKey = "housing",
                    isDebtPayoff = true,
                    linkedDebtId = mortgageId,
                    paymentAmountUsd = 1650.0
                )
            )

            // Sample fictional portfolio
            ghostDb.stockHoldingDao().insert(
                StockHoldingEntity(
                    symbol = "VOO",
                    companyName = "Vanguard S&P 500 ETF (Demo)",
                    shares = 95.0,
                    averageCostBasisNative = 398.50,
                    nativeCurrency = "USD",
                    lastPriceNative = 486.20,
                    previousCloseNative = 483.40,
                    sparklineClosesCsv = "472,475,474,478,480,479,482,484,483,486.2",
                    lastUpdatedMillis = now
                )
            )
            ghostDb.stockHoldingDao().insert(
                StockHoldingEntity(
                    symbol = "AAPL",
                    companyName = "Apple Inc. (Demo)",
                    shares = 40.0,
                    averageCostBasisNative = 168.00,
                    nativeCurrency = "USD",
                    lastPriceNative = 224.80,
                    previousCloseNative = 222.10,
                    sparklineClosesCsv = "214,216,219,218,220,221,223,222.1,224.8",
                    lastUpdatedMillis = now
                )
            )
            ghostDb.stockHoldingDao().insert(
                StockHoldingEntity(
                    symbol = "SCHD",
                    companyName = "Schwab US Dividend ETF (Demo)",
                    shares = 180.0,
                    averageCostBasisNative = 72.40,
                    nativeCurrency = "USD",
                    lastPriceNative = 81.90,
                    previousCloseNative = 81.50,
                    sparklineClosesCsv = "79.5,80.0,80.4,80.9,81.1,81.3,81.5,81.9",
                    lastUpdatedMillis = now
                )
            )

            // Sample dividends
            ghostDb.dividendDao().insert(
                DividendEntity(symbol = "VOO", amountUsd = 164.50, payDateMillis = daysAgo(now, 15), isReceived = true, notes = "Q4 Distribution (Demo)")
            )
            ghostDb.dividendDao().insert(
                DividendEntity(symbol = "SCHD", amountUsd = 128.40, payDateMillis = daysAhead(now, 22), isReceived = false, notes = "Upcoming Quarterly Payout")
            )
            ghostDb.dividendDao().insert(
                DividendEntity(symbol = "AAPL", amountUsd = 10.00, payDateMillis = daysAhead(now, 45), isReceived = false, notes = "Estimated Dividend")
            )

            // Sample Real Estate, Gold, Silver, Physical Assets
            ghostDb.manualAssetDao().insert(
                ManualAssetEntity(
                    name = "Primary Residence (Demo)",
                    assetType = ManualAssetEntity.TYPE_REAL_ESTATE,
                    valuationUsd = 385000.0,
                    nativeValuation = 385000.0,
                    currencyCode = "USD",
                    quantity = 1.0,
                    unitLabel = "property",
                    purchasePriceUsd = 310000.0
                )
            )
            ghostDb.manualAssetDao().insert(
                ManualAssetEntity(
                    name = "Gold Coins (2 oz)",
                    assetType = ManualAssetEntity.TYPE_GOLD,
                    valuationUsd = 5320.0,
                    nativeValuation = 5320.0,
                    currencyCode = "USD",
                    quantity = 2.0,
                    unitLabel = "oz",
                    purchasePriceUsd = 4100.0
                )
            )
            ghostDb.manualAssetDao().insert(
                ManualAssetEntity(
                    name = "Silver Bars (50 oz)",
                    assetType = ManualAssetEntity.TYPE_SILVER,
                    valuationUsd = 1580.0,
                    nativeValuation = 1580.0,
                    currencyCode = "USD",
                    quantity = 50.0,
                    unitLabel = "oz",
                    purchasePriceUsd = 1250.0
                )
            )

            // Sample 12-month historical net worth curve
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            for (i in 11 downTo 0) {
                val monthCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -i) }
                val ts = monthCal.timeInMillis
                val progress = (11 - i) / 11.0
                val portfolio = 52_000.0 + progress * 17_923.0
                val liabilities = 248_000.0 - progress * 17_600.0
                val cash = 15_500.0 + progress * 4_000.0
                val goals = 12_000.0 + progress * 6_400.0
                val realAssets = 385_000.0 + 6_900.0
                ghostDb.netWorthSnapshotDao().upsert(
                    NetWorthSnapshotEntity(
                        dateKey = DateUtils.dateKeyForMillis(ts),
                        timestampMillis = ts,
                        cashAssetsUsd = cash + realAssets,
                        savingsGoalsUsd = goals,
                        portfolioValueUsd = portfolio,
                        liabilitiesUsd = liabilities,
                        netWorthUsd = cash + realAssets + goals + portfolio - liabilities
                    )
                )
            }
        }
    }

    private fun daysAgo(now: Long, days: Int): Long = now - days * 86_400_000L
    private fun daysAhead(now: Long, days: Int): Long = now + days * 86_400_000L
}
