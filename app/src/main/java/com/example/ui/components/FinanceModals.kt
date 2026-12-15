package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.RecurringExpenseEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.StockHoldingEntity
import com.example.data.local.WealthAccountEntity
import com.example.data.preferences.OverviewWidget
import com.example.data.preferences.SupportedCurrency
import com.example.data.repository.TickerSearchResult
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.NumericTextStyles
import com.example.ui.viewmodel.CategoryProgressUi
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditBudgetSheet(
    existing: BudgetCategoryEntity?,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onSave: (id: Long, name: String, limitDisplay: Double, thresholdPct: Int, colorHex: Long, iconKey: String) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val initialLimit = existing?.let {
        CurrencyUtils.toDisplay(it.monthlyLimitUsd, displayCurrency, ratesPerUsd)
    }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var limitText by remember {
        mutableStateOf(
            if (initialLimit != null) String.format(Locale.US, "%.2f", initialLimit) else ""
        )
    }
    var thresholdFloat by remember { mutableFloatStateOf((existing?.alertThresholdPercent ?: 80).toFloat()) }
    var selectedColorHex by remember {
        mutableStateOf(existing?.colorHex ?: ChartPalette.first().toArgb().toLong() and 0xFFFFFFFFL)
    }
    var selectedIconKey by remember { mutableStateOf(existing?.iconKey ?: "dining") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val presets = listOf("Groceries", "Dining", "Housing", "Transport", "Utilities", "Shopping")

    val errEmptyName = stringResource(R.string.error_empty_name)
    val errInvalidAmount = stringResource(R.string.error_invalid_amount)
    val closeDesc = stringResource(R.string.close)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) stringResource(R.string.new_budget_category) else stringResource(R.string.edit_budget_category),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            if (existing == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = name.equals(preset, ignoreCase = true),
                            onClick = {
                                name = preset
                                selectedIconKey = when (preset) {
                                    "Groceries" -> "groceries"
                                    "Dining" -> "dining"
                                    "Housing" -> "housing"
                                    "Transport" -> "transport"
                                    "Utilities" -> "utilities"
                                    else -> "shopping"
                                }
                            },
                            label = { Text(preset) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text(stringResource(R.string.category_name_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("budget_name_input")
            )

            OutlinedTextField(
                value = limitText,
                onValueChange = { limitText = it; errorMsg = null },
                label = { Text(stringResource(R.string.monthly_limit_label, displayCurrency.code)) },
                prefix = { Text("${displayCurrency.symbol} ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("budget_limit_input")
            )

            val thresholdPct = thresholdFloat.roundToInt().coerceIn(50, 99)
            val parsedLimit = limitText.toDoubleOrNull() ?: 0.0
            val triggerValue = parsedLimit * (thresholdPct / 100.0)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceVariant,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.custom_alert_threshold),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "$thresholdPct%",
                            style = NumericTextStyles.figureLarge,
                            color = colors.tertiary
                        )
                    }
                    Slider(
                        value = thresholdFloat,
                        onValueChange = { thresholdFloat = it },
                        valueRange = 50f..99f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.tertiary,
                            activeTrackColor = colors.tertiary
                        ),
                        modifier = Modifier.testTag("budget_threshold_slider")
                    )
                    Text(
                        text = if (parsedLimit > 0.0) {
                            stringResource(R.string.alert_triggers_at_amount, CurrencyUtils.formatMoney(triggerValue, displayCurrency))
                        } else {
                            stringResource(R.string.alert_triggers_at_pct, thresholdPct)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            Text(stringResource(R.string.icon_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BudgetIconOptions.forEach { opt ->
                    val selected = selectedIconKey == opt.key
                    Surface(
                        onClick = { selectedIconKey = opt.key },
                        shape = CircleShape,
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline)
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = opt.label,
                                tint = if (selected) colors.primary else colors.onSurface
                            )
                        }
                    }
                }
            }

            Text(stringResource(R.string.accent_color_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChartPalette.forEach { swatch ->
                    val hex = swatch.toArgb().toLong() and 0xFFFFFFFFL
                    val selected = selectedColorHex == hex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) colors.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { selectedColorHex = hex }
                    )
                }
            }

            if (errorMsg != null) {
                Text(text = errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existing.id)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.clear_data))
                    }
                }
                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        val limit = limitText.toDoubleOrNull()
                        when {
                            trimmedName.isEmpty() -> errorMsg = errEmptyName
                            limit == null || limit <= 0.0 -> errorMsg = errInvalidAmount
                            else -> {
                                onSave(
                                    existing?.id ?: 0L,
                                    trimmedName,
                                    limit,
                                    thresholdPct,
                                    selectedColorHex,
                                    selectedIconKey
                                )
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_budget_button")
                ) {
                    Text(if (existing == null) stringResource(R.string.create_budget) else stringResource(R.string.save_changes))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseSheet(
    categories: List<CategoryProgressUi>,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onCreateCategoryFirst: () -> Unit,
    onMakeRecurringInstead: () -> Unit,
    onSave: (categoryId: Long, amountDisplay: Double, merchantOrNote: String, timestampMillis: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var selectedCatId by remember(categories) { mutableStateOf(categories.firstOrNull()?.category?.id) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var daysAgo by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val closeDesc = stringResource(R.string.close)
    val errInvalidAmount = stringResource(R.string.error_invalid_amount)
    val errNeedCategory = stringResource(R.string.need_category_first)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.log_monthly_expense), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            if (categories.isEmpty()) {
                Text(
                    text = errNeedCategory,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Button(
                    onClick = {
                        onDismiss()
                        onCreateCategoryFirst()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.create_budget_category))
                }
            } else {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text(stringResource(R.string.amount_label, displayCurrency.code)) },
                    prefix = { Text("${displayCurrency.symbol} ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )

                Text(stringResource(R.string.budget_category_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { catUi ->
                        val selected = selectedCatId == catUi.category.id
                        val remStr = CurrencyUtils.formatUsdAsDisplay(catUi.remainingUsd, displayCurrency, ratesPerUsd, showDecimals = false)
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCatId = catUi.category.id },
                            label = { Text("${catUi.category.name} (${stringResource(R.string.amount_left, remStr)})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryContainer,
                                selectedLabelColor = colors.primary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(stringResource(R.string.merchant_note_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0 to stringResource(R.string.today),
                            1 to stringResource(R.string.yesterday),
                            2 to stringResource(R.string.two_days_ago)
                        ).forEach { (d, label) ->
                            FilterChip(
                                selected = daysAgo == d,
                                onClick = { daysAgo = d },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                TextButton(
                    onClick = {
                        onDismiss()
                        onMakeRecurringInstead()
                    },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.or_recurring_cost))
                }

                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
                }

                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        val catId = selectedCatId
                        when {
                            catId == null -> errorMsg = errNeedCategory
                            amt == null || amt <= 0.0 -> errorMsg = errInvalidAmount
                            else -> {
                                val ts = System.currentTimeMillis() - (daysAgo * 86_400_000L)
                                onSave(catId, amt, noteText.trim(), ts)
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_expense_button")
                ) {
                    Text(stringResource(R.string.save_expense))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExactPaymentDateDropdown(
    selectedDateMillis: Long?,
    onDateSelected: (Long?) -> Unit,
    label: String,
    allowClear: Boolean = false,
    testTag: String = "payment_date_dropdown"
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    var showCalendarDialog by remember { mutableStateOf(false) }

    val dateOptions = remember {
        val list = mutableListOf<Pair<Int, Long>>()
        val cal = Calendar.getInstance()
        for (offset in 0..30) {
            val itemCal = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            list.add(offset to itemCal.timeInMillis)
        }
        list
    }

    val displayText = selectedDateMillis?.let { DateUtils.formatExactDate(it) }
        ?: stringResource(R.string.no_date_selected)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .semantics { role = Role.DropdownList }
                .clickable { expanded = !expanded }
                .testTag(testTag)
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                enabled = false,
                singleLine = true,
                label = { Text(label) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = label
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Rounded.KeyboardArrowUp
                        } else {
                            Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = label
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = colors.onSurface,
                    disabledBorderColor = if (expanded) colors.primary else colors.outline,
                    disabledLabelColor = if (expanded) colors.primary else colors.onSurfaceVariant,
                    disabledLeadingIconColor = if (expanded) colors.primary else colors.onSurfaceVariant,
                    disabledTrailingIconColor = if (expanded) colors.primary else colors.onSurfaceVariant,
                    disabledContainerColor = Color.Transparent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                expanded = false
                                showCalendarDialog = true
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.pick_custom_date),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.primary
                        )
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))

                    if (allowClear && selectedDateMillis != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    onDateSelected(null)
                                    expanded = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.clear_scheduled_date),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
                    }

                    dateOptions.forEachIndexed { index, (offset, millis) ->
                        val formatted = DateUtils.formatExactDate(millis)
                        val optionLabel = when (offset) {
                            0 -> "${stringResource(R.string.today)} · $formatted"
                            1 -> "${stringResource(R.string.tomorrow)} · $formatted"
                            else -> formatted
                        }
                        val isSelected = selectedDateMillis != null &&
                            DateUtils.dateKeyForMillis(selectedDateMillis) == DateUtils.dateKeyForMillis(millis)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(
                                    if (isSelected) colors.primaryContainer.copy(alpha = 0.35f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    onDateSelected(millis)
                                    expanded = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = optionLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) colors.primary else colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.primary
                                )
                            }
                        }
                        if (index < dateOptions.lastIndex) {
                            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }
    }

    if (showCalendarDialog) {
        val initialUtcMillis = remember(selectedDateMillis) {
            val base = selectedDateMillis ?: System.currentTimeMillis()
            val localCal = Calendar.getInstance().apply { timeInMillis = base }
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localCal.get(Calendar.YEAR),
                    localCal.get(Calendar.MONTH),
                    localCal.get(Calendar.DAY_OF_MONTH)
                )
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showCalendarDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val utcMillis = datePickerState.selectedDateMillis
                        if (utcMillis != null) {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    9,
                                    0,
                                    0
                                )
                                set(Calendar.MILLISECOND, 0)
                            }
                            onDateSelected(localCal.timeInMillis)
                        }
                        showCalendarDialog = false
                    }
                ) {
                    Text(stringResource(R.string.confirm_date))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalendarDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun CurrencyDropdownField(
    selectedCurrencyCode: String,
    onCurrencySelected: (SupportedCurrency) -> Unit,
    label: String,
    testTag: String = "currency_dropdown"
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val selectedCurrency = SupportedCurrency.fromCode(selectedCurrencyCode)
    val displayText = "${selectedCurrency.code} (${selectedCurrency.symbol.trim()}) · ${selectedCurrency.localizedName(context)}"

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .semantics { role = Role.DropdownList }
                .clickable { expanded = !expanded }
                .testTag(testTag)
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                enabled = false,
                singleLine = true,
                label = { Text(label) },
                trailingIcon = {
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Rounded.KeyboardArrowUp
                        } else {
                            Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = label
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = colors.onSurface,
                    disabledBorderColor = if (expanded) colors.primary else colors.outline,
                    disabledLabelColor = if (expanded) colors.primary else colors.onSurfaceVariant,
                    disabledTrailingIconColor = if (expanded) colors.primary else colors.onSurfaceVariant,
                    disabledContainerColor = Color.Transparent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    SupportedCurrency.entries.forEachIndexed { index, curr ->
                        val isSelected = curr.code.equals(selectedCurrency.code, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(
                                    if (isSelected) colors.primaryContainer.copy(alpha = 0.35f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    onCurrencySelected(curr)
                                    expanded = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${curr.symbol.trim()}  ${curr.code} · ${curr.localizedName(context)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) colors.primary else colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.primary
                                )
                            }
                        }
                        if (index < SupportedCurrency.entries.lastIndex) {
                            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditRecurringExpenseSheet(
    existing: RecurringExpenseEntity?,
    categories: List<CategoryProgressUi>,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onCreateCategoryFirst: () -> Unit,
    onSave: (id: Long, categoryId: Long, amountDisplay: Double, merchantOrNote: String, frequency: String, nextDueDateMillis: Long, isActive: Boolean) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var selectedCatId by remember(categories, existing) {
        mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.category?.id)
    }
    var amountText by remember {
        mutableStateOf(
            existing?.let {
                String.format(Locale.US, "%.2f", CurrencyUtils.toDisplay(it.amountUsd, displayCurrency, ratesPerUsd))
            } ?: ""
        )
    }
    var noteText by remember { mutableStateOf(existing?.merchantOrNote ?: "") }
    var frequency by remember { mutableStateOf(existing?.frequency ?: RecurringExpenseEntity.FREQ_MONTHLY) }
    var selectedDateMillis by remember {
        mutableStateOf(existing?.nextDueDateMillis ?: System.currentTimeMillis())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val closeDesc = stringResource(R.string.close)
    val errEmptyName = stringResource(R.string.error_empty_name)
    val errInvalidAmount = stringResource(R.string.error_invalid_amount)
    val errNeedCategory = stringResource(R.string.need_category_first)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) stringResource(R.string.new_recurring_cost) else stringResource(R.string.edit_recurring_cost),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            if (categories.isEmpty()) {
                Text(
                    text = errNeedCategory,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Button(
                    onClick = {
                        onDismiss()
                        onCreateCategoryFirst()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.create_budget_category))
                }
            } else {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it; errorMsg = null },
                    label = { Text(stringResource(R.string.recurring_name_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_name_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text(stringResource(R.string.amount_label, displayCurrency.code)) },
                    prefix = { Text("${displayCurrency.symbol} ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_amount_input")
                )

                Text(stringResource(R.string.category_short), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { catUi ->
                        val selected = selectedCatId == catUi.category.id
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCatId = catUi.category.id },
                            label = { Text(catUi.category.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryContainer,
                                selectedLabelColor = colors.primary
                            )
                        )
                    }
                }

                Text(stringResource(R.string.frequency_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        RecurringExpenseEntity.FREQ_WEEKLY to stringResource(R.string.freq_weekly),
                        RecurringExpenseEntity.FREQ_BIWEEKLY to stringResource(R.string.freq_biweekly),
                        RecurringExpenseEntity.FREQ_MONTHLY to stringResource(R.string.freq_monthly),
                        RecurringExpenseEntity.FREQ_YEARLY to stringResource(R.string.freq_yearly)
                    ).forEach { (freq, label) ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryContainer,
                                selectedLabelColor = colors.primary
                            )
                        )
                    }
                }

                ExactPaymentDateDropdown(
                    selectedDateMillis = selectedDateMillis,
                    onDateSelected = { millis ->
                        if (millis != null) selectedDateMillis = millis
                    },
                    label = stringResource(R.string.exact_payment_date_label),
                    allowClear = false,
                    testTag = "recurring_date_dropdown"
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (existing != null && onDelete != null) {
                        OutlinedButton(
                            onClick = {
                                onDelete(existing.id)
                                onDismiss()
                            },
                            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.clear_data))
                        }
                    }
                    Button(
                        onClick = {
                            val trimmed = noteText.trim()
                            val amt = amountText.toDoubleOrNull()
                            val catId = selectedCatId
                            when {
                                trimmed.isEmpty() -> errorMsg = errEmptyName
                                catId == null -> errorMsg = errNeedCategory
                                amt == null || amt <= 0.0 -> errorMsg = errInvalidAmount
                                else -> {
                                    onSave(
                                        existing?.id ?: 0L,
                                        catId,
                                        amt,
                                        trimmed,
                                        frequency,
                                        selectedDateMillis,
                                        existing?.isActive ?: true
                                    )
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_recurring_button")
                    ) {
                        Text(if (existing == null) stringResource(R.string.automate_cost) else stringResource(R.string.save_changes))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditGoalSheet(
    existing: SavingsGoalEntity?,
    debtAccounts: List<WealthAccountEntity>,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onSave: (
        id: Long,
        title: String,
        targetDisplay: Double,
        currentDisplay: Double,
        targetDateMillis: Long?,
        colorHex: Long,
        iconKey: String,
        isDebtPayoff: Boolean,
        linkedDebtId: Long?,
        paymentAmountDisplay: Double
    ) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var isDebtPayoff by remember { mutableStateOf(existing?.isDebtPayoff ?: false) }
    var linkedDebtId by remember { mutableStateOf(existing?.linkedDebtId) }
    var debtMenuExpanded by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var targetText by remember {
        mutableStateOf(
            existing?.let {
                String.format(Locale.US, "%.2f", CurrencyUtils.toDisplay(it.targetAmountUsd, displayCurrency, ratesPerUsd))
            } ?: ""
        )
    }
    var currentText by remember {
        mutableStateOf(
            existing?.let {
                String.format(Locale.US, "%.2f", CurrencyUtils.toDisplay(it.currentAmountUsd, displayCurrency, ratesPerUsd))
            } ?: "0"
        )
    }
    var paymentAmountText by remember {
        mutableStateOf(
            existing?.takeIf { it.paymentAmountUsd > 0.0 }?.let {
                String.format(Locale.US, "%.2f", CurrencyUtils.toDisplay(it.paymentAmountUsd, displayCurrency, ratesPerUsd))
            } ?: ""
        )
    }
    var targetDateMillis by remember { mutableStateOf(existing?.targetDateMillis) }
    var selectedColorHex by remember {
        mutableStateOf(existing?.accentColorHex ?: ChartPalette.first().toArgb().toLong() and 0xFFFFFFFFL)
    }
    var selectedIconKey by remember { mutableStateOf(existing?.iconKey ?: "savings") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val closeDesc = stringResource(R.string.close)
    val errEmptyName = stringResource(R.string.error_empty_name)
    val errInvalidAmount = stringResource(R.string.error_invalid_amount)
    val payoffPrefix = stringResource(R.string.payoff_goal_prefix)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) stringResource(R.string.new_savings_goal) else stringResource(R.string.edit_savings_goal),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isDebtPayoff,
                    onClick = {
                        isDebtPayoff = false
                        linkedDebtId = null
                    },
                    label = { Text(stringResource(R.string.goal_type_savings)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primaryContainer,
                        selectedLabelColor = colors.primary
                    ),
                    modifier = Modifier.testTag("goal_type_savings_chip")
                )
                FilterChip(
                    selected = isDebtPayoff,
                    onClick = {
                        isDebtPayoff = true
                        if (selectedIconKey == "savings") selectedIconKey = "housing"
                    },
                    label = { Text(stringResource(R.string.goal_type_debt_payoff)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.errorContainer,
                        selectedLabelColor = colors.error
                    ),
                    modifier = Modifier.testTag("goal_type_debt_payoff_chip")
                )
            }

            if (isDebtPayoff && debtAccounts.isNotEmpty()) {
                val selectedDebt = debtAccounts.firstOrNull { it.id == linkedDebtId }
                val customDebtLabel = stringResource(R.string.custom_debt_goal)
                val dropdownLabel = if (selectedDebt != null) {
                    "${selectedDebt.name} (${CurrencyUtils.formatUsdAsDisplay(selectedDebt.balanceUsd, displayCurrency, ratesPerUsd)})"
                } else {
                    customDebtLabel
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    val linkDebtLabel = stringResource(R.string.link_debt_label)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { role = Role.DropdownList }
                            .clickable { debtMenuExpanded = !debtMenuExpanded }
                            .testTag("goal_linked_debt_dropdown")
                    ) {
                        OutlinedTextField(
                            value = dropdownLabel,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            singleLine = true,
                            label = { Text(linkDebtLabel) },
                            trailingIcon = {
                                Icon(
                                    imageVector = if (debtMenuExpanded) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = linkDebtLabel
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = colors.onSurface,
                                disabledBorderColor = if (debtMenuExpanded) colors.primary else colors.outline,
                                disabledLabelColor = if (debtMenuExpanded) colors.primary else colors.onSurfaceVariant,
                                disabledTrailingIconColor = if (debtMenuExpanded) colors.primary else colors.onSurfaceVariant,
                                disabledContainerColor = Color.Transparent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    AnimatedVisibility(
                        visible = debtMenuExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, colors.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                val customSelected = linkedDebtId == null
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .background(
                                            if (customSelected) colors.primaryContainer.copy(alpha = 0.35f)
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            linkedDebtId = null
                                            debtMenuExpanded = false
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = customDebtLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (customSelected) colors.primary else colors.onSurface
                                    )
                                    if (customSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = colors.primary
                                        )
                                    }
                                }
                                if (debtAccounts.isNotEmpty()) {
                                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
                                }
                                debtAccounts.forEachIndexed { index, debt ->
                                    val debtBalUsd = debt.effectiveBalanceUsd(ratesPerUsd)
                                    val debtPaidUsd = debt.effectiveAlreadyPaidUsd(ratesPerUsd)
                                    val debtPayUsd = debt.effectiveMonthlyPaymentUsd(ratesPerUsd)
                                    val totalGoalUsd = debtBalUsd + debtPaidUsd
                                    val totalGoalDisplay = CurrencyUtils.toDisplay(totalGoalUsd, displayCurrency, ratesPerUsd)
                                    val paidDisplay = CurrencyUtils.toDisplay(debtPaidUsd, displayCurrency, ratesPerUsd)
                                    val payDisplay = CurrencyUtils.toDisplay(debtPayUsd, displayCurrency, ratesPerUsd)
                                    val debtSelected = linkedDebtId == debt.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .background(
                                                if (debtSelected) colors.primaryContainer.copy(alpha = 0.35f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                linkedDebtId = debt.id
                                                title = "$payoffPrefix ${debt.name}"
                                                targetText = String.format(Locale.US, "%.2f", totalGoalDisplay)
                                                currentText = String.format(Locale.US, "%.2f", paidDisplay)
                                                if (debtPayUsd > 0.0) {
                                                    paymentAmountText = String.format(Locale.US, "%.2f", payDisplay)
                                                }
                                                errorMsg = null
                                                debtMenuExpanded = false
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${debt.name} (${CurrencyUtils.formatNativeMoney(debt.nativeBalance, debt.currencyCode)})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (debtSelected) colors.primary else colors.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (debtSelected) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = colors.primary
                                            )
                                        }
                                    }
                                    if (index < debtAccounts.lastIndex) {
                                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorMsg = null },
                label = { Text(stringResource(R.string.goal_name_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_title_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it; errorMsg = null },
                    label = {
                        Text(
                            if (isDebtPayoff) stringResource(R.string.debt_total_target_label, displayCurrency.code)
                            else stringResource(R.string.target_label, displayCurrency.code)
                        )
                    },
                    prefix = { Text("${displayCurrency.symbol} ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("goal_target_input")
                )
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { currentText = it; errorMsg = null },
                    label = {
                        Text(
                            if (isDebtPayoff) stringResource(R.string.paid_so_far_label, displayCurrency.code)
                            else stringResource(R.string.saved_label, displayCurrency.code)
                        )
                    },
                    prefix = { Text("${displayCurrency.symbol} ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("goal_current_input")
                )
            }

            if (isDebtPayoff) {
                OutlinedTextField(
                    value = paymentAmountText,
                    onValueChange = { paymentAmountText = it; errorMsg = null },
                    label = { Text(stringResource(R.string.planned_payment_label, displayCurrency.code)) },
                    prefix = { Text("${displayCurrency.symbol} ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_payment_amount_input")
                )

                val parsedTarget = targetText.toDoubleOrNull() ?: 0.0
                val parsedCurrent = (currentText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                val parsedPay = paymentAmountText.toDoubleOrNull() ?: 0.0
                val remaining = (parsedTarget - parsedCurrent).coerceAtLeast(0.0)
                if (parsedTarget > 0.0 && parsedPay > 0.0) {
                    val count = if (remaining <= 0.0) 0 else ceil(remaining / parsedPay).toInt()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.primaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = if (count == 0) {
                                stringResource(R.string.paid_off_in_full_badge)
                            } else {
                                stringResource(
                                    R.string.payments_needed_preview,
                                    count,
                                    CurrencyUtils.formatMoney(parsedPay, displayCurrency)
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Text(stringResource(R.string.target_horizon), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val now = System.currentTimeMillis()
                FilterChip(
                    selected = targetDateMillis == null,
                    onClick = { targetDateMillis = null },
                    label = { Text(stringResource(R.string.flexible)) }
                )
                listOf(
                    90L to stringResource(R.string.three_months),
                    180L to stringResource(R.string.six_months),
                    365L to stringResource(R.string.one_year),
                    730L to stringResource(R.string.two_years)
                ).forEach { (days, label) ->
                    val candidate = now + days * 86_400_000L
                    FilterChip(
                        selected = targetDateMillis != null && kotlin.math.abs((targetDateMillis ?: 0L) - candidate) < 5 * 86_400_000L,
                        onClick = { targetDateMillis = candidate },
                        label = { Text(label) }
                    )
                }
            }

            Text(stringResource(R.string.icon_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoalIconOptions.forEach { opt ->
                    val selected = selectedIconKey == opt.key
                    Surface(
                        onClick = { selectedIconKey = opt.key },
                        shape = CircleShape,
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline)
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = opt.label,
                                tint = if (selected) colors.primary else colors.onSurface
                            )
                        }
                    }
                }
            }

            if (errorMsg != null) {
                Text(text = errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existing.id)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.clear_data))
                    }
                }
                Button(
                    onClick = {
                        val trimmed = title.trim()
                        val target = targetText.toDoubleOrNull()
                        val current = currentText.toDoubleOrNull() ?: 0.0
                        val payAmt = if (isDebtPayoff && paymentAmountText.isNotBlank()) {
                            paymentAmountText.toDoubleOrNull()
                        } else {
                            0.0
                        }
                        when {
                            trimmed.isEmpty() -> errorMsg = errEmptyName
                            target == null || target <= 0.0 -> errorMsg = errInvalidAmount
                            current < 0.0 -> errorMsg = errInvalidAmount
                            isDebtPayoff && (payAmt == null || payAmt <= 0.0) -> errorMsg = errInvalidAmount
                            else -> {
                                onSave(
                                    existing?.id ?: 0L,
                                    trimmed,
                                    target,
                                    current,
                                    targetDateMillis,
                                    selectedColorHex,
                                    selectedIconKey,
                                    isDebtPayoff,
                                    if (isDebtPayoff) linkedDebtId else null,
                                    payAmt ?: 0.0
                                )
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_goal_button")
                ) {
                    Text(if (existing == null) stringResource(R.string.create_goal) else stringResource(R.string.save_changes))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributeGoalSheet(
    goal: SavingsGoalEntity,
    initialContribute: Boolean,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onConfirm: (deltaDisplay: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var isContribute by remember { mutableStateOf(initialContribute) }
    val currentDisplay = CurrencyUtils.toDisplay(goal.currentAmountUsd, displayCurrency, ratesPerUsd)
    val targetDisplay = CurrencyUtils.toDisplay(goal.targetAmountUsd, displayCurrency, ratesPerUsd)
    val remainingDisplay = (targetDisplay - currentDisplay).coerceAtLeast(0.0)
    val plannedPaymentDisplay = CurrencyUtils.toDisplay(goal.paymentAmountUsd, displayCurrency, ratesPerUsd)
    var amountText by remember(goal.id, initialContribute) {
        mutableStateOf(
            if (initialContribute && goal.isDebtPayoff && plannedPaymentDisplay > 0.0 && remainingDisplay > 0.0) {
                String.format(Locale.US, "%.2f", plannedPaymentDisplay.coerceAtMost(remainingDisplay))
            } else {
                ""
            }
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val errInvalidAmount = stringResource(R.string.error_invalid_amount)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(goal.title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = if (goal.isDebtPayoff) {
                    stringResource(
                        R.string.current_balance_line,
                        CurrencyUtils.formatMoney(remainingDisplay, displayCurrency)
                    )
                } else {
                    stringResource(R.string.current_saved_line, CurrencyUtils.formatMoney(currentDisplay, displayCurrency))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = isContribute,
                    onClick = { isContribute = true; errorMsg = null },
                    label = {
                        Text(
                            if (goal.isDebtPayoff) stringResource(R.string.record_payment_short)
                            else stringResource(R.string.contribute_plus)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primaryContainer,
                        selectedLabelColor = colors.primary
                    )
                )
                FilterChip(
                    selected = !isContribute,
                    onClick = { isContribute = false; errorMsg = null },
                    label = { Text(stringResource(R.string.withdraw_minus)) }
                )
            }

            if (goal.isDebtPayoff && plannedPaymentDisplay > 0.0 && isContribute) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val regular = plannedPaymentDisplay.coerceAtMost(remainingDisplay.coerceAtLeast(plannedPaymentDisplay))
                    OutlinedButton(
                        onClick = {
                            amountText = String.format(Locale.US, "%.2f", regular)
                            errorMsg = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(CurrencyUtils.formatMoney(regular, displayCurrency), maxLines = 1)
                    }
                    if (remainingDisplay > 0.0) {
                        OutlinedButton(
                            onClick = {
                                amountText = String.format(Locale.US, "%.2f", remainingDisplay)
                                errorMsg = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.pay_full_balance), maxLines = 1)
                        }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(50, 100, 250, 500).forEach { preset ->
                        OutlinedButton(
                            onClick = { amountText = preset.toString(); errorMsg = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("${displayCurrency.symbol}$preset", maxLines = 1)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text(stringResource(R.string.amount_label, displayCurrency.code)) },
                prefix = { Text("${displayCurrency.symbol} ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    when {
                        amt == null || amt <= 0.0 -> errorMsg = errInvalidAmount
                        !isContribute && amt > currentDisplay + 0.01 -> errorMsg = errInvalidAmount
                        else -> {
                            onConfirm(if (isContribute) amt else -amt)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (isContribute) stringResource(R.string.add_to_goal) else stringResource(R.string.withdraw_funds))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditHoldingSheet(
    existing: StockHoldingEntity?,
    searchResults: List<TickerSearchResult>,
    isSearching: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSave: (symbol: String, shares: Double, avgCostNative: Double, companyName: String?) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var symbolText by remember { mutableStateOf(existing?.symbol ?: "") }
    var selectedName by remember { mutableStateOf(existing?.companyName) }
    var sharesText by remember {
        mutableStateOf(existing?.shares?.toString() ?: "")
    }
    var costText by remember {
        mutableStateOf(
            existing?.let { String.format(Locale.US, "%.2f", it.averageCostBasisNative) } ?: ""
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val closeDesc = stringResource(R.string.close)
    val errInvalidSymbol = stringResource(R.string.error_invalid_symbol)
    val errInvalidShares = stringResource(R.string.error_invalid_shares)
    val errInvalidAmount = stringResource(R.string.error_invalid_amount)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) stringResource(R.string.add_stock_holding) else stringResource(R.string.edit_ticker, existing.symbol),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            if (existing == null) {
                OutlinedTextField(
                    value = symbolText,
                    onValueChange = {
                        symbolText = it.uppercase()
                        selectedName = null
                        errorMsg = null
                        onSearchQueryChange(it)
                    },
                    label = { Text(stringResource(R.string.search_ticker_label)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search_ticker_label)) },
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holding_symbol_input")
                )

                if (searchResults.isNotEmpty() && selectedName == null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceVariant,
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            searchResults.forEach { res ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            symbolText = res.symbol
                                            selectedName = res.name
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = res.symbol,
                                            style = NumericTextStyles.figureMedium,
                                            color = colors.primary
                                        )
                                        Text(
                                            text = res.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = res.exchange,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = sharesText,
                    onValueChange = { sharesText = it; errorMsg = null },
                    label = { Text(stringResource(R.string.shares_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("holding_shares_input")
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it; errorMsg = null },
                    label = { Text(stringResource(R.string.avg_cost_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("holding_cost_input")
                )
            }

            Text(
                text = stringResource(R.string.yahoo_sync_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existing.id)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.clear_data))
                    }
                }
                Button(
                    onClick = {
                        val sym = symbolText.trim().uppercase()
                        val shares = sharesText.toDoubleOrNull()
                        val cost = costText.toDoubleOrNull()
                        when {
                            sym.isEmpty() -> errorMsg = errInvalidSymbol
                            shares == null || shares <= 0.0 -> errorMsg = errInvalidShares
                            cost == null || cost < 0.0 -> errorMsg = errInvalidAmount
                            else -> {
                                onSave(sym, shares, cost, selectedName)
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_holding_button")
                ) {
                    Text(if (existing == null) stringResource(R.string.fetch_quote_save) else stringResource(R.string.update_holding))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageAccountsSheet(
    accounts: List<WealthAccountEntity>,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onSaveAccount: (
        id: Long,
        name: String,
        type: String,
        balanceNative: Double,
        currencyCode: String,
        alreadyPaidNative: Double,
        monthlyPaymentNative: Double
    ) -> Unit,
    onDeleteAccount: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var editingAccount by remember { mutableStateOf<WealthAccountEntity?>(null) }
    var nameText by remember { mutableStateOf("") }
    var balanceText by remember { mutableStateOf("") }
    var alreadyPaidText by remember { mutableStateOf("") }
    var paymentText by remember { mutableStateOf("") }
    var accountCurrencyCode by remember { mutableStateOf(displayCurrency.code) }
    var accountType by remember { mutableStateOf(WealthAccountEntity.TYPE_ASSET_CASH) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedAccountCurrency = SupportedCurrency.fromCode(accountCurrencyCode)
    val closeDesc = stringResource(R.string.close)
    val errEmptyName = stringResource(R.string.error_empty_name)
    val errInvalidAmount = stringResource(R.string.error_invalid_amount)

    fun resetForm() {
        editingAccount = null
        nameText = ""
        balanceText = ""
        alreadyPaidText = ""
        paymentText = ""
        accountCurrencyCode = displayCurrency.code
        errorMsg = null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.cash_assets_liabilities), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            Text(
                text = stringResource(R.string.accounts_net_worth_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = accountType == WealthAccountEntity.TYPE_ASSET_CASH,
                    onClick = { accountType = WealthAccountEntity.TYPE_ASSET_CASH },
                    label = { Text(stringResource(R.string.cash_asset_plus)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primaryContainer,
                        selectedLabelColor = colors.primary
                    )
                )
                FilterChip(
                    selected = accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT,
                    onClick = { accountType = WealthAccountEntity.TYPE_LIABILITY_DEBT },
                    label = { Text(stringResource(R.string.debt_liability_minus)) }
                )
            }

            if (accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT) {
                val debtPresets = listOf(
                    stringResource(R.string.preset_mortgage),
                    stringResource(R.string.preset_car_loan),
                    stringResource(R.string.preset_student_loan),
                    stringResource(R.string.preset_credit_card),
                    stringResource(R.string.preset_personal_loan)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    debtPresets.forEach { preset ->
                        FilterChip(
                            selected = nameText.equals(preset, ignoreCase = true),
                            onClick = { nameText = preset; errorMsg = null },
                            label = { Text(preset) }
                        )
                    }
                }
            }

            CurrencyDropdownField(
                selectedCurrencyCode = accountCurrencyCode,
                onCurrencySelected = { accountCurrencyCode = it.code },
                label = stringResource(R.string.account_currency_label),
                testTag = "account_currency_dropdown"
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it; errorMsg = null },
                    label = { Text(stringResource(R.string.account_name_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("account_name_input")
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it; errorMsg = null },
                    label = { Text("${stringResource(R.string.balance_label)} (${selectedAccountCurrency.code})") },
                    prefix = { Text(selectedAccountCurrency.symbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("account_balance_input")
                )
            }

            if (accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = alreadyPaidText,
                        onValueChange = { alreadyPaidText = it; errorMsg = null },
                        label = { Text(stringResource(R.string.already_paid_label, selectedAccountCurrency.code)) },
                        prefix = { Text(selectedAccountCurrency.symbol) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paymentText,
                        onValueChange = { paymentText = it; errorMsg = null },
                        label = { Text(stringResource(R.string.monthly_payment_label, selectedAccountCurrency.code)) },
                        prefix = { Text(selectedAccountCurrency.symbol) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (errorMsg != null) {
                Text(errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editingAccount != null) {
                    OutlinedButton(
                        onClick = { resetForm() },
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
                Button(
                    onClick = {
                        val trimmed = nameText.trim()
                        val bal = balanceText.toDoubleOrNull()
                        val parsedPaid = if (accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT && alreadyPaidText.isNotBlank()) {
                            alreadyPaidText.toDoubleOrNull()
                        } else {
                            0.0
                        }
                        val parsedPayment = if (accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT && paymentText.isNotBlank()) {
                            paymentText.toDoubleOrNull()
                        } else {
                            0.0
                        }
                        when {
                            trimmed.isEmpty() -> errorMsg = errEmptyName
                            bal == null || bal < 0.0 -> errorMsg = errInvalidAmount
                            parsedPaid == null || parsedPaid < 0.0 -> errorMsg = errInvalidAmount
                            parsedPayment == null || parsedPayment < 0.0 -> errorMsg = errInvalidAmount
                            else -> {
                                onSaveAccount(
                                    editingAccount?.id ?: 0L,
                                    trimmed,
                                    accountType,
                                    bal,
                                    selectedAccountCurrency.code,
                                    parsedPaid,
                                    parsedPayment
                                )
                                resetForm()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_account_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (editingAccount == null) stringResource(R.string.add_account)
                        else stringResource(R.string.update_account)
                    )
                }
            }

            if (accounts.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.edit_account_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { acct ->
                        val isDebt = acct.accountType == WealthAccountEntity.TYPE_LIABILITY_DEBT
                        val isEditingThis = editingAccount?.id == acct.id
                        val nativeStr = CurrencyUtils.formatNativeMoney(acct.nativeBalance, acct.currencyCode)
                        val balUsd = acct.effectiveBalanceUsd(ratesPerUsd)
                        val convertedStr = CurrencyUtils.formatUsdAsDisplay(balUsd, displayCurrency, ratesPerUsd)
                        val showsConverted = !acct.currencyCode.equals(displayCurrency.code, ignoreCase = true)

                        Surface(
                            onClick = {
                                editingAccount = acct
                                nameText = acct.name
                                accountType = acct.accountType
                                accountCurrencyCode = acct.currencyCode
                                balanceText = String.format(Locale.US, "%.2f", acct.nativeBalance)
                                alreadyPaidText = if (acct.nativeAlreadyPaid > 0.0) {
                                    String.format(Locale.US, "%.2f", acct.nativeAlreadyPaid)
                                } else ""
                                paymentText = if (acct.nativeMonthlyPayment > 0.0) {
                                    String.format(Locale.US, "%.2f", acct.nativeMonthlyPayment)
                                } else ""
                                errorMsg = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isEditingThis) colors.primaryContainer.copy(alpha = 0.4f) else colors.surfaceVariant,
                            border = BorderStroke(1.dp, if (isEditingThis) colors.primary else colors.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = acct.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.onSurface
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.surface
                                        ) {
                                            Text(
                                                text = acct.currencyCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    val subText = if (isDebt && acct.nativeMonthlyPayment > 0.0) {
                                        stringResource(
                                            R.string.payment_per_month,
                                            CurrencyUtils.formatNativeMoney(acct.nativeMonthlyPayment, acct.currencyCode)
                                        )
                                    } else if (isDebt) {
                                        stringResource(R.string.liability)
                                    } else {
                                        stringResource(R.string.cash_asset)
                                    }
                                    Text(
                                        text = subText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDebt) colors.error else colors.secondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${if (isDebt) "-" else ""}$nativeStr",
                                        style = NumericTextStyles.figureMedium,
                                        color = if (isDebt) colors.error else colors.primary
                                    )
                                    if (showsConverted) {
                                        Text(
                                            text = stringResource(R.string.approx_display_equivalent, convertedStr),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (editingAccount?.id == acct.id) resetForm()
                                        onDeleteAccount(acct.id)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.clear_data),
                                        tint = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditIncomeSheet(
    existing: IncomeEntity?,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onSave: (id: Long, sourceName: String, amountDisplay: Double, timestampMillis: Long) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val initialAmount = existing?.let {
        CurrencyUtils.toDisplay(it.amountUsd, displayCurrency, ratesPerUsd)
    }
    var sourceText by remember { mutableStateOf(existing?.sourceName ?: "") }
    var amountText by remember {
        mutableStateOf(
            if (initialAmount != null) String.format(Locale.US, "%.2f", initialAmount) else ""
        )
    }
    var daysAgo by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val closeDesc = stringResource(R.string.close)
    val errEmptyName = stringResource(R.string.error_empty_name)
    val errInvalidAmount = stringResource(R.string.error_invalid_amount)
    val presets = listOf(
        stringResource(R.string.preset_salary),
        stringResource(R.string.preset_freelance),
        stringResource(R.string.preset_bonus),
        stringResource(R.string.preset_dividends)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) stringResource(R.string.add_income) else stringResource(R.string.edit_income),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            if (existing == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = sourceText.equals(preset, ignoreCase = true),
                            onClick = { sourceText = preset; errorMsg = null },
                            label = { Text(preset) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryContainer,
                                selectedLabelColor = colors.primary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = sourceText,
                onValueChange = { sourceText = it; errorMsg = null },
                label = { Text(stringResource(R.string.income_source_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("income_source_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text(stringResource(R.string.amount_label, displayCurrency.code)) },
                prefix = { Text("${displayCurrency.symbol} ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("income_amount_input")
            )

            if (existing == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to stringResource(R.string.today),
                        1 to stringResource(R.string.yesterday),
                        2 to stringResource(R.string.two_days_ago)
                    ).forEach { (d, label) ->
                        FilterChip(
                            selected = daysAgo == d,
                            onClick = { daysAgo = d },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (errorMsg != null) {
                Text(text = errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existing.id)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.clear_data))
                    }
                }
                Button(
                    onClick = {
                        val trimmedSource = sourceText.trim()
                        val amt = amountText.toDoubleOrNull()
                        when {
                            trimmedSource.isEmpty() -> errorMsg = errEmptyName
                            amt == null || amt <= 0.0 -> errorMsg = errInvalidAmount
                            else -> {
                                val ts = existing?.timestampMillis ?: (System.currentTimeMillis() - (daysAgo * 86_400_000L))
                                onSave(existing?.id ?: 0L, trimmedSource, amt, ts)
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_income_button")
                ) {
                    Text(if (existing == null) stringResource(R.string.save_income) else stringResource(R.string.save_changes))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditDebtSheet(
    existing: WealthAccountEntity?,
    hasLinkedGoal: Boolean = false,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onSave: (
        id: Long,
        name: String,
        balanceNative: Double,
        currencyCode: String,
        alreadyPaidNative: Double,
        monthlyPaymentNative: Double,
        paymentFrequency: String,
        nextPaymentDateMillis: Long?,
        alsoTrackInGoals: Boolean
    ) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var selectedCurrencyCode by remember(existing?.id) {
        mutableStateOf(existing?.currencyCode ?: displayCurrency.code)
    }
    val selectedCurrency = SupportedCurrency.fromCode(selectedCurrencyCode)

    var nameText by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var balanceText by remember(existing?.id) {
        mutableStateOf(
            existing?.let { String.format(Locale.US, "%.2f", it.nativeBalance) } ?: ""
        )
    }
    var alreadyPaidText by remember(existing?.id) {
        mutableStateOf(
            existing?.takeIf { it.nativeAlreadyPaid > 0.0 }?.let {
                String.format(Locale.US, "%.2f", it.nativeAlreadyPaid)
            } ?: ""
        )
    }
    var paymentText by remember(existing?.id) {
        mutableStateOf(
            existing?.takeIf { it.nativeMonthlyPayment > 0.0 }?.let {
                String.format(Locale.US, "%.2f", it.nativeMonthlyPayment)
            } ?: ""
        )
    }
    var paymentFrequency by remember(existing?.id) {
        mutableStateOf(existing?.paymentFrequency ?: WealthAccountEntity.FREQ_MONTHLY)
    }
    var nextPaymentDateMillis by remember(existing?.id) {
        mutableStateOf(existing?.nextPaymentDateMillis)
    }
    var alsoTrackInGoals by remember(existing?.id, hasLinkedGoal) {
        mutableStateOf(hasLinkedGoal)
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val closeDesc = stringResource(R.string.close)
    val errEmptyName = stringResource(R.string.error_empty_name)
    val errInvalidAmount = stringResource(R.string.error_invalid_amount)
    val presets = listOf(
        stringResource(R.string.preset_mortgage),
        stringResource(R.string.preset_car_loan),
        stringResource(R.string.preset_student_loan),
        stringResource(R.string.preset_credit_card),
        stringResource(R.string.preset_personal_loan),
        stringResource(R.string.preset_other_debt)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) stringResource(R.string.add_debt_title) else stringResource(R.string.edit_debt_title),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            if (existing == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = nameText.equals(preset, ignoreCase = true),
                            onClick = { nameText = preset; errorMsg = null },
                            label = { Text(preset) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.errorContainer,
                                selectedLabelColor = colors.error
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = nameText,
                onValueChange = { nameText = it; errorMsg = null },
                label = { Text(stringResource(R.string.debt_name_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debt_name_input")
            )

            CurrencyDropdownField(
                selectedCurrencyCode = selectedCurrencyCode,
                onCurrencySelected = { selectedCurrencyCode = it.code },
                label = stringResource(R.string.debt_currency_label),
                testTag = "debt_currency_dropdown"
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it; errorMsg = null },
                    label = { Text(stringResource(R.string.remaining_balance_label, selectedCurrency.code)) },
                    prefix = { Text("${selectedCurrency.symbol} ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("debt_balance_input")
                )
                OutlinedTextField(
                    value = alreadyPaidText,
                    onValueChange = { alreadyPaidText = it; errorMsg = null },
                    label = { Text(stringResource(R.string.already_paid_label, selectedCurrency.code)) },
                    prefix = { Text("${selectedCurrency.symbol} ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("debt_already_paid_input")
                )
            }

            val parsedBal = (balanceText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
            val parsedPaid = (alreadyPaidText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
            if (parsedPaid > 0.0 && (parsedBal + parsedPaid) > 0.0) {
                val totalAmt = parsedBal + parsedPaid
                val pct = ((parsedPaid / totalAmt) * 100.0).roundToInt().coerceIn(0, 100)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = stringResource(
                            R.string.paid_progress_summary,
                            CurrencyUtils.formatMoney(parsedPaid, selectedCurrency),
                            CurrencyUtils.formatMoney(totalAmt, selectedCurrency),
                            pct
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            OutlinedTextField(
                value = paymentText,
                onValueChange = { paymentText = it; errorMsg = null },
                label = { Text(stringResource(R.string.debt_payment_amount_label, selectedCurrency.code)) },
                prefix = { Text("${selectedCurrency.symbol} ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debt_payment_input")
            )

            Text(
                text = stringResource(R.string.frequency_label),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    WealthAccountEntity.FREQ_WEEKLY to stringResource(R.string.freq_weekly),
                    WealthAccountEntity.FREQ_BIWEEKLY to stringResource(R.string.freq_biweekly),
                    WealthAccountEntity.FREQ_MONTHLY to stringResource(R.string.freq_monthly)
                ).forEach { (freq, label) ->
                    FilterChip(
                        selected = paymentFrequency == freq,
                        onClick = { paymentFrequency = freq },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primaryContainer,
                            selectedLabelColor = colors.primary
                        ),
                        modifier = Modifier.testTag("debt_freq_${freq.lowercase()}")
                    )
                }
            }

            ExactPaymentDateDropdown(
                selectedDateMillis = nextPaymentDateMillis,
                onDateSelected = { nextPaymentDateMillis = it },
                label = stringResource(R.string.exact_payment_date_label),
                allowClear = true,
                testTag = "debt_payment_date_dropdown"
            )

            if (hasLinkedGoal) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.synced_with_savings_goals),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.also_track_debt_in_goals),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = alsoTrackInGoals,
                        onCheckedChange = { alsoTrackInGoals = it },
                        modifier = Modifier.testTag("debt_track_in_goals_switch")
                    )
                }
            }

            if (errorMsg != null) {
                Text(text = errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existing.id)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.clear_data))
                    }
                }
                Button(
                    onClick = {
                        val trimmedName = nameText.trim()
                        val bal = balanceText.toDoubleOrNull()
                        val paid = if (alreadyPaidText.isBlank()) 0.0 else alreadyPaidText.toDoubleOrNull()
                        val pay = if (paymentText.isBlank()) 0.0 else paymentText.toDoubleOrNull()
                        when {
                            trimmedName.isEmpty() -> errorMsg = errEmptyName
                            bal == null || (if (existing == null) bal <= 0.0 else bal < 0.0) -> errorMsg = errInvalidAmount
                            paid == null || paid < 0.0 -> errorMsg = errInvalidAmount
                            pay == null || pay < 0.0 -> errorMsg = errInvalidAmount
                            else -> {
                                onSave(
                                    existing?.id ?: 0L,
                                    trimmedName,
                                    bal,
                                    selectedCurrency.code,
                                    paid,
                                    pay,
                                    paymentFrequency,
                                    nextPaymentDateMillis,
                                    alsoTrackInGoals
                                )
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_debt_button")
                ) {
                    Text(if (existing == null) stringResource(R.string.save_debt) else stringResource(R.string.save_changes))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayDebtSheet(
    debt: WealthAccountEntity,
    categories: List<CategoryProgressUi>,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onConfirm: (paymentInDebtCurrency: Double, logAsExpenseCategoryId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val debtCurrency = SupportedCurrency.fromCode(debt.currencyCode)
    val balanceNative = debt.nativeBalance
    val scheduledNative = debt.nativeMonthlyPayment
    var amountText by remember(debt.id) {
        mutableStateOf(
            if (scheduledNative > 0.0 && balanceNative > 0.0) {
                String.format(Locale.US, "%.2f", scheduledNative.coerceAtMost(balanceNative))
            } else if (scheduledNative > 0.0) {
                String.format(Locale.US, "%.2f", scheduledNative)
            } else {
                ""
            }
        )
    }
    var logAsExpense by remember { mutableStateOf(false) }
    var selectedCatId by remember(categories) { mutableStateOf(categories.firstOrNull()?.category?.id) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val closeDesc = stringResource(R.string.close)
    val errInvalidAmount = stringResource(R.string.error_invalid_amount)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.make_payment_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${debt.name} · ${stringResource(R.string.current_balance_line, CurrencyUtils.formatMoney(balanceNative, debtCurrency))}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (scheduledNative > 0.0) {
                    val regular = if (balanceNative > 0.0) scheduledNative.coerceAtMost(balanceNative) else scheduledNative
                    FilterChip(
                        selected = amountText == String.format(Locale.US, "%.2f", regular),
                        onClick = {
                            amountText = String.format(Locale.US, "%.2f", regular)
                            errorMsg = null
                        },
                        label = { Text(CurrencyUtils.formatMoney(regular, debtCurrency)) }
                    )
                    val doublePay = (scheduledNative * 2.0).let { if (balanceNative > 0.0) it.coerceAtMost(balanceNative) else it }
                    if (doublePay > regular) {
                        FilterChip(
                            selected = amountText == String.format(Locale.US, "%.2f", doublePay),
                            onClick = {
                                amountText = String.format(Locale.US, "%.2f", doublePay)
                                errorMsg = null
                            },
                            label = { Text("2× (${CurrencyUtils.formatMoney(doublePay, debtCurrency)})") }
                        )
                    }
                } else if (balanceNative > 0.0) {
                    listOf(0.10, 0.25).forEach { pct ->
                        val amt = balanceNative * pct
                        FilterChip(
                            selected = amountText == String.format(Locale.US, "%.2f", amt),
                            onClick = {
                                amountText = String.format(Locale.US, "%.2f", amt)
                                errorMsg = null
                            },
                            label = { Text("${(pct * 100).roundToInt()}%") }
                        )
                    }
                }
                if (balanceNative > 0.0) {
                    FilterChip(
                        selected = amountText == String.format(Locale.US, "%.2f", balanceNative),
                        onClick = {
                            amountText = String.format(Locale.US, "%.2f", balanceNative)
                            errorMsg = null
                        },
                        label = { Text(stringResource(R.string.pay_full_balance)) }
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text(stringResource(R.string.payment_amount_label, debtCurrency.code)) },
                prefix = { Text("${debtCurrency.symbol} ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pay_debt_amount_input")
            )

            val parsedPay = amountText.toDoubleOrNull() ?: 0.0
            if (!debtCurrency.code.equals(displayCurrency.code, ignoreCase = true) && parsedPay > 0.0) {
                val usdEquiv = CurrencyUtils.nativeToUsd(parsedPay, debtCurrency.code, ratesPerUsd)
                val dispStr = CurrencyUtils.formatUsdAsDisplay(usdEquiv, displayCurrency, ratesPerUsd)
                Text(
                    text = stringResource(R.string.approx_display_equivalent, dispStr),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            if (categories.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.log_as_budget_expense),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = logAsExpense,
                        onCheckedChange = { logAsExpense = it }
                    )
                }

                if (logAsExpense) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { catUi ->
                            FilterChip(
                                selected = selectedCatId == catUi.category.id,
                                onClick = { selectedCatId = catUi.category.id },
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

            if (errorMsg != null) {
                Text(text = errorMsg!!, color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errorMsg = errInvalidAmount
                    } else {
                        onConfirm(amt, if (logAsExpense) selectedCatId else null)
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_debt_payment_button")
            ) {
                Text(stringResource(R.string.confirm_payment))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickOverviewWidgetSheet(
    enabledWidgets: List<OverviewWidget>,
    onToggleWidget: (OverviewWidget) -> Unit,
    onResetToDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val closeDesc = stringResource(R.string.close)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pick_widget_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = stringResource(R.string.pick_widget_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = closeDesc)
                }
            }

            // Standard always-on Total Net Worth card indicator
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.total_net_worth),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface
                        )
                        Text(
                            text = stringResource(R.string.widget_standard_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.primary
                    )
                }
            }

            OverviewWidget.entries.forEach { widget ->
                val isSelected = enabledWidgets.contains(widget)
                val (titleRes, subRes, icon) = when (widget) {
                    OverviewWidget.MONTHLY_INCOME -> Triple(
                        R.string.widget_monthly_income_title,
                        R.string.widget_monthly_income_sub,
                        Icons.Rounded.AccountBalanceWallet
                    )
                    OverviewWidget.MONTHLY_BUDGET -> Triple(
                        R.string.widget_monthly_budget_title,
                        R.string.widget_monthly_budget_sub,
                        Icons.Rounded.PieChart
                    )
                    OverviewWidget.BUDGET_ALERTS -> Triple(
                        R.string.widget_budget_alerts_title,
                        R.string.widget_budget_alerts_sub,
                        Icons.Rounded.NotificationsActive
                    )
                    OverviewWidget.LIVE_PORTFOLIO -> Triple(
                        R.string.widget_live_portfolio_title,
                        R.string.widget_live_portfolio_sub,
                        Icons.AutoMirrored.Rounded.TrendingUp
                    )
                    OverviewWidget.DEBTS_OVERVIEW -> Triple(
                        R.string.widget_debts_title,
                        R.string.widget_debts_sub,
                        Icons.Rounded.CreditCard
                    )
                    OverviewWidget.GOALS_PROGRESS -> Triple(
                        R.string.widget_goals_title,
                        R.string.widget_goals_sub,
                        Icons.Rounded.Savings
                    )
                    OverviewWidget.RECENT_EXPENSES -> Triple(
                        R.string.widget_recent_expenses_title,
                        R.string.widget_recent_expenses_sub,
                        Icons.Rounded.ReceiptLong
                    )
                }

                Surface(
                    onClick = { onToggleWidget(widget) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) colors.primaryContainer.copy(alpha = 0.3f) else colors.surfaceVariant,
                    border = BorderStroke(1.dp, if (isSelected) colors.primary.copy(alpha = 0.7f) else colors.outline),
                    modifier = Modifier.testTag("widget_option_${widget.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    (if (isSelected) colors.primary else colors.onSurfaceVariant).copy(alpha = 0.14f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(subRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isSelected,
                            onCheckedChange = { onToggleWidget(widget) }
                        )
                    }
                }
            }

            if (enabledWidgets.isNotEmpty()) {
                OutlinedButton(
                    onClick = onResetToDefault,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_overview_widgets_button")
                ) {
                    Text(stringResource(R.string.reset_overview_default))
                }
            }
        }
    }
}


