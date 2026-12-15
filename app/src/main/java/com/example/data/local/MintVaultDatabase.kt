package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BudgetCategoryEntity::class,
        ExpenseEntity::class,
        IncomeEntity::class,
        RecurringExpenseEntity::class,
        SavingsGoalEntity::class,
        WealthAccountEntity::class,
        StockHoldingEntity::class,
        NetWorthSnapshotEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class MintVaultDatabase : RoomDatabase() {
    abstract fun budgetCategoryDao(): BudgetCategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun incomeDao(): IncomeDao
    abstract fun recurringExpenseDao(): RecurringExpenseDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun wealthAccountDao(): WealthAccountDao
    abstract fun stockHoldingDao(): StockHoldingDao
    abstract fun netWorthSnapshotDao(): NetWorthSnapshotDao

    companion object {
        @Volatile
        private var INSTANCE: MintVaultDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_expenses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `amountUsd` REAL NOT NULL,
                        `merchantOrNote` TEXT NOT NULL,
                        `frequency` TEXT NOT NULL,
                        `nextDueDateMillis` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `lastProcessedMillis` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `incomes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sourceName` TEXT NOT NULL,
                        `amountUsd` REAL NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `wealth_accounts` ADD COLUMN `monthlyPaymentUsd` REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `wealth_accounts` ADD COLUMN `paymentFrequency` TEXT NOT NULL DEFAULT 'MONTHLY'"
                )
                db.execSQL(
                    "ALTER TABLE `wealth_accounts` ADD COLUMN `nextPaymentDateMillis` INTEGER"
                )
                db.execSQL(
                    "ALTER TABLE `savings_goals` ADD COLUMN `isDebtPayoff` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `savings_goals` ADD COLUMN `linkedDebtId` INTEGER"
                )
                db.execSQL(
                    "ALTER TABLE `savings_goals` ADD COLUMN `paymentAmountUsd` REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `wealth_accounts` ADD COLUMN `currencyCode` TEXT NOT NULL DEFAULT 'USD'"
                )
                db.execSQL(
                    "ALTER TABLE `wealth_accounts` ADD COLUMN `nativeBalance` REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE `wealth_accounts` ADD COLUMN `alreadyPaidUsd` REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE `wealth_accounts` ADD COLUMN `nativeAlreadyPaid` REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE `wealth_accounts` ADD COLUMN `nativeMonthlyPayment` REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "UPDATE `wealth_accounts` SET `nativeBalance` = `balanceUsd`, `nativeMonthlyPayment` = `monthlyPaymentUsd`"
                )
            }
        }

        fun getInstance(context: Context): MintVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MintVaultDatabase::class.java,
                    "mintvault_finance.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
