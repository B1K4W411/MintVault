package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.demo.GhostModeSeeder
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
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.AutoLockTimeout
import com.example.data.preferences.OverviewWidget
import com.example.data.preferences.SupportedCurrency
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.FinancialRssRepository
import com.example.data.remote.FxHistoryRange
import com.example.data.remote.FxRateService
import com.example.data.remote.YahooFinanceApi
import com.example.data.repository.FinanceRepository
import com.example.data.repository.PortfolioRepository
import com.example.data.repository.TickerSearchResult
import com.example.notifications.BudgetAlertNotifier
import com.example.security.BackupDecryptResult
import com.example.security.DecryptedBackup
import com.example.security.EncryptedBackupManager
import com.example.security.PinVerifyResult
import com.example.security.SecurityPostureChecker
import com.example.security.SecurityPostureReport
import com.example.security.SecurityVaultManager
import com.example.ui.components.FinancialNewsUiState
import com.example.ui.components.FxConverterUiState
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePreset
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.FinancialCalculators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.roundToInt

enum class BudgetAlertStatus {
    SAFE,
    APPROACHING,
    EXCEEDED
}

enum class NetWorthRange(val label: String, val days: Int?) {
    ONE_MONTH("1M", 30),
    THREE_MONTHS("3M", 90),
    SIX_MONTHS("6M", 180),
    ONE_YEAR("1Y", 365),
    ALL("ALL", null)
}

data class CategoryProgressUi(
    val category: BudgetCategoryEntity,
    val spentUsd: Double,
    val progressRatio: Float,
    val percentUsed: Int,
    val remainingUsd: Double,
    val status: BudgetAlertStatus
)

data class BudgetAlertBannerUi(
    val categoryId: Long,
    val categoryName: String,
    val percentUsed: Int,
    val thresholdPercent: Int,
    val spentUsd: Double,
    val limitUsd: Double,
    val isExceeded: Boolean
)

data class HoldingUi(
    val entity: StockHoldingEntity,
    val effectivePriceNative: Double,
    val marketValueNative: Double,
    val marketValueUsd: Double,
    val costBasisUsd: Double,
    val totalGainUsd: Double,
    val totalGainPercent: Double,
    val dayChangeUsd: Double,
    val dayChangePercent: Double,
    val portfolioWeightPercent: Double,
    val sparkline: List<Double>
)

data class DailySpendingPoint(
    val dayLabel: String,
    val amountUsd: Double
)

