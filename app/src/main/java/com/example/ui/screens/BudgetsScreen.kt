package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.RecurringExpenseEntity
import com.example.data.local.WealthAccountEntity
import com.example.data.preferences.SupportedCurrency
import com.example.ui.components.BudgetAlertCard
import com.example.ui.components.DailySpendingBarChart
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SpendingDonutChart
import com.example.ui.components.WealthCard
import com.example.ui.components.iconForKey
import com.example.ui.theme.NumericTextStyles
import com.example.ui.viewmodel.BudgetAlertStatus
import com.example.ui.viewmodel.CategoryProgressUi
import com.example.ui.viewmodel.MainFinanceUiState
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

@Composable
fun BudgetsScreen(
    state: MainFinanceUiState,
    onAddCategory: () -> Unit,
    onEditCategory: (BudgetCategoryEntity) -> Unit,
    onAddExpense: () -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onAddIncome: () -> Unit,
    onEditIncome: (IncomeEntity) -> Unit,
    onDeleteIncome: (Long) -> Unit,
    onAddDebt: () -> Unit,
    onEditDebt: (WealthAccountEntity) -> Unit,
    onPayDebt: (WealthAccountEntity) -> Unit,
    onDeleteDebt: (Long) -> Unit,
    onAddRecurring: () -> Unit,
    onEditRecurring: (RecurringExpenseEntity) -> Unit,
    onToggleRecurringActive: (RecurringExpenseEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.preferences.displayCurrency
    val rates = state.preferences.fxRatesPerUsd
    val isPrivate = state.preferences.privacyMaskEnabled
    var selectedCategoryFilter by remember { mutableStateOf<Long?>(null) }
    val colors = MaterialTheme.colorScheme

    val filteredExpenses = remember(state.currentMonthExpenses, selectedCategoryFilter) {
        if (selectedCategoryFilter == null) {
            state.currentMonthExpenses
        } else {
            state.currentMonthExpenses.filter { it.categoryId == selectedCategoryFilter }
        }
    }
    val categoryLookup = state.categories.associateBy { it.category.id }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Active Threshold Alert Banners
        if (state.activeAlerts.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.activeAlerts.forEach { alert ->
                        BudgetAlertCard(
                            alert = alert,
                            displayCurrency = currency,
                            ratesPerUsd = rates,
                            onClick = {
                                categoryLookup[alert.categoryId]?.category?.let(onEditCategory)
                            }
                        )
                    }
                }
            }
        }

        // Spending Donut & Legend Card
        item {
            WealthCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.habits_header, DateUtils.formatMonthYear().uppercase()),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.spending_breakdown),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onSurface
                        )
                    }
                    FilledTonalButton(
                        onClick = onAddCategory,
                        modifier = Modifier.testTag("add_budget_category_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.new_budget_category),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.category_short))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SpendingDonutChart(
                        categories = state.categories,
                        totalSpentFormatted = CurrencyUtils.maskIfPrivate(
                            CurrencyUtils.formatUsdAsDisplay(
                                state.totalMonthlySpentUsd, currency, rates, showDecimals = false
                            ),
                            isPrivate
                        ),
                        centerSubtitle = stringResource(R.string.spent_label),
                        size = 148.dp,
                        strokeWidth = 18.dp
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val topCategories = state.categories.filter { it.spentUsd > 0.0 }.take(4)
                        if (topCategories.isEmpty()) {
                            Text(
                                text = stringResource(R.string.donut_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        } else {
                            topCategories.forEach { item ->
                                val sharePct = if (state.totalMonthlySpentUsd > 0.0) {
                                    ((item.spentUsd / state.totalMonthlySpentUsd) * 100).toInt()
                                } else 0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(Color(item.category.colorHex), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.category.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "$sharePct%",
                                        style = NumericTextStyles.figureSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7-Day Daily Spending Pace Chart
        item {
            WealthCard {
                DailySpendingBarChart(
                    points = state.dailySpendingTrend,
                    displayCurrency = currency,
                    ratesPerUsd = rates
                )
            }
        }

        // Monthly Income Slot Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.monthly_income),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                TextButton(
                    onClick = onAddIncome,
                    modifier = Modifier.testTag("budgets_add_income_button")
                ) {
                    Text(stringResource(R.string.add_income_short))
                }
            }
        }

        if (state.currentMonthIncomes.isEmpty()) {
            item {
                WealthCard(onClick = onAddIncome) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(colors.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = stringResource(R.string.monthly_income),
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.no_income_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(R.string.no_income_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            item {
                WealthCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.monthly_income),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyUtils.maskIfPrivate(
                                    CurrencyUtils.formatUsdAsDisplay(state.totalMonthlyIncomeUsd, currency, rates),
                                    isPrivate
                                ),
                                style = NumericTextStyles.figureLarge,
                                color = colors.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.net_cash_flow_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyUtils.maskIfPrivate(
                                    CurrencyUtils.formatUsdAsDisplay(state.monthlyNetCashFlowUsd, currency, rates, includeSign = true),
                                    isPrivate
                                ),
                                style = NumericTextStyles.figureMedium,
                                color = if (state.monthlyNetCashFlowUsd >= 0.0) colors.primary else colors.error
                            )
                        }
                    }
                }
            }
            items(state.currentMonthIncomes, key = { "inc_${it.id}" }) { income ->
                WealthCard(onClick = { onEditIncome(income) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(colors.primary.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = income.sourceName,
                                tint = colors.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = income.sourceName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = DateUtils.formatShortDate(income.timestampMillis),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "+${CurrencyUtils.formatUsdAsDisplay(income.amountUsd, currency, rates)}",
                            style = NumericTextStyles.figureMedium,
                            color = colors.primary
                        )
                        IconButton(onClick = { onDeleteIncome(income.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.clear_data),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Budget Categories Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.category_limits_alerts),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                TextButton(onClick = onAddCategory) {
                    Text(stringResource(R.string.new_limit))
                }
            }
        }

        if (state.categories.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Category,
                    title = stringResource(R.string.no_budgets_title),
                    subtitle = stringResource(R.string.no_budgets_sub),
                    actionLabel = stringResource(R.string.create_first_budget),
                    onAction = onAddCategory
                )
            }
        } else {
            items(state.categories, key = { "cat_${it.category.id}" }) { catUi ->
                CategoryBudgetCard(
                    item = catUi,
                    displayCurrency = currency,
                    ratesPerUsd = rates,
                    isPrivate = isPrivate,
                    onClick = { onEditCategory(catUi.category) }
                )
            }
        }

        // Automatic Recurring Costs Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.automatic_recurring_costs),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                TextButton(
                    onClick = onAddRecurring,
                    modifier = Modifier.testTag("add_recurring_button")
                ) {
                    Text(stringResource(R.string.add_recurring_short))
                }
            }
        }

        if (state.recurringExpenses.isEmpty()) {
            item {
                WealthCard(onClick = onAddRecurring) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(colors.secondaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Autorenew,
                                contentDescription = stringResource(R.string.automatic_recurring_costs),
                                tint = colors.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.recurring_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(R.string.recurring_empty_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(state.recurringExpenses, key = { "rec_${it.id}" }) { recurring ->
                val cat = categoryLookup[recurring.categoryId]?.category
                val catColor = Color(cat?.colorHex ?: 0xFF2CE59B)
                val freqLabel = when (recurring.frequency) {
                    RecurringExpenseEntity.FREQ_WEEKLY -> stringResource(R.string.freq_weekly)
                    RecurringExpenseEntity.FREQ_BIWEEKLY -> stringResource(R.string.freq_biweekly)
                    RecurringExpenseEntity.FREQ_YEARLY -> stringResource(R.string.freq_yearly)
                    else -> stringResource(R.string.freq_monthly)
                }
                WealthCard(onClick = { onEditRecurring(recurring) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(catColor.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Autorenew,
                                contentDescription = stringResource(R.string.automatic_recurring_costs),
                                tint = catColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = recurring.merchantOrNote.ifBlank { cat?.name ?: stringResource(R.string.category_short) },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.surfaceVariant
                                ) {
                                    Text(
                                        text = freqLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${cat?.name ?: stringResource(R.string.category_short)} · ${stringResource(R.string.next_due, DateUtils.formatShortDate(recurring.nextDueDateMillis))}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyUtils.formatUsdAsDisplay(recurring.amountUsd, currency, rates),
                                style = NumericTextStyles.figureMedium,
                                color = colors.onSurface
                            )
                            Switch(
                                checked = recurring.isActive,
                                onCheckedChange = { onToggleRecurringActive(recurring, it) }
                            )
                        }
                    }
                }
            }
        }

        // Debts & Loans Section
        val debtAccounts = state.wealthAccounts.filter {
            it.accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.debts_and_loans),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                TextButton(
                    onClick = onAddDebt,
                    modifier = Modifier.testTag("budgets_add_debt_button")
                ) {
                    Text(stringResource(R.string.add_debt_short))
                }
            }
        }

        if (debtAccounts.isEmpty()) {
            item {
                WealthCard(onClick = onAddDebt) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(colors.error.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = stringResource(R.string.debts_and_loans),
                                tint = colors.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.no_debts_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(R.string.no_debts_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            item {
                WealthCard(borderColor = colors.error.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.total_debt_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyUtils.maskIfPrivate(
                                    "-${CurrencyUtils.formatUsdAsDisplay(state.totalLiabilitiesUsd, currency, rates)}",
                                    isPrivate
                                ),
                                style = NumericTextStyles.figureLarge,
                                color = colors.error
                            )
                        }
                        if (state.totalMonthlyDebtPaymentUsd > 0.0) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.monthly_payments_total),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    text = CurrencyUtils.maskIfPrivate(
                                        CurrencyUtils.formatUsdAsDisplay(state.totalMonthlyDebtPaymentUsd, currency, rates),
                                        isPrivate
                                    ),
                                    style = NumericTextStyles.figureMedium,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }
                }
            }
            items(debtAccounts, key = { "debt_${it.id}" }) { debt ->
                val debtUsd = debt.effectiveBalanceUsd(rates)
                val paidNative = debt.nativeAlreadyPaid.coerceAtLeast(0.0)
                val originalTotalNative = debt.nativeBalance + paidNative
                val isForeignCurrency = !debt.currencyCode.equals(currency.code, ignoreCase = true)

                WealthCard(onClick = { onEditDebt(debt) }) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(colors.error.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreditCard,
                                    contentDescription = debt.name,
                                    tint = colors.error,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = debt.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                val freqText = when (debt.paymentFrequency) {
                                    WealthAccountEntity.FREQ_WEEKLY -> stringResource(R.string.freq_weekly)
                                    WealthAccountEntity.FREQ_BIWEEKLY -> stringResource(R.string.freq_biweekly)
                                    else -> stringResource(R.string.freq_monthly)
                                }
                                val schedulePart = debt.nextPaymentDateMillis?.let {
                                    " · ${stringResource(R.string.next_due, DateUtils.formatShortDate(it))}"
                                } ?: ""
                                val subText = if (debt.nativeMonthlyPayment > 0.0) {
                                    "${CurrencyUtils.formatNativeMoney(debt.nativeMonthlyPayment, debt.currencyCode)} ($freqText)$schedulePart"
                                } else if (debt.nextPaymentDateMillis != null) {
                                    "$freqText$schedulePart"
                                } else {
                                    stringResource(R.string.liability)
                                }
                                Text(
                                    text = subText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (debt.nativeMonthlyPayment > 0.0 || debt.nextPaymentDateMillis != null) {
                                        colors.onSurfaceVariant
                                    } else {
                                        colors.error
                                    }
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isPrivate) "••••••" else "-${CurrencyUtils.formatNativeMoney(debt.nativeBalance, debt.currencyCode)}",
                                    style = NumericTextStyles.figureMedium,
                                    color = colors.error
                                )
                                if (isForeignCurrency && !isPrivate) {
                                    Text(
                                        text = stringResource(
                                            R.string.approx_display_equivalent,
                                            CurrencyUtils.formatUsdAsDisplay(debtUsd, currency, rates)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { onPayDebt(debt) },
                                modifier = Modifier.testTag("pay_debt_button_${debt.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = stringResource(R.string.pay_action),
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteDebt(debt.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.clear_data),
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (paidNative > 0.0 && originalTotalNative > 0.0) {
                            val ratio = (paidNative / originalTotalNative).toFloat().coerceIn(0f, 1f)
                            val pct = (ratio * 100f).toInt()
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isPrivate) {
                                    "•••••• / ••••••"
                                } else {
                                    stringResource(
                                        R.string.paid_progress_summary,
                                        CurrencyUtils.formatNativeMoney(paidNative, debt.currencyCode),
                                        CurrencyUtils.formatNativeMoney(originalTotalNative, debt.currencyCode),
                                        pct
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = colors.primary,
                                trackColor = colors.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Monthly Expenses Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.monthly_expenses),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface
                    )
                    TextButton(
                        onClick = onAddExpense,
                        modifier = Modifier.testTag("budgets_log_expense_button")
                    ) {
                        Text("+ ${stringResource(R.string.log_expense)}")
                    }
                }

                if (state.categories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategoryFilter == null,
                            onClick = { selectedCategoryFilter = null },
                            label = { Text(stringResource(R.string.filter_all)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryContainer,
                                selectedLabelColor = colors.primary
                            )
                        )
                        state.categories.forEach { catUi ->
                            FilterChip(
                                selected = selectedCategoryFilter == catUi.category.id,
                                onClick = {
                                    selectedCategoryFilter = if (selectedCategoryFilter == catUi.category.id) null else catUi.category.id
                                },
                                label = { Text(catUi.category.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primaryContainer,
                                    selectedLabelColor = colors.primary
                                )
                            )
                        }
                    }
                }
            }
        }

        if (filteredExpenses.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.ReceiptLong,
                    title = stringResource(R.string.no_expenses_recorded),
                    subtitle = stringResource(R.string.tap_log_expense_sub),
                    actionLabel = if (state.categories.isNotEmpty()) stringResource(R.string.log_expense) else null,
                    onAction = if (state.categories.isNotEmpty()) onAddExpense else null
                )
            }
        } else {
            items(filteredExpenses, key = { "exp_${it.id}" }) { expense ->
                val cat = categoryLookup[expense.categoryId]?.category
                val catColor = Color(cat?.colorHex ?: 0xFF2CE59B)
                WealthCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(catColor.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForKey(cat?.iconKey ?: "dining"),
                                contentDescription = cat?.name ?: stringResource(R.string.category_short),
                                tint = catColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = expense.merchantOrNote.ifBlank { cat?.name ?: stringResource(R.string.fab_expense) },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = "${cat?.name ?: stringResource(R.string.category_short)} · ${DateUtils.formatShortDate(expense.timestampMillis)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (isPrivate) "••••••" else "-${CurrencyUtils.formatUsdAsDisplay(expense.amountUsd, currency, rates)}",
                            style = NumericTextStyles.figureMedium,
                            color = colors.onSurface
                        )
                        IconButton(onClick = { onDeleteExpense(expense.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.clear_data),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBudgetCard(
    item: CategoryProgressUi,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    isPrivate: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val categoryColor = Color(item.category.colorHex)
    val statusColor = when (item.status) {
        BudgetAlertStatus.EXCEEDED -> colors.error
        BudgetAlertStatus.APPROACHING -> colors.tertiary
        BudgetAlertStatus.SAFE -> categoryColor
    }
    val animatedProgress by animateFloatAsState(
        targetValue = item.progressRatio.coerceIn(0f, 1f),
        label = "catProgress"
    )
    val thresholdFraction = (item.category.alertThresholdPercent / 100f).coerceIn(0.1f, 0.99f)

    WealthCard(
        onClick = onClick,
        borderColor = when (item.status) {
            BudgetAlertStatus.EXCEEDED -> colors.error.copy(alpha = 0.6f)
            BudgetAlertStatus.APPROACHING -> colors.tertiary.copy(alpha = 0.6f)
            BudgetAlertStatus.SAFE -> colors.outline
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(categoryColor.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForKey(item.category.iconKey),
                    contentDescription = item.category.name,
                    tint = categoryColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.category.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.surfaceVariant,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${item.category.alertThresholdPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }
                    }
                }
                Text(
                    text = if (isPrivate) {
                        "•••••• / ••••••"
                    } else {
                        "${CurrencyUtils.formatUsdAsDisplay(item.spentUsd, displayCurrency, ratesPerUsd)} / ${CurrencyUtils.formatUsdAsDisplay(item.category.monthlyLimitUsd, displayCurrency, ratesPerUsd)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
            Text(
                text = if (isPrivate) "•••" else "${item.percentUsed}%",
                style = NumericTextStyles.figureLarge,
                color = statusColor
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val maxW = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(5.dp))
                    .background(colors.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(statusColor)
                )
            }
            Box(
                modifier = Modifier
                    .offset(x = (maxW * thresholdFraction) - 1.dp)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(colors.onSurface.copy(alpha = 0.85f))
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (item.remainingUsd >= 0.0) {
                    stringResource(
                        R.string.amount_left,
                        CurrencyUtils.maskIfPrivate(CurrencyUtils.formatUsdAsDisplay(item.remainingUsd, displayCurrency, ratesPerUsd), isPrivate)
                    )
                } else {
                    stringResource(
                        R.string.amount_over,
                        CurrencyUtils.maskIfPrivate(CurrencyUtils.formatUsdAsDisplay(-item.remainingUsd, displayCurrency, ratesPerUsd), isPrivate)
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (item.remainingUsd >= 0.0) colors.onSurfaceVariant else colors.error
            )
            Text(
                text = stringResource(R.string.tap_edit_threshold),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}
