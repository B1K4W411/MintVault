package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WealthAccountEntity
import com.example.data.preferences.OverviewWidget
import com.example.data.preferences.SupportedCurrency
import com.example.ui.components.BudgetAlertCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NetWorthLineChart
import com.example.ui.components.WealthCard
import com.example.ui.components.iconForKey
import com.example.ui.theme.NumericTextStyles
import com.example.ui.viewmodel.MainFinanceUiState
import com.example.ui.viewmodel.NetWorthRange
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import kotlin.math.abs
import kotlin.math.ceil

@Composable
fun OverviewScreen(
    state: MainFinanceUiState,
    onSelectRange: (NetWorthRange) -> Unit,
    onManageAccounts: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onRefreshQuotes: () -> Unit,
    onCustomizeWidgets: () -> Unit,
    onOpenNews: () -> Unit = {},
    onOpenFxConverter: () -> Unit = {},
    onOpenTools: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currency = state.preferences.displayCurrency
    val rates = state.preferences.fxRatesPerUsd
    val categoryLookup = state.categories.associateBy { it.category.id }
    val colors = MaterialTheme.colorScheme
    val enabledWidgets = state.preferences.enabledOverviewWidgets
    val isPrivate = state.preferences.privacyMaskEnabled
    val debtAccounts = state.wealthAccounts.filter { it.accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT }
    val cashAccounts = state.wealthAccounts.filter { it.accountType == WealthAccountEntity.TYPE_ASSET_CASH }
    val travelCurrencyTotals = remember(cashAccounts) {
        cashAccounts
            .groupBy { it.currencyCode.uppercase() }
            .mapValues { (_, list) -> list.sumOf { it.nativeBalance } }
            .toList()
    }
    val hasMultiCurrencyWallets = travelCurrencyTotals.size > 1 ||
        travelCurrencyTotals.any { (code, _) -> !code.equals(currency.code, ignoreCase = true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Quick-access bar: Financial News RSS, Online FX Converter, Wealth Tools
        item(key = "quick_market_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenNews,
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_open_news_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Newspaper,
                            contentDescription = "Financial News",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "News",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = onOpenFxConverter,
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_open_fx_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyExchange,
                            contentDescription = "Currency Converter",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "FX Rates",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = onOpenTools,
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_open_tools_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = "Wealth Tools",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tools",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Standard Hero Net Worth & History Card (Always shown by default)
        item {
            var showExactNetWorth by remember { mutableStateOf(false) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = 0.14f),
                                colors.surface,
                                colors.surface
                            )
                        )
                    )
                    .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showExactNetWorth = !showExactNetWorth }
                        ) {
                            Text(
                                text = stringResource(R.string.total_net_worth),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val exactNetWorthText = CurrencyUtils.formatUsdAsDisplay(state.netWorthUsd, currency, rates)
                            ResponsiveCompactMoneyText(
                                usdAmount = state.netWorthUsd,
                                displayCurrency = currency,
                                ratesPerUsd = rates,
                                style = NumericTextStyles.hero,
                                color = colors.onSurface,
                                defaultShowDecimals = !currency.zeroDecimals,
                                isPrivate = isPrivate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("total_net_worth_amount")
                            )
                            AnimatedVisibility(visible = showExactNetWorth && !isPrivate) {
                                Text(
                                    text = stringResource(R.string.exact_net_worth_tap_hint, exactNetWorthText),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primary,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        FilledTonalIconButton(
                            onClick = onManageAccounts,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("manage_accounts_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = stringResource(R.string.accounts),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WealthPill(
                            label = stringResource(R.string.pill_cash),
                            usdAmount = state.totalCashAssetsUsd,
                            displayCurrency = currency,
                            ratesPerUsd = rates,
                            accent = colors.secondary,
                            isPrivate = isPrivate,
                            modifier = Modifier.weight(1f)
                        )
                        WealthPill(
                            label = stringResource(R.string.pill_goals),
                            usdAmount = state.totalSavingsUsd,
                            displayCurrency = currency,
                            ratesPerUsd = rates,
                            accent = colors.primary,
                            isPrivate = isPrivate,
                            modifier = Modifier.weight(1f)
                        )
                        WealthPill(
                            label = stringResource(R.string.pill_stocks),
                            usdAmount = state.totalPortfolioValueUsd,
                            displayCurrency = currency,
                            ratesPerUsd = rates,
                            accent = colors.primary,
                            isPrivate = isPrivate,
                            modifier = Modifier.weight(1f)
                        )
                        WealthPill(
                            label = stringResource(R.string.pill_debt),
                            usdAmount = state.totalLiabilitiesUsd,
                            displayCurrency = currency,
                            ratesPerUsd = rates,
                            accent = colors.error,
                            isPrivate = isPrivate,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (hasMultiCurrencyWallets && travelCurrencyTotals.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.travel_wallets_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                travelCurrencyTotals.forEach { (code, nativeSum) ->
                                    Surface(
                                        onClick = onManageAccounts,
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.surfaceContainerHigh.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, colors.outlineVariant)
                                    ) {
                                        Text(
                                            text = "$code ${CurrencyUtils.maskIfPrivate(CurrencyUtils.formatNativeMoney(nativeSum, code), isPrivate)}",
                                            style = NumericTextStyles.figureSmall,
                                            color = colors.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    NetWorthLineChart(
                        snapshots = state.netWorthSnapshots,
                        displayCurrency = currency,
                        ratesPerUsd = rates
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NetWorthRange.entries.forEach { range ->
                            val selected = state.selectedRange == range
                            val rangeText = if (range == NetWorthRange.ALL) stringResource(R.string.range_all) else range.label
                            Surface(
                                onClick = { onSelectRange(range) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("range_chip_${range.label}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.primary.copy(alpha = 0.7f) else colors.outline
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = rangeText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.primary else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // User-selected Overview widgets
        enabledWidgets.forEach { widget ->
            when (widget) {
                OverviewWidget.BUDGET_ALERTS -> {
                    item(key = "widget_budget_alerts") {
                        if (state.activeAlerts.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.budget_alerts_count, state.activeAlerts.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.tertiary,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                state.activeAlerts.forEach { alert ->
                                    BudgetAlertCard(
                                        alert = alert,
                                        displayCurrency = currency,
                                        ratesPerUsd = rates,
                                        onClick = onOpenBudgets
                                    )
                                }
                            }
                        } else {
                            WealthCard(onClick = onOpenBudgets) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.primary
                                    )
                                    Text(
                                        text = stringResource(R.string.all_budgets_on_track),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                OverviewWidget.MONTHLY_INCOME -> {
                    item(key = "widget_monthly_income") {
                        WealthCard(
                            onClick = onAddIncome,
                            modifier = Modifier.testTag("overview_income_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.income_month_header, DateUtils.formatMonthYear().uppercase()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = CurrencyUtils.maskIfPrivate(
                                            CurrencyUtils.formatUsdAsDisplay(state.totalMonthlyIncomeUsd, currency, rates),
                                            isPrivate
                                        ),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.primary
                                    )
                                }
                                FilledTonalButton(
                                    onClick = onAddIncome,
                                    modifier = Modifier.testTag("overview_add_income_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.add_income),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.income_short))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (state.totalMonthlyIncomeUsd > 0.0) {
                                val netColor = if (state.monthlyNetCashFlowUsd >= 0.0) colors.primary else colors.error
                                Text(
                                    text = stringResource(
                                        R.string.net_cash_flow_summary,
                                        CurrencyUtils.maskIfPrivate(
                                            CurrencyUtils.formatUsdAsDisplay(state.monthlyNetCashFlowUsd, currency, rates, includeSign = true),
                                            isPrivate
                                        )
                                    ),
                                    style = NumericTextStyles.figureSmall,
                                    color = netColor
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.tap_add_income_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OverviewWidget.MONTHLY_BUDGET -> {
                    item(key = "widget_monthly_budget") {
                        WealthCard(onClick = onOpenBudgets, modifier = Modifier.testTag("overview_budget_card")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.spending_month_header, DateUtils.formatMonthYear().uppercase()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = CurrencyUtils.maskIfPrivate(
                                            CurrencyUtils.formatUsdAsDisplay(state.totalMonthlySpentUsd, currency, rates),
                                            isPrivate
                                        ),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.onSurface
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(R.string.nav_budgets),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = stringResource(R.string.nav_budgets),
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (state.totalMonthlyBudgetUsd > 0.0) {
                                val ratio = (state.totalMonthlySpentUsd / state.totalMonthlyBudgetUsd).toFloat().coerceIn(0f, 1f)
                                val barColor = when {
                                    state.totalMonthlySpentUsd >= state.totalMonthlyBudgetUsd -> colors.error
                                    ratio >= 0.8f -> colors.tertiary
                                    else -> colors.primary
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = barColor,
                                    trackColor = colors.surfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val remaining = state.totalMonthlyBudgetUsd - state.totalMonthlySpentUsd
                                Text(
                                    text = if (remaining >= 0.0) {
                                        stringResource(
                                            R.string.remaining_of_budget,
                                            CurrencyUtils.maskIfPrivate(CurrencyUtils.formatUsdAsDisplay(remaining, currency, rates), isPrivate),
                                            CurrencyUtils.maskIfPrivate(CurrencyUtils.formatUsdAsDisplay(state.totalMonthlyBudgetUsd, currency, rates), isPrivate)
                                        )
                                    } else {
                                        stringResource(
                                            R.string.over_monthly_budget,
                                            CurrencyUtils.maskIfPrivate(CurrencyUtils.formatUsdAsDisplay(-remaining, currency, rates), isPrivate)
                                        )
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.set_category_limits_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OverviewWidget.LIVE_PORTFOLIO -> {
                    item(key = "widget_live_portfolio") {
                        WealthCard(onClick = onOpenPortfolio, modifier = Modifier.testTag("overview_portfolio_card")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.live_portfolio_header),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = CurrencyUtils.maskIfPrivate(
                                            CurrencyUtils.formatUsdAsDisplay(state.totalPortfolioValueUsd, currency, rates),
                                            isPrivate
                                        ),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val dayColor = if (state.totalPortfolioDayChangeUsd >= 0.0) colors.primary else colors.error
                                    Text(
                                        text = if (state.holdings.isEmpty()) {
                                            stringResource(R.string.add_tickers_hint)
                                        } else {
                                            stringResource(
                                                R.string.today_holdings_summary,
                                                CurrencyUtils.maskIfPrivate(
                                                    CurrencyUtils.formatUsdAsDisplay(state.totalPortfolioDayChangeUsd, currency, rates, includeSign = true),
                                                    isPrivate
                                                ),
                                                state.holdings.size
                                            )
                                        },
                                        style = NumericTextStyles.figureSmall,
                                        color = if (state.holdings.isEmpty()) colors.onSurfaceVariant else dayColor
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (state.holdings.isNotEmpty()) {
                                        IconButton(
                                            onClick = onRefreshQuotes,
                                            modifier = Modifier.testTag("overview_refresh_quotes")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = stringResource(R.string.retry),
                                                tint = colors.secondary
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                        contentDescription = stringResource(R.string.nav_portfolio),
                                        tint = colors.primary
                                    )
                                }
                            }
                        }
                    }
                }

                OverviewWidget.DEBTS_OVERVIEW -> {
                    item(key = "widget_debts_overview") {
                        WealthCard(onClick = onOpenBudgets, modifier = Modifier.testTag("overview_debts_card")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.debts_and_loans).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = CurrencyUtils.maskIfPrivate(
                                            CurrencyUtils.formatUsdAsDisplay(state.totalLiabilitiesUsd, currency, rates),
                                            isPrivate
                                        ),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (state.totalLiabilitiesUsd > 0.0) colors.error else colors.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.CreditCard,
                                    contentDescription = stringResource(R.string.debts_and_loans),
                                    tint = colors.error
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            if (debtAccounts.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.no_debts_overview),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            } else {
                                if (state.totalMonthlyDebtPaymentUsd > 0.0) {
                                    Text(
                                        text = "${stringResource(R.string.monthly_payments_total)}: ${CurrencyUtils.maskIfPrivate(CurrencyUtils.formatUsdAsDisplay(state.totalMonthlyDebtPaymentUsd, currency, rates), isPrivate)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                val nextDue = debtAccounts
                                    .filter { it.nextPaymentDateMillis != null }
                                    .minByOrNull { it.nextPaymentDateMillis!! }
                                if (nextDue?.nextPaymentDateMillis != null) {
                                    Text(
                                        text = stringResource(
                                            R.string.next_debt_due_line,
                                            nextDue.name,
                                            DateUtils.formatExactDate(nextDue.nextPaymentDateMillis, state.preferences.language.resolveLocale())
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.primary
                                    )
                                }
                            }
                        }
                    }
                }

                OverviewWidget.GOALS_PROGRESS -> {
                    item(key = "widget_goals_progress") {
                        WealthCard(onClick = onOpenGoals, modifier = Modifier.testTag("overview_goals_card")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.nav_goals).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = CurrencyUtils.maskIfPrivate(
                                            CurrencyUtils.formatUsdAsDisplay(state.totalSavingsUsd, currency, rates),
                                            isPrivate
                                        ),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.primary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = stringResource(R.string.nav_goals),
                                    tint = colors.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (state.savingsGoals.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.no_goals_overview),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.savingsGoals.take(3).forEach { goal ->
                                        val ratio = if (goal.targetAmountUsd > 0.0) {
                                            (goal.currentAmountUsd / goal.targetAmountUsd).toFloat().coerceIn(0f, 1f)
                                        } else 0f
                                        val remaining = (goal.targetAmountUsd - goal.currentAmountUsd).coerceAtLeast(0.0)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = goal.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (goal.isDebtPayoff && goal.paymentAmountUsd > 0.0 && remaining > 0.0) {
                                                val leftCount = ceil(remaining / goal.paymentAmountUsd).toInt().coerceAtLeast(1)
                                                Text(
                                                    text = if (isPrivate) {
                                                        "••••••"
                                                    } else {
                                                        stringResource(
                                                            R.string.payments_left_summary,
                                                            leftCount,
                                                            CurrencyUtils.formatUsdAsDisplay(goal.paymentAmountUsd, currency, rates, showDecimals = false)
                                                        )
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.primary
                                                )
                                            } else {
                                                Text(
                                                    text = if (isPrivate) "•••" else "${(ratio * 100).toInt()}%",
                                                    style = NumericTextStyles.figureSmall,
                                                    color = colors.primary
                                                )
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = Color(goal.accentColorHex),
                                            trackColor = colors.surfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OverviewWidget.RECENT_EXPENSES -> {
                    item(key = "widget_recent_expenses_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.recent_expenses),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.onSurface
                            )
                            TextButton(onClick = onAddExpense) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.log_expense))
                            }
                        }
                    }

                    if (state.currentMonthExpenses.isEmpty()) {
                        item(key = "widget_recent_expenses_empty") {
                            EmptyStatePanel(
                                icon = Icons.Rounded.ReceiptLong,
                                title = stringResource(R.string.no_expenses_month),
                                subtitle = stringResource(R.string.no_expenses_month_sub),
                                actionLabel = stringResource(R.string.log_first_expense),
                                onAction = onAddExpense
                            )
                        }
                    } else {
                        items(state.currentMonthExpenses.take(5), key = { "recent_exp_${it.id}" }) { expense ->
                            val cat = categoryLookup[expense.categoryId]?.category
                            val catColor = Color(cat?.colorHex ?: 0xFF2CE59B)
                            val fallbackExpenseLabel = stringResource(R.string.fab_expense)
                            val uncategorizedLabel = stringResource(R.string.uncategorized)
                            WealthCard(
                                modifier = Modifier.clickable(onClick = onOpenBudgets)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(catColor.copy(alpha = 0.16f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconForKey(cat?.iconKey ?: "dining"),
                                            contentDescription = cat?.name ?: fallbackExpenseLabel,
                                            tint = catColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = expense.merchantOrNote.ifBlank { cat?.name ?: fallbackExpenseLabel },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = "${cat?.name ?: uncategorizedLabel} · ${DateUtils.formatShortDate(expense.timestampMillis)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = if (isPrivate) {
                                            "••••••"
                                        } else {
                                            "-${CurrencyUtils.formatUsdAsDisplay(expense.amountUsd, currency, rates)}"
                                        },
                                        style = NumericTextStyles.figureMedium,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Customize Overview / Pick Your Widget card
        item(key = "customize_overview_footer") {
            WealthCard(
                onClick = onCustomizeWidgets,
                borderColor = colors.primary.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(colors.primary.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.pick_widget_button),
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.customize_overview_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = if (enabledWidgets.isEmpty()) {
                                    stringResource(R.string.customize_overview_sub)
                                } else {
                                    stringResource(R.string.widgets_active_count, enabledWidgets.size)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onCustomizeWidgets,
                        modifier = Modifier.testTag("customize_overview_widgets_button")
                    ) {
                        Text(stringResource(R.string.pick_widget_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun ResponsiveCompactMoneyText(
    usdAmount: Double,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    defaultShowDecimals: Boolean = !displayCurrency.zeroDecimals,
    includeSign: Boolean = false,
    isPrivate: Boolean = false
) {
    val textMeasurer = rememberTextMeasurer()
    val displayAmount = remember(usdAmount, displayCurrency, ratesPerUsd) {
        CurrencyUtils.toDisplay(usdAmount, displayCurrency, ratesPerUsd)
    }
    val fullText = remember(usdAmount, displayCurrency, ratesPerUsd, defaultShowDecimals, includeSign) {
        CurrencyUtils.formatUsdAsDisplay(
            usdAmount = usdAmount,
            displayCurrency = displayCurrency,
            ratesPerUsd = ratesPerUsd,
            showDecimals = defaultShowDecimals,
            includeSign = includeSign
        )
    }
    val noDecimalsText = remember(usdAmount, displayCurrency, ratesPerUsd, includeSign) {
        CurrencyUtils.formatUsdAsDisplay(
            usdAmount = usdAmount,
            displayCurrency = displayCurrency,
            ratesPerUsd = ratesPerUsd,
            showDecimals = false,
            includeSign = includeSign
        )
    }
    val compactText = remember(usdAmount, displayCurrency, ratesPerUsd, includeSign) {
        CurrencyUtils.formatUsdAsCompactDisplay(
            usdAmount = usdAmount,
            displayCurrency = displayCurrency,
            ratesPerUsd = ratesPerUsd,
            includeSign = includeSign
        )
    }

    BoxWithConstraints(modifier = modifier) {
        val availableWidthPx = constraints.maxWidth
        val chosenText = if (isPrivate) {
            "••••••"
        } else {
            remember(
                availableWidthPx,
                fullText,
                noDecimalsText,
                compactText,
                displayAmount,
                style
            ) {
                val fullWidth = textMeasurer.measure(
                    text = fullText,
                    style = style,
                    maxLines = 1,
                    softWrap = false
                ).size.width

                if (fullWidth <= availableWidthPx) {
                    fullText
                } else if (abs(displayAmount) >= 1_000_000.0) {
                    compactText
                } else if (defaultShowDecimals) {
                    noDecimalsText
                } else {
                    fullText
                }
            }
        }

        Text(
            text = chosenText,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WealthPill(
    label: String,
    usdAmount: Double,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    accent: Color,
    isPrivate: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        ResponsiveCompactMoneyText(
            usdAmount = usdAmount,
            displayCurrency = displayCurrency,
            ratesPerUsd = ratesPerUsd,
            style = NumericTextStyles.figureSmall,
            color = accent,
            defaultShowDecimals = false,
            isPrivate = isPrivate,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