data class MainFinanceUiState(
    val preferences: UserPreferences = UserPreferences(),
    val categories: List<CategoryProgressUi> = emptyList(),
    val activeAlerts: List<BudgetAlertBannerUi> = emptyList(),
    val currentMonthExpenses: List<ExpenseEntity> = emptyList(),
    val currentMonthIncomes: List<IncomeEntity> = emptyList(),
    val recurringExpenses: List<RecurringExpenseEntity> = emptyList(),
    val dailySpendingTrend: List<DailySpendingPoint> = emptyList(),
    val totalMonthlyBudgetUsd: Double = 0.0,
    val totalMonthlySpentUsd: Double = 0.0,
    val totalMonthlyIncomeUsd: Double = 0.0,
    val monthlyNetCashFlowUsd: Double = 0.0,
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val totalSavingsUsd: Double = 0.0,
    val wealthAccounts: List<WealthAccountEntity> = emptyList(),
    val totalCashAssetsUsd: Double = 0.0,
    val totalLiabilitiesUsd: Double = 0.0,
    val totalMonthlyDebtPaymentUsd: Double = 0.0,
    val holdings: List<HoldingUi> = emptyList(),
    val totalPortfolioValueUsd: Double = 0.0,
    val totalPortfolioCostUsd: Double = 0.0,
    val totalPortfolioDayChangeUsd: Double = 0.0,
    val lastPortfolioSyncMillis: Long = 0L,
    val netWorthUsd: Double = 0.0,
    val netWorthSnapshots: List<NetWorthSnapshotEntity> = emptyList(),
    val selectedRange: NetWorthRange = NetWorthRange.THREE_MONTHS,
    val isRefreshingQuotes: Boolean = false,
    val quoteStatusMessage: String? = null,
    val isVaultLocked: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val canUseBiometrics: Boolean = false,
    val pinLockoutSecondsRemaining: Long = 0L,
    val pinErrorMessage: String? = null,
    val securityPosture: SecurityPostureReport? = null,
    val isGhostMode: Boolean = false,
    val dividends: List<DividendEntity> = emptyList(),
    val totalDividendsReceivedUsd: Double = 0.0,
    val totalDividendsUpcomingUsd: Double = 0.0,
    val manualAssets: List<ManualAssetEntity> = emptyList(),
    val totalManualAssetsUsd: Double = 0.0,
    val savingsRatePercent: Double = 0.0,
    val authAuditLogs: List<AuthAuditLogEntity> = emptyList(),
    val pendingRestoreBackup: DecryptedBackup? = null,
    val isBackupReminderDue: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainFinanceViewModel(application: Application) : AndroidViewModel(application) {

    @Volatile
    private var offlineOnlyKillSwitch: Boolean = false

    private val database = MintVaultDatabase.getInstance(application)
    private val ghostDatabase = MintVaultDatabase.getGhostInstance(application)
    private val prefsRepo = UserPreferencesRepository(application)
    private val realFinanceRepo = FinanceRepository(database)
    private val ghostFinanceRepo = FinanceRepository(ghostDatabase)
    private val yahooApi = YahooFinanceApi.create { offlineOnlyKillSwitch }
    private val rssRepo = FinancialRssRepository { offlineOnlyKillSwitch }
    private val fxRateService = FxRateService(yahooApi) { offlineOnlyKillSwitch }
    private val realPortfolioRepo = PortfolioRepository(database, yahooApi, prefsRepo, realFinanceRepo)
    private val ghostPortfolioRepo = PortfolioRepository(ghostDatabase, yahooApi, prefsRepo, ghostFinanceRepo)
    private val alertNotifier = BudgetAlertNotifier(application)
    private val vaultManager = SecurityVaultManager(application)

    private val _newsState = MutableStateFlow(FinancialNewsUiState())
    val newsState: StateFlow<FinancialNewsUiState> = _newsState.asStateFlow()

    private val _fxConverterState = MutableStateFlow(FxConverterUiState())
    val fxConverterState: StateFlow<FxConverterUiState> = _fxConverterState.asStateFlow()

    private var newsFetchJob: Job? = null
    private var fxFetchJob: Job? = null
    private var fxHistoricalJob: Job? = null

    private val isGhostModeFlow = MutableStateFlow(false)
    private val pendingRestoreFlow = MutableStateFlow<DecryptedBackup?>(null)

    private fun activeDb(): MintVaultDatabase = if (isGhostModeFlow.value) ghostDatabase else database
    private fun activeFinanceRepo(): FinanceRepository = if (isGhostModeFlow.value) ghostFinanceRepo else realFinanceRepo
    private fun activePortfolioRepo(): PortfolioRepository = if (isGhostModeFlow.value) ghostPortfolioRepo else realPortfolioRepo

    private val selectedRangeFlow = MutableStateFlow(NetWorthRange.THREE_MONTHS)
    private val isRefreshingFlow = MutableStateFlow(false)
    private val quoteStatusFlow = MutableStateFlow<String?>(null)
    private val isSessionUnlockedFlow = MutableStateFlow(!vaultManager.isAppLockActiveMirror())
    private val pinErrorFlow = MutableStateFlow<String?>(null)
    private val pinLockoutSecondsFlow = MutableStateFlow(vaultManager.remainingLockoutSeconds())
    private val securityPostureFlow = MutableStateFlow<SecurityPostureReport?>(null)

    private var lockoutCountdownJob: Job? = null
    private var backgroundTimestampMillis: Long = 0L

    private val _searchResults = MutableStateFlow<List<TickerSearchResult>>(emptyList())
    val searchResults: StateFlow<List<TickerSearchResult>> = _searchResults.asStateFlow()

    private val _isSearchingTickers = MutableStateFlow(false)
    val isSearchingTickers: StateFlow<Boolean> = _isSearchingTickers.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiMessages = _uiMessages.asSharedFlow()

    private var searchJob: Job? = null

    private val rawDataFlow = isGhostModeFlow.flatMapLatest { ghost ->
        val repo = if (ghost) ghostFinanceRepo else realFinanceRepo
        combine(
            prefsRepo.preferencesFlow,
            repo.categoriesFlow,
            repo.observeCurrentMonthExpenses(),
            repo.savingsGoalsFlow,
            repo.wealthAccountsFlow
        ) { prefs, categories, expenses, goals, accounts ->
            offlineOnlyKillSwitch = prefs.offlineOnlyMode
            RawFinanceBundle(prefs, categories, expenses, goals, accounts)
        }
    }

    private val portfolioAndHistoryFlow = isGhostModeFlow.flatMapLatest { ghost ->
        val repo = if (ghost) ghostFinanceRepo else realFinanceRepo
        combine(
            repo.stockHoldingsFlow,
            repo.netWorthSnapshotsFlow,
            repo.recurringExpensesFlow,
            repo.observeCurrentMonthIncomes(),
            selectedRangeFlow,
            isRefreshingFlow,
            quoteStatusFlow
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            PortfolioAndHistoryBundle(
                holdings = values[0] as List<StockHoldingEntity>,
                snapshots = values[1] as List<NetWorthSnapshotEntity>,
                recurringExpenses = values[2] as List<RecurringExpenseEntity>,
                incomes = values[3] as List<IncomeEntity>,
                range = values[4] as NetWorthRange,
                isRefreshing = values[5] as Boolean,
                quoteStatusMessage = values[6] as String?
            )
        }
    }

    private val extraAssetsFlow = isGhostModeFlow.flatMapLatest { ghost ->
        val repo = if (ghost) ghostFinanceRepo else realFinanceRepo
        combine(
            repo.dividendsFlow,
            repo.manualAssetsFlow,
            realFinanceRepo.authAuditLogsFlow,
            pendingRestoreFlow,
            isGhostModeFlow
        ) { dividends, manualAssets, auditLogs, pendingRestore, inGhost ->
            ExtraAssetsBundle(
                dividends = dividends,
                manualAssets = manualAssets,
                authAuditLogs = auditLogs,
                pendingRestore = pendingRestore,
                isGhostMode = inGhost
            )
        }
    }

    private val securityStateFlow = combine(
        isSessionUnlockedFlow,
        pinErrorFlow,
        pinLockoutSecondsFlow,
        securityPostureFlow
    ) { unlocked, pinError, lockoutSec, posture ->
        SecurityUiBundle(
            isSessionUnlocked = unlocked,
            pinErrorMessage = pinError,
            pinLockoutSecondsRemaining = lockoutSec,
            securityPosture = posture
        )
    }

    val uiState: StateFlow<MainFinanceUiState> = combine(
        rawDataFlow,
        portfolioAndHistoryFlow,
        securityStateFlow,
        extraAssetsFlow
    ) { raw, portfolio, security, extra ->
        buildUiState(raw, portfolio, security, extra)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainFinanceUiState(
            isVaultLocked = vaultManager.isAppLockActiveMirror(),
            hasPinConfigured = vaultManager.hasPinConfigured(),
            canUseBiometrics = vaultManager.isBiometricOrCredentialAvailable(),
            pinLockoutSecondsRemaining = vaultManager.remainingLockoutSeconds()
        )
    )

    init {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            offlineOnlyKillSwitch = prefs.offlineOnlyMode
            if (prefs.autoHideBalancesOnStartup && !prefs.privacyMaskEnabled) {
                prefsRepo.setPrivacyMaskEnabled(true)
            }
            processDueRecurringCosts()
            if (prefs.autoStockUpdatesEnabled && !prefs.offlineOnlyMode) {
                refreshPortfolioQuotes(silentIfEmpty = true)
            }
            refreshSecurityPosture()
        }
        if (vaultManager.remainingLockoutSeconds() > 0L) {
            startLockoutCountdown()
        }
    }

    private fun buildUiState(
        raw: RawFinanceBundle,
        portfolio: PortfolioAndHistoryBundle,
        security: SecurityUiBundle,
        extra: ExtraAssetsBundle
    ): MainFinanceUiState {
        val rates = raw.prefs.fxRatesPerUsd
        val spentByCategory = raw.expenses.groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amountUsd } }

        val categoryProgress = raw.categories.map { category ->
            val spent = spentByCategory[category.id] ?: 0.0
            val ratio = if (category.monthlyLimitUsd > 0.0) {
                (spent / category.monthlyLimitUsd).toFloat()
            } else 0f
            val percentUsed = (ratio * 100f).roundToInt()
            val status = when {
                percentUsed >= 100 -> BudgetAlertStatus.EXCEEDED
                percentUsed >= category.alertThresholdPercent -> BudgetAlertStatus.APPROACHING
                else -> BudgetAlertStatus.SAFE
            }
            CategoryProgressUi(
                category = category,
                spentUsd = spent,
                progressRatio = ratio.coerceAtLeast(0f),
                percentUsed = percentUsed,
                remainingUsd = category.monthlyLimitUsd - spent,
                status = status
            )
        }.sortedByDescending { it.progressRatio }

        val activeAlerts = categoryProgress
            .filter { it.status != BudgetAlertStatus.SAFE }
            .map {
                BudgetAlertBannerUi(
                    categoryId = it.category.id,
                    categoryName = it.category.name,
                    percentUsed = it.percentUsed,
                    thresholdPercent = it.category.alertThresholdPercent,
                    spentUsd = it.spentUsd,
                    limitUsd = it.category.monthlyLimitUsd,
                    isExceeded = it.status == BudgetAlertStatus.EXCEEDED
                )
            }

        val totalBudgetUsd = raw.categories.sumOf { it.monthlyLimitUsd }
        val totalSpentUsd = raw.expenses.sumOf { it.amountUsd }
        val totalIncomeUsd = portfolio.incomes.sumOf { it.amountUsd }
        val netCashFlowUsd = totalIncomeUsd - totalSpentUsd

        val cal = Calendar.getInstance()
        val spentByDay = raw.expenses.groupBy { expense ->
            cal.timeInMillis = expense.timestampMillis
            cal.get(Calendar.DAY_OF_MONTH)
        }.mapValues { (_, list) -> list.sumOf { it.amountUsd } }

        val todayDay = DateUtils.currentDayOfMonth()
        val startDay = (todayDay - 6).coerceAtLeast(1)
        val dailyTrend = (startDay..todayDay).map { day ->
            DailySpendingPoint(
                dayLabel = day.toString(),
                amountUsd = spentByDay[day] ?: 0.0
            )
        }

        val rawHoldingMetrics = portfolio.holdings.map { entity ->
            val effectivePrice = if (entity.lastPriceNative > 0.0) entity.lastPriceNative else entity.averageCostBasisNative
            val prevClose = if (entity.previousCloseNative > 0.0) entity.previousCloseNative else effectivePrice
            val marketValueNative = effectivePrice * entity.shares
            val marketValueUsd = CurrencyUtils.nativeToUsd(marketValueNative, entity.nativeCurrency, rates)
            val costUsd = CurrencyUtils.nativeToUsd(entity.averageCostBasisNative * entity.shares, entity.nativeCurrency, rates)
            val prevValueUsd = CurrencyUtils.nativeToUsd(prevClose * entity.shares, entity.nativeCurrency, rates)
            val dayChangeUsd = marketValueUsd - prevValueUsd
            val dayChangePct = if (prevValueUsd > 0.0) (dayChangeUsd / prevValueUsd) * 100.0 else 0.0
            val totalGainUsd = marketValueUsd - costUsd
            val totalGainPct = if (costUsd > 0.0) (totalGainUsd / costUsd) * 100.0 else 0.0
            val sparkline = entity.sparklineClosesCsv
                .split(",")
                .mapNotNull { it.toDoubleOrNull() }
            HoldingUi(
                entity = entity,
                effectivePriceNative = effectivePrice,
                marketValueNative = marketValueNative,
                marketValueUsd = marketValueUsd,
                costBasisUsd = costUsd,
                totalGainUsd = totalGainUsd,
                totalGainPercent = totalGainPct,
                dayChangeUsd = dayChangeUsd,
                dayChangePercent = dayChangePct,
                portfolioWeightPercent = 0.0,
                sparkline = sparkline
            )
        }

        val totalPortfolioUsd = rawHoldingMetrics.sumOf { it.marketValueUsd }
        val holdingUis = rawHoldingMetrics.map { item ->
            val weight = if (totalPortfolioUsd > 0.0) (item.marketValueUsd / totalPortfolioUsd) * 100.0 else 0.0
            item.copy(portfolioWeightPercent = weight)
        }.sortedByDescending { it.marketValueUsd }

        val totalPortfolioCostUsd = holdingUis.sumOf { it.costBasisUsd }
        val totalPortfolioDayChangeUsd = holdingUis.sumOf { it.dayChangeUsd }
        val lastSync = portfolio.holdings.maxOfOrNull { it.lastUpdatedMillis } ?: 0L

        val cashAssetsUsd = raw.accounts
            .filter { it.accountType == WealthAccountEntity.TYPE_ASSET_CASH }
            .sumOf { it.effectiveBalanceUsd(rates) }
        val liabilitiesUsd = raw.accounts
            .filter { it.accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT }
            .sumOf { it.effectiveBalanceUsd(rates) }
        val monthlyDebtPaymentUsd = raw.accounts
            .filter { it.accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT }
            .sumOf { acct ->
                val paymentUsd = acct.effectiveMonthlyPaymentUsd(rates)
                when (acct.paymentFrequency) {
                    WealthAccountEntity.FREQ_WEEKLY -> paymentUsd * (52.0 / 12.0)
                    WealthAccountEntity.FREQ_BIWEEKLY -> paymentUsd * (26.0 / 12.0)
                    else -> paymentUsd
                }
            }
        val savingsTotalUsd = raw.goals
            .filter { !it.isDebtPayoff }
            .sumOf { it.currentAmountUsd }
        val manualAssetsTotalUsd = extra.manualAssets.sumOf { it.effectiveValuationUsd(rates) }
        val netWorthUsd = cashAssetsUsd + manualAssetsTotalUsd + savingsTotalUsd + totalPortfolioUsd - liabilitiesUsd

        val dividendsReceivedUsd = extra.dividends.filter { it.isReceived }.sumOf { it.amountUsd }
        val dividendsUpcomingUsd = extra.dividends.filter { !it.isReceived }.sumOf { it.amountUsd }
        val savingsRatePct = FinancialCalculators.savingsRatePercent(totalIncomeUsd, totalSpentUsd)
        val reminderDue = raw.prefs.monthlyBackupReminderEnabled && !extra.isGhostMode &&
            (raw.prefs.lastBackupTimestampMillis == 0L ||
                (System.currentTimeMillis() - raw.prefs.lastBackupTimestampMillis) > 30L * 86_400_000L)

        val filteredSnapshots = filterSnapshotsByRange(portfolio.snapshots, portfolio.range)

        val hasPin = vaultManager.hasPinConfigured()
        val lockRequired = raw.prefs.appLockEnabled && hasPin && !extra.isGhostMode
        val isLocked = lockRequired && !security.isSessionUnlocked

        return MainFinanceUiState(
            preferences = raw.prefs,
            categories = categoryProgress,
            activeAlerts = activeAlerts,
            currentMonthExpenses = raw.expenses,
            currentMonthIncomes = portfolio.incomes,
            recurringExpenses = portfolio.recurringExpenses,
            dailySpendingTrend = dailyTrend,
            totalMonthlyBudgetUsd = totalBudgetUsd,
            totalMonthlySpentUsd = totalSpentUsd,
            totalMonthlyIncomeUsd = totalIncomeUsd,
            monthlyNetCashFlowUsd = netCashFlowUsd,
            savingsGoals = raw.goals,
            totalSavingsUsd = savingsTotalUsd,
            wealthAccounts = raw.accounts,
            totalCashAssetsUsd = cashAssetsUsd,
            totalLiabilitiesUsd = liabilitiesUsd,
            totalMonthlyDebtPaymentUsd = monthlyDebtPaymentUsd,
            holdings = holdingUis,
            totalPortfolioValueUsd = totalPortfolioUsd,
            totalPortfolioCostUsd = totalPortfolioCostUsd,
            totalPortfolioDayChangeUsd = totalPortfolioDayChangeUsd,
            lastPortfolioSyncMillis = lastSync,
            netWorthUsd = netWorthUsd,
            netWorthSnapshots = filteredSnapshots,
            selectedRange = portfolio.range,
            isRefreshingQuotes = portfolio.isRefreshing,
            quoteStatusMessage = portfolio.quoteStatusMessage,
            isVaultLocked = isLocked,
            hasPinConfigured = hasPin,
            canUseBiometrics = vaultManager.isBiometricOrCredentialAvailable(),
            pinLockoutSecondsRemaining = security.pinLockoutSecondsRemaining,
            pinErrorMessage = security.pinErrorMessage,
            securityPosture = security.securityPosture,
            isGhostMode = extra.isGhostMode,
            dividends = extra.dividends,
            totalDividendsReceivedUsd = dividendsReceivedUsd,
            totalDividendsUpcomingUsd = dividendsUpcomingUsd,
            manualAssets = extra.manualAssets,
            totalManualAssetsUsd = manualAssetsTotalUsd,
            savingsRatePercent = savingsRatePct,
            authAuditLogs = extra.authAuditLogs,
            pendingRestoreBackup = extra.pendingRestore,
            isBackupReminderDue = reminderDue
        )
    }

    private fun filterSnapshotsByRange(
        snapshots: List<NetWorthSnapshotEntity>,
        range: NetWorthRange
    ): List<NetWorthSnapshotEntity> {
        val days = range.days ?: return snapshots
        val cutoff = System.currentTimeMillis() - days * 86_400_000L
        val filtered = snapshots.filter { it.timestampMillis >= cutoff }
        return filtered.ifEmpty { snapshots }
    }

    fun selectNetWorthRange(range: NetWorthRange) {
        selectedRangeFlow.value = range
    }

    fun saveBudgetCategory(
        existingId: Long = 0L,
        name: String,
        monthlyLimitDisplay: Double,
        alertThresholdPercent: Int,
        colorHex: Long,
        iconKey: String
    ) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val limitUsd = CurrencyUtils.toUsd(monthlyLimitDisplay, prefs.displayCurrency, prefs.fxRatesPerUsd)
            activeFinanceRepo().upsertBudgetCategory(
                BudgetCategoryEntity(
                    id = existingId,
                    name = name.trim(),
                    monthlyLimitUsd = limitUsd,
                    alertThresholdPercent = alertThresholdPercent.coerceIn(50, 100),
                    colorHex = colorHex,
                    iconKey = iconKey
                )
            )
            _uiMessages.tryEmit(if (existingId == 0L) "Budget category added" else "Budget category updated")
        }
    }

    fun deleteBudgetCategory(categoryId: Long) {
        viewModelScope.launch {
            activeFinanceRepo().deleteBudgetCategory(categoryId)
            _uiMessages.tryEmit("Category removed")
        }
    }

    fun logExpense(
        categoryId: Long,
        amountDisplay: Double,
        merchantOrNote: String,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val amountUsd = CurrencyUtils.toUsd(amountDisplay, prefs.displayCurrency, prefs.fxRatesPerUsd)
            val result = activeFinanceRepo().addExpense(
                ExpenseEntity(
                    categoryId = categoryId,
                    amountUsd = amountUsd,
                    merchantOrNote = merchantOrNote.trim(),
                    timestampMillis = timestampMillis
                )
            )
            handleExpenseInserted(result, prefs, emitSnackbar = true)
        }
    }

    fun processDueRecurringCosts() {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val inserted = activeFinanceRepo().processDueRecurringExpenses()
            if (inserted.isNotEmpty()) {
                inserted.forEach { result ->
                    handleExpenseInserted(result, prefs, emitSnackbar = false)
                }
                _uiMessages.tryEmit(
                    "Auto-logged ${inserted.size} recurring cost${if (inserted.size == 1) "" else "s"}"
                )
            }
        }
    }

    private fun localizedCtx(language: AppLanguage): Context {
        return language.createLocalizedContext(getApplication())
    }

    private fun handleExpenseInserted(
        result: FinanceRepository.ExpenseInsertResult,
        prefs: UserPreferences,
        emitSnackbar: Boolean
    ) {
        val locCtx = localizedCtx(prefs.language)
        val locale = prefs.language.resolveLocale()
        val category = result.category
        val amountFormatted = CurrencyUtils.formatUsdAsDisplay(
            result.expense.amountUsd, prefs.displayCurrency, prefs.fxRatesPerUsd, locale = locale
        )

        if (prefs.expenseNotificationsEnabled && category != null) {
            val remainingUsd = category.monthlyLimitUsd - result.newSpentUsd
            val remainingFormatted = if (category.monthlyLimitUsd > 0.0) {
                CurrencyUtils.formatUsdAsDisplay(remainingUsd, prefs.displayCurrency, prefs.fxRatesPerUsd, locale = locale)
            } else null
            alertNotifier.notifyExpenseAdded(
                expenseId = result.expenseId,
                categoryName = category.name,
                merchantOrNote = result.expense.merchantOrNote,
                amountFormatted = amountFormatted,
                remainingFormatted = remainingFormatted,
                isRecurring = result.isRecurring,
                language = prefs.language,
                privateMode = prefs.privateNotificationsEnabled
            )
        }

        if (category != null && category.monthlyLimitUsd > 0.0) {
            val prevPct = ((result.previousSpentUsd / category.monthlyLimitUsd) * 100.0).roundToInt()
            val newPct = ((result.newSpentUsd / category.monthlyLimitUsd) * 100.0).roundToInt()
            val crossedThreshold = prevPct < category.alertThresholdPercent && newPct >= category.alertThresholdPercent
            val crossedLimit = prevPct < 100 && newPct >= 100

            if (crossedLimit || crossedThreshold) {
                val spentFormatted = CurrencyUtils.formatUsdAsDisplay(
                    result.newSpentUsd, prefs.displayCurrency, prefs.fxRatesPerUsd, locale = locale
                )
                val limitFormatted = CurrencyUtils.formatUsdAsDisplay(
                    category.monthlyLimitUsd, prefs.displayCurrency, prefs.fxRatesPerUsd, locale = locale
                )
                if (prefs.notificationsEnabled) {
                    alertNotifier.notifyThresholdCrossed(
                        categoryId = category.id,
                        categoryName = category.name,
                        percentUsed = newPct,
                        thresholdPercent = category.alertThresholdPercent,
                        spentFormatted = spentFormatted,
                        limitFormatted = limitFormatted,
                        language = prefs.language,
                        privateMode = prefs.privateNotificationsEnabled
                    )
                }
                if (emitSnackbar) {
                    val alertText = if (newPct >= 100) {
                        locCtx.getString(R.string.notif_budget_exceeded, category.name, newPct)
                    } else {
                        locCtx.getString(R.string.notif_budget_threshold, category.name, newPct, category.alertThresholdPercent)
                    }
                    _uiMessages.tryEmit(alertText)
                }
                return
            }
        }

        if (emitSnackbar) {
            _uiMessages.tryEmit(locCtx.getString(R.string.notif_expense_added, amountFormatted))
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            activeFinanceRepo().deleteExpense(expenseId)
        }
    }

    fun saveIncome(
        existingId: Long = 0L,
        sourceName: String,
        amountDisplay: Double,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val amountUsd = CurrencyUtils.toUsd(amountDisplay, prefs.displayCurrency, prefs.fxRatesPerUsd)
            activeFinanceRepo().upsertIncome(
                IncomeEntity(
                    id = existingId,
                    sourceName = sourceName.trim(),
                    amountUsd = amountUsd,
                    timestampMillis = timestampMillis
                )
            )
            val locale = prefs.language.resolveLocale()
            val formatted = CurrencyUtils.formatUsdAsDisplay(amountUsd, prefs.displayCurrency, prefs.fxRatesPerUsd, locale = locale)
            _uiMessages.tryEmit(localizedCtx(prefs.language).getString(R.string.income_added_msg, formatted))
        }
    }

    fun deleteIncome(incomeId: Long) {
        viewModelScope.launch {
            activeFinanceRepo().deleteIncome(incomeId)
        }
    }

    fun saveRecurringExpense(
        existingId: Long = 0L,
        categoryId: Long,
        amountDisplay: Double,
        merchantOrNote: String,
        frequency: String,
        nextDueDateMillis: Long,
        isActive: Boolean = true
    ) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val amountUsd = CurrencyUtils.toUsd(amountDisplay, prefs.displayCurrency, prefs.fxRatesPerUsd)
            activeFinanceRepo().upsertRecurringExpense(
                RecurringExpenseEntity(
                    id = existingId,
                    categoryId = categoryId,
                    amountUsd = amountUsd,
                    merchantOrNote = merchantOrNote.trim(),
                    frequency = frequency,
                    nextDueDateMillis = nextDueDateMillis,
                    isActive = isActive
                )
            )
            // Immediately process if start/nextDueDate is today or in the past
            val inserted = activeFinanceRepo().processDueRecurringExpenses()
            inserted.forEach { handleExpenseInserted(it, prefs, emitSnackbar = false) }
            val msg = if (inserted.isNotEmpty()) {
                "Recurring cost saved & logged today"
            } else {
                if (existingId == 0L) "Recurring cost scheduled" else "Recurring cost updated"
            }
            _uiMessages.tryEmit(msg)
        }
    }

    fun toggleRecurringExpenseActive(item: RecurringExpenseEntity, active: Boolean) {
        viewModelScope.launch {
            activeFinanceRepo().setRecurringExpenseActive(item, active)
            if (active) {
                val prefs = prefsRepo.preferencesFlow.first()
                val inserted = activeFinanceRepo().processDueRecurringExpenses()
                inserted.forEach { handleExpenseInserted(it, prefs, emitSnackbar = false) }
            }
        }
    }

    fun deleteRecurringExpense(id: Long) {
        viewModelScope.launch {
            activeFinanceRepo().deleteRecurringExpense(id)
            _uiMessages.tryEmit("Recurring cost removed")
        }
    }

    fun saveSavingsGoal(
        existingId: Long = 0L,
        title: String,
        targetAmountDisplay: Double,
        currentAmountDisplay: Double,
        targetDateMillis: Long?,
        accentColorHex: Long,
        iconKey: String,
        isDebtPayoff: Boolean = false,
        linkedDebtId: Long? = null,
        paymentAmountDisplay: Double = 0.0
    ) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val targetUsd = CurrencyUtils.toUsd(targetAmountDisplay, prefs.displayCurrency, prefs.fxRatesPerUsd)
            val currentUsd = CurrencyUtils.toUsd(currentAmountDisplay, prefs.displayCurrency, prefs.fxRatesPerUsd)
            val paymentUsd = CurrencyUtils.toUsd(paymentAmountDisplay.coerceAtLeast(0.0), prefs.displayCurrency, prefs.fxRatesPerUsd)
            activeFinanceRepo().upsertSavingsGoal(
                SavingsGoalEntity(
                    id = existingId,
                    title = title.trim(),
                    targetAmountUsd = targetUsd,
                    currentAmountUsd = currentUsd,
                    targetDateMillis = targetDateMillis,
                    accentColorHex = accentColorHex,
                    iconKey = iconKey,
                    isDebtPayoff = isDebtPayoff,
                    linkedDebtId = linkedDebtId,
                    paymentAmountUsd = paymentUsd
                ),
                prefs.fxRatesPerUsd
            )
            _uiMessages.tryEmit(if (existingId == 0L) "Savings goal created" else "Savings goal updated")
        }
    }

    fun contributeToGoal(goal: SavingsGoalEntity, deltaDisplay: Double) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val deltaUsd = CurrencyUtils.toUsd(deltaDisplay, prefs.displayCurrency, prefs.fxRatesPerUsd)
            val updated = activeFinanceRepo().adjustSavingsGoal(goal, deltaUsd, prefs.fxRatesPerUsd)
            if (updated.currentAmountUsd >= updated.targetAmountUsd && goal.currentAmountUsd < goal.targetAmountUsd) {
                _uiMessages.tryEmit("Goal reached: ${updated.title}!")
            } else {
                _uiMessages.tryEmit(if (deltaDisplay >= 0) "Contribution added" else "Funds withdrawn")
            }
        }
    }

    fun deleteSavingsGoal(goalId: Long) {
        viewModelScope.launch {
            activeFinanceRepo().deleteSavingsGoal(goalId, uiState.value.preferences.fxRatesPerUsd)
        }
    }

    fun saveWealthAccount(
        existingId: Long = 0L,
        name: String,
        accountType: String,
        balanceInAccountCurrency: Double,
        currencyCode: String = uiState.value.preferences.displayCurrency.code,
        alreadyPaidInAccountCurrency: Double = 0.0,
        monthlyPaymentInAccountCurrency: Double = 0.0,
        paymentFrequency: String = WealthAccountEntity.FREQ_MONTHLY,
        nextPaymentDateMillis: Long? = null,
        alsoTrackInGoals: Boolean = false
    ) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val normalizedCode = currencyCode.uppercase()
            val safeBalance = balanceInAccountCurrency.coerceAtLeast(0.0)
            val safePaid = if (accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT) {
                alreadyPaidInAccountCurrency.coerceAtLeast(0.0)
            } else 0.0
            val safePayment = if (accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT) {
                monthlyPaymentInAccountCurrency.coerceAtLeast(0.0)
            } else 0.0

            val balanceUsd = CurrencyUtils.nativeToUsd(safeBalance, normalizedCode, prefs.fxRatesPerUsd)
            val paidUsd = CurrencyUtils.nativeToUsd(safePaid, normalizedCode, prefs.fxRatesPerUsd)
            val paymentUsd = CurrencyUtils.nativeToUsd(safePayment, normalizedCode, prefs.fxRatesPerUsd)
            val prefix = localizedCtx(prefs.language).getString(R.string.payoff_goal_prefix)

            activeFinanceRepo().upsertWealthAccount(
                WealthAccountEntity(
                    id = existingId,
                    name = name.trim(),
                    accountType = accountType,
                    balanceUsd = balanceUsd,
                    currencyCode = normalizedCode,
                    nativeBalance = safeBalance,
                    alreadyPaidUsd = paidUsd,
                    nativeAlreadyPaid = safePaid,
                    monthlyPaymentUsd = paymentUsd,
                    nativeMonthlyPayment = safePayment,
                    paymentFrequency = if (accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT) paymentFrequency else WealthAccountEntity.FREQ_MONTHLY,
                    nextPaymentDateMillis = if (accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT) nextPaymentDateMillis else null,
                    updatedAtMillis = System.currentTimeMillis()
                ),
                ratesPerUsd = prefs.fxRatesPerUsd,
                alsoTrackInGoals = alsoTrackInGoals && accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT,
                goalTitlePrefix = prefix
            )
            _uiMessages.tryEmit(
                if (alsoTrackInGoals && accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT) {
                    localizedCtx(prefs.language).getString(R.string.debt_saved_and_goal_synced)
                } else {
                    localizedCtx(prefs.language).getString(R.string.account_balance_saved)
                }
            )
        }
    }

    fun recordDebtPayment(
        debt: WealthAccountEntity,
        paymentInDebtCurrency: Double,
        logAsExpenseCategoryId: Long? = null
    ) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val cleanPayment = paymentInDebtCurrency.coerceAtLeast(0.0)
            if (cleanPayment <= 0.0) return@launch

            val expenseResult = activeFinanceRepo().recordDebtPayment(
                debt = debt,
                paymentInDebtCurrency = cleanPayment,
                logAsExpenseCategoryId = logAsExpenseCategoryId,
                ratesPerUsd = prefs.fxRatesPerUsd
            )
            if (expenseResult != null) {
                handleExpenseInserted(expenseResult, prefs, emitSnackbar = false)
            }

            val locale = prefs.language.resolveLocale()
            val formatted = CurrencyUtils.formatNativeMoney(cleanPayment, debt.currencyCode, locale = locale)
            _uiMessages.tryEmit(localizedCtx(prefs.language).getString(R.string.debt_payment_recorded_msg, formatted))
        }
    }

    fun deleteWealthAccount(accountId: Long) {
        viewModelScope.launch {
            activeFinanceRepo().deleteWealthAccount(accountId, uiState.value.preferences.fxRatesPerUsd)
        }
    }

    fun searchTickers(query: String) {
        searchJob?.cancel()
        if (query.trim().isEmpty()) {
            _searchResults.value = emptyList()
            _isSearchingTickers.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearchingTickers.value = true
            delay(320)
            activePortfolioRepo().searchTickers(query)
                .onSuccess { _searchResults.value = it }
                .onFailure { _searchResults.value = emptyList() }
            _isSearchingTickers.value = false
        }
    }

    fun clearTickerSearch() {
        searchJob?.cancel()
        _searchResults.value = emptyList()
        _isSearchingTickers.value = false
    }

    fun addOrUpdateHolding(
        symbol: String,
        shares: Double,
        averageCostBasisNative: Double,
        fallbackCompanyName: String? = null
    ) {
        viewModelScope.launch {
            isRefreshingFlow.value = true
            activePortfolioRepo().addOrUpdateHolding(
                symbol = symbol,
                shares = shares,
                averageCostBasisNative = averageCostBasisNative,
                fallbackCompanyName = fallbackCompanyName
            ).onSuccess {
                quoteStatusFlow.value = null
                _uiMessages.tryEmit("${it.symbol} synced with Yahoo Finance")
            }.onFailure { err ->
                _uiMessages.tryEmit(err.message ?: "Could not fetch quote for $symbol")
            }
            isRefreshingFlow.value = false
        }
    }

    fun deleteHolding(holdingId: Long) {
        viewModelScope.launch {
            activePortfolioRepo().deleteHolding(holdingId)
            _uiMessages.tryEmit("Holding removed")
        }
    }

    fun refreshPortfolioQuotes(silentIfEmpty: Boolean = false) {
        if (isRefreshingFlow.value) return
        viewModelScope.launch {
            isRefreshingFlow.value = true
            activePortfolioRepo().refreshAllQuotesAndFx()
                .onSuccess { count ->
                    quoteStatusFlow.value = null
                    if (!silentIfEmpty && count > 0) {
                        _uiMessages.tryEmit("Updated $count live quote${if (count == 1) "" else "s"}")
                    }
                }
                .onFailure { err ->
                    val prefs = uiState.value.preferences
                    quoteStatusFlow.value = localizedCtx(prefs.language).getString(R.string.offline_cached_prices)
                    if (!silentIfEmpty) {
                        _uiMessages.tryEmit(err.message ?: quoteStatusFlow.value!!)
                    }
                }
            isRefreshingFlow.value = false
        }
    }

    fun setDisplayCurrency(currency: SupportedCurrency) {
        viewModelScope.launch {
            prefsRepo.setDisplayCurrency(currency)
            val prefs = prefsRepo.preferencesFlow.first()
            if (prefs.autoStockUpdatesEnabled && !prefs.offlineOnlyMode) {
                refreshPortfolioQuotes(silentIfEmpty = true)
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationsEnabled(enabled)
        }
    }

    fun setExpenseNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setExpenseNotificationsEnabled(enabled)
        }
    }

    fun setThemePreset(preset: AppThemePreset) {
        viewModelScope.launch {
            prefsRepo.setThemePreset(preset)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setAccentColor(accent: AppAccentColor) {
        viewModelScope.launch {
            prefsRepo.setAccentColor(accent)
        }
    }

    fun toggleOverviewWidget(widget: OverviewWidget) {
        viewModelScope.launch {
            prefsRepo.toggleOverviewWidget(widget)
        }
    }

    fun clearOverviewWidgets() {
        viewModelScope.launch {
            prefsRepo.clearOverviewWidgets()
        }
    }

    fun setScreenshotProtectionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setScreenshotProtectionEnabled(enabled)
            refreshSecurityPosture()
        }
    }

    fun setPrivacyMaskEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setPrivacyMaskEnabled(enabled)
        }
    }

    fun togglePrivacyMask() {
        val next = !uiState.value.preferences.privacyMaskEnabled
        setPrivacyMaskEnabled(next)
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBiometricUnlockEnabled(enabled)
            refreshSecurityPosture()
        }
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        viewModelScope.launch {
            prefsRepo.setAutoLockTimeout(timeout)
        }
    }

    fun setupOrChangePin(pin: String): Boolean {
        val ok = vaultManager.setPin(pin)
        if (ok) {
            viewModelScope.launch {
                prefsRepo.setAppLockEnabled(true)
                isSessionUnlockedFlow.value = true
                pinErrorFlow.value = null
                pinLockoutSecondsFlow.value = 0L
                refreshSecurityPosture()
                val prefs = prefsRepo.preferencesFlow.first()
                _uiMessages.tryEmit(localizedCtx(prefs.language).getString(R.string.vault_pin_enabled_msg))
            }
        }
        return ok
    }

    fun disableAppLock() {
        vaultManager.clearPin()
        lockoutCountdownJob?.cancel()
        viewModelScope.launch {
            prefsRepo.setAppLockEnabled(false)
            isSessionUnlockedFlow.value = true
            pinErrorFlow.value = null
            pinLockoutSecondsFlow.value = 0L
            refreshSecurityPosture()
            val prefs = prefsRepo.preferencesFlow.first()
            _uiMessages.tryEmit(localizedCtx(prefs.language).getString(R.string.vault_pin_disabled_msg))
        }
    }

    fun submitUnlockPin(pin: String) {
        val prefs = uiState.value.preferences
        val locCtx = localizedCtx(prefs.language)
        when (val result = vaultManager.verifyPin(pin)) {
            is PinVerifyResult.Success -> {
                lockoutCountdownJob?.cancel()
                pinLockoutSecondsFlow.value = 0L
                pinErrorFlow.value = null
                isSessionUnlockedFlow.value = true
            }
            is PinVerifyResult.Invalid -> {
                pinErrorFlow.value = locCtx.getString(R.string.incorrect_pin_attempts_left, result.attemptsRemainingBeforeLockout)
                viewModelScope.launch {
                    realFinanceRepo.logAuthEvent(
                        AuthAuditLogEntity.EVENT_FAILED_PIN,
                        "${result.attemptsRemainingBeforeLockout} attempts left before cooldown"
                    )
                }
            }
            is PinVerifyResult.LockedOut -> {
                pinErrorFlow.value = locCtx.getString(R.string.pin_locked_out_seconds, result.secondsRemaining)
                viewModelScope.launch {
                    realFinanceRepo.logAuthEvent(
                        AuthAuditLogEntity.EVENT_LOCKOUT,
                        "Cooldown triggered (${result.secondsRemaining}s)"
                    )
                }
                startLockoutCountdown()
            }
        }
    }

    fun unlockViaBiometricSuccess() {
        lockoutCountdownJob?.cancel()
        pinLockoutSecondsFlow.value = 0L
        pinErrorFlow.value = null
        isSessionUnlockedFlow.value = true
    }

    fun lockVaultNow() {
        val prefs = uiState.value.preferences
        if (prefs.appLockEnabled && vaultManager.hasPinConfigured()) {
            pinErrorFlow.value = null
            isSessionUnlockedFlow.value = false
        }
    }

    fun onAppMovedToBackground() {
        if (backgroundTimestampMillis == 0L) {
            backgroundTimestampMillis = System.currentTimeMillis()
        }
    }

    fun onAppReturnedToForeground() {
        val prefs = uiState.value.preferences
        val bgAt = backgroundTimestampMillis
        backgroundTimestampMillis = 0L
        if (prefs.appLockEnabled && vaultManager.hasPinConfigured() && bgAt > 0L) {
            val elapsedMs = (System.currentTimeMillis() - bgAt).coerceAtLeast(0L)
            val thresholdMs = prefs.autoLockTimeout.seconds * 1000L
            if (elapsedMs >= thresholdMs) {
                pinErrorFlow.value = null
                isSessionUnlockedFlow.value = false
            }
        }
        refreshSecurityPosture()
    }

    fun refreshSecurityPosture() {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            securityPostureFlow.value = SecurityPostureChecker.inspect(
                context = getApplication(),
                vaultManager = vaultManager,
                screenshotShieldEnabled = prefs.screenshotProtectionEnabled,
                appLockEnabled = prefs.appLockEnabled
            )
        }
    }

    private fun startLockoutCountdown() {
        lockoutCountdownJob?.cancel()
        lockoutCountdownJob = viewModelScope.launch {
            while (true) {
                val rem = vaultManager.remainingLockoutSeconds()
                pinLockoutSecondsFlow.value = rem
                if (rem <= 0L) {
                    pinErrorFlow.value = null
                    break
                }
                val prefs = uiState.value.preferences
                pinErrorFlow.value = localizedCtx(prefs.language).getString(R.string.pin_locked_out_seconds, rem)
                delay(1000L)
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            activeFinanceRepo().clearAllLocalData()
            _uiMessages.tryEmit(
                if (isGhostModeFlow.value) "Ghost Mode demo data cleared"
                else "All local financial data cleared"
            )
        }
    }

    // --- Privacy & Offline Mode Controls ---
    fun setOfflineOnlyMode(enabled: Boolean) {
        offlineOnlyKillSwitch = enabled
        viewModelScope.launch {
            prefsRepo.setOfflineOnlyMode(enabled)
            if (enabled) {
                quoteStatusFlow.value = "Offline Only Mode active"
                _uiMessages.tryEmit("Offline Only Mode enabled — external requests blocked")
            } else {
                quoteStatusFlow.value = null
                _uiMessages.tryEmit("Offline Only Mode disabled")
            }
        }
    }

    fun setPrivateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setPrivateNotificationsEnabled(enabled)
        }
    }

    fun setAutoHideBalancesOnStartup(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoHideBalancesOnStartup(enabled)
        }
    }

    fun setAutoStockUpdatesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoStockUpdatesEnabled(enabled)
        }
    }

    fun setMonthlyBackupReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setMonthlyBackupReminderEnabled(enabled)
        }
    }

    fun updateManualFxRate(currencyCode: String, ratePerUsd: Double) {
        if (ratePerUsd <= 0.0 || currencyCode == "USD") return
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val updated = prefs.fxRatesPerUsd.toMutableMap()
            updated[currencyCode] = ratePerUsd
            updated["USD"] = 1.0
            prefsRepo.updateFxRates(updated)
            activeFinanceRepo().recomputeTodaySnapshot(updated)
            _uiMessages.tryEmit("Updated $currencyCode rate manually")
        }
    }

    fun updateManualHoldingPrice(holding: StockHoldingEntity, manualPriceNative: Double, currencyCode: String) {
        viewModelScope.launch {
            activePortfolioRepo().updateManualHoldingPrice(holding, manualPriceNative, currencyCode)
            _uiMessages.tryEmit("${holding.symbol} price updated manually")
        }
    }

    fun clearAuthAuditLogs() {
        viewModelScope.launch {
            realFinanceRepo.clearAuthAuditLogs()
            _uiMessages.tryEmit("Authentication history cleared")
        }
    }

    // --- Ghost Mode / Demo Mode (Physically Isolated Database) ---
    fun enterGhostMode() {
        viewModelScope.launch {
            GhostModeSeeder.ensureSeeded(ghostDatabase)
            isGhostModeFlow.value = true
            _uiMessages.tryEmit("Ghost Mode active — fictional demo data only")
        }
    }

    fun exitGhostMode() {
        val prefs = uiState.value.preferences
        isGhostModeFlow.value = false
        if (prefs.appLockEnabled && vaultManager.hasPinConfigured()) {
            pinErrorFlow.value = null
            isSessionUnlockedFlow.value = false
        }
        _uiMessages.tryEmit("Exited Ghost Mode — returned to your vault")
    }

    fun resetGhostModeData() {
        viewModelScope.launch {
            GhostModeSeeder.resetAndSeed(ghostDatabase)
            _uiMessages.tryEmit("Ghost Mode sample data reset")
        }
    }

    // --- Encrypted Local .mintvault Backup & Restore ---
    fun exportEncryptedBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = EncryptedBackupManager.exportEncryptedBytes(database, passphrase.toCharArray())
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: throw IllegalStateException("Could not open destination file")
                }
            }
            result.onSuccess {
                prefsRepo.setLastBackupTimestampMillis(System.currentTimeMillis())
                realFinanceRepo.logAuthEvent(AuthAuditLogEntity.EVENT_EXPORT_AUTH_SUCCESS, "Encrypted .mintvault backup exported")
                _uiMessages.tryEmit("Encrypted .mintvault backup saved")
            }.onFailure { err ->
                _uiMessages.tryEmit("Backup failed: ${err.message ?: "Unknown error"}")
            }
        }
    }

    fun prepareEncryptedRestore(uri: Uri, passphrase: String, onResultMessage: (String) -> Unit) {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not read selected backup file")
                    EncryptedBackupManager.inspectAndDecrypt(bytes, passphrase.toCharArray())
                }.getOrElse { BackupDecryptResult.Error(it.message ?: "Read error") }
            }
            when (outcome) {
                is BackupDecryptResult.Success -> {
                    pendingRestoreFlow.value = outcome.backup
                }
                BackupDecryptResult.InvalidFormat -> onResultMessage("Invalid .mintvault backup file format.")
                BackupDecryptResult.UnsupportedVersion -> onResultMessage("This backup version is not supported.")
                BackupDecryptResult.WrongPassphraseOrCorrupted -> onResultMessage("Wrong passphrase or backup file is corrupted.")
                is BackupDecryptResult.Error -> onResultMessage(outcome.message)
            }
        }
    }

    fun confirmPendingRestore() {
        val backup = pendingRestoreFlow.value ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    EncryptedBackupManager.restoreIntoDatabase(database, backup)
                }
            }
            pendingRestoreFlow.value = null
            result.onSuccess {
                isGhostModeFlow.value = false
                prefsRepo.setLastBackupTimestampMillis(System.currentTimeMillis())
                _uiMessages.tryEmit("Restored ${backup.summary.totalRecords} encrypted records")
            }.onFailure { err ->
                _uiMessages.tryEmit("Restore failed: ${err.message ?: "Unknown error"}")
            }
        }
    }

    fun cancelPendingRestore() {
        pendingRestoreFlow.value = null
    }

    // --- Dividends ---
    fun saveDividend(
        existingId: Long = 0L,
        symbol: String,
        amountDisplay: Double,
        payDateMillis: Long,
        isReceived: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val amountUsd = CurrencyUtils.toUsd(amountDisplay, prefs.displayCurrency, prefs.fxRatesPerUsd)
            activeFinanceRepo().upsertDividend(
                DividendEntity(
                    id = existingId,
                    symbol = symbol.trim().uppercase(),
                    amountUsd = amountUsd.coerceAtLeast(0.0),
                    payDateMillis = payDateMillis,
                    isReceived = isReceived,
                    notes = notes.trim()
                )
            )
            _uiMessages.tryEmit(if (existingId == 0L) "Dividend added" else "Dividend updated")
        }
    }

    fun toggleDividendReceived(dividend: DividendEntity, received: Boolean) {
        viewModelScope.launch {
            activeFinanceRepo().toggleDividendReceived(dividend, received)
        }
    }

    fun deleteDividend(id: Long) {
        viewModelScope.launch {
            activeFinanceRepo().deleteDividend(id)
        }
    }

    // --- Real Estate, Gold, Silver & Physical Assets ---
    fun saveManualAsset(
        existingId: Long = 0L,
        name: String,
        assetType: String,
        nativeValuation: Double,
        currencyCode: String,
        quantity: Double,
        unitLabel: String,
        purchasePriceDisplay: Double
    ) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val purchaseUsd = CurrencyUtils.toUsd(purchasePriceDisplay, prefs.displayCurrency, prefs.fxRatesPerUsd)
            activeFinanceRepo().upsertManualAsset(
                ManualAssetEntity(
                    id = existingId,
                    name = name.trim(),
                    assetType = assetType,
                    valuationUsd = 0.0,
                    nativeValuation = nativeValuation.coerceAtLeast(0.0),
                    currencyCode = currencyCode,
                    quantity = quantity.coerceAtLeast(0.0),
                    unitLabel = unitLabel.trim(),
                    purchasePriceUsd = purchaseUsd.coerceAtLeast(0.0)
                ),
                ratesPerUsd = prefs.fxRatesPerUsd
            )
            _uiMessages.tryEmit(if (existingId == 0L) "Asset added to Net Worth" else "Asset valuation updated")
        }
    }

    fun deleteManualAsset(id: Long) {
        viewModelScope.launch {
            activeFinanceRepo().deleteManualAsset(id, uiState.value.preferences.fxRatesPerUsd)
            _uiMessages.tryEmit("Asset removed")
        }
    }

    // --- Financial News RSS Reader ---
    fun selectNewsSource(sourceId: String) {
        _newsState.value = _newsState.value.copy(selectedSourceId = sourceId)
        refreshFinancialNews(sourceId)
    }

    fun refreshFinancialNews(sourceId: String = _newsState.value.selectedSourceId) {
        if (offlineOnlyKillSwitch) {
            _newsState.value = _newsState.value.copy(
                isLoading = false,
                errorMessage = "Offline Only Mode is active — news requests are blocked."
            )
            return
        }
        newsFetchJob?.cancel()
        newsFetchJob = viewModelScope.launch {
            _newsState.value = _newsState.value.copy(
                isLoading = true,
                selectedSourceId = sourceId,
                errorMessage = null
            )
            runCatching {
                rssRepo.fetchNews(sourceId)
            }.onSuccess { result ->
                _newsState.value = _newsState.value.copy(
                    isLoading = false,
                    articles = result.articles,
                    failedSources = result.failedSources,
                    lastUpdatedMillis = result.fetchedAtMillis,
                    errorMessage = if (result.articles.isEmpty() && result.failedSources.isNotEmpty()) {
                        "Could not load feeds right now (${result.failedSources.joinToString(", ")})."
                    } else null
                )
            }.onFailure { err ->
                _newsState.value = _newsState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Unable to fetch financial news."
                )
            }
        }
    }

    // --- Online-Only FX Converter & Historical Rate Checker ---
    fun loadFxPair(fromCode: String, toCode: String, range: FxHistoryRange) {
        if (offlineOnlyKillSwitch) {
            _fxConverterState.value = _fxConverterState.value.copy(
                fromCode = fromCode,
                toCode = toCode,
                range = range,
                isLoading = false,
                errorMessage = "Offline Only Mode is active — live currency conversion is disabled."
            )
            return
        }
        fxFetchJob?.cancel()
        fxFetchJob = viewModelScope.launch {
            val pairChanged = _fxConverterState.value.fromCode != fromCode || _fxConverterState.value.toCode != toCode
            _fxConverterState.value = _fxConverterState.value.copy(
                fromCode = fromCode,
                toCode = toCode,
                range = range,
                isLoading = true,
                historicalDateQuote = if (pairChanged) null else _fxConverterState.value.historicalDateQuote,
                errorMessage = null
            )
            runCatching {
                fxRateService.fetchLiveAndHistory(fromCode, toCode, range)
            }.onSuccess { snapshot ->
                _fxConverterState.value = _fxConverterState.value.copy(
                    isLoading = false,
                    snapshot = snapshot,
                    errorMessage = null
                )
            }.onFailure { err ->
                _fxConverterState.value = _fxConverterState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Unable to load exchange rate."
                )
            }
        }
    }

    fun lookupHistoricalFxDate(dateMillis: Long) {
        val current = _fxConverterState.value
        if (offlineOnlyKillSwitch) {
            _fxConverterState.value = current.copy(
                isLoadingHistoricalDate = false,
                errorMessage = "Offline Only Mode is active — historical lookup is disabled."
            )
            return
        }
        fxHistoricalJob?.cancel()
        fxHistoricalJob = viewModelScope.launch {
            _fxConverterState.value = _fxConverterState.value.copy(
                isLoadingHistoricalDate = true,
                errorMessage = null
            )
            runCatching {
                fxRateService.fetchRateOnDate(current.fromCode, current.toCode, dateMillis)
            }.onSuccess { quote ->
                _fxConverterState.value = _fxConverterState.value.copy(
                    isLoadingHistoricalDate = false,
                    historicalDateQuote = quote
                )
            }.onFailure { err ->
                _fxConverterState.value = _fxConverterState.value.copy(
                    isLoadingHistoricalDate = false,
                    errorMessage = err.message ?: "Unable to fetch historical rate for that date."
                )
            }
        }
    }

    // --- Section 11 Easter Egg ---
    fun unlockDarkSideEasterEgg() {
        viewModelScope.launch {
            prefsRepo.setDarkSideUnlocked(true)
            prefsRepo.setThemeMode(AppThemeMode.AMOLED)
            _uiMessages.tryEmit("Welcome to the Dark Side. Locally stored cookies only.")
        }
    }

    private data class RawFinanceBundle(
        val prefs: UserPreferences,
        val categories: List<BudgetCategoryEntity>,
        val expenses: List<ExpenseEntity>,
        val goals: List<SavingsGoalEntity>,
        val accounts: List<WealthAccountEntity>
    )

    private data class PortfolioAndHistoryBundle(
        val holdings: List<StockHoldingEntity>,
        val snapshots: List<NetWorthSnapshotEntity>,
        val recurringExpenses: List<RecurringExpenseEntity>,
        val incomes: List<IncomeEntity>,
        val range: NetWorthRange,
        val isRefreshing: Boolean,
        val quoteStatusMessage: String?
    )

    private data class ExtraAssetsBundle(
        val dividends: List<DividendEntity>,
        val manualAssets: List<ManualAssetEntity>,
        val authAuditLogs: List<AuthAuditLogEntity>,
        val pendingRestore: DecryptedBackup?,
        val isGhostMode: Boolean
    )

    private data class SecurityUiBundle(
        val isSessionUnlocked: Boolean,
        val pinErrorMessage: String?,
        val pinLockoutSecondsRemaining: Long,
        val securityPosture: SecurityPostureReport?
    )
}
