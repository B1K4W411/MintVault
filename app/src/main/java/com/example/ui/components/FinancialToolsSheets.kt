package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DividendEntity
import com.example.data.local.ManualAssetEntity
import com.example.data.local.StockHoldingEntity
import com.example.data.preferences.SupportedCurrency
import com.example.ui.theme.NumericTextStyles
import com.example.util.CurrencyUtils
import com.example.util.DatedCashFlow
import com.example.util.DateUtils
import com.example.util.FinancialCalculators
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialToolsSheet(
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    currentInvestedUsd: Double,
    monthlyIncomeUsd: Double,
    monthlyExpensesUsd: Double,
    savingsRatePercent: Double,
    dividends: List<DividendEntity>,
    manualAssets: List<ManualAssetEntity>,
    onSaveDividend: (symbol: String, amountDisplay: Double, payDateMillis: Long, isReceived: Boolean, notes: String) -> Unit,
    onToggleDividendReceived: (DividendEntity, Boolean) -> Unit,
    onDeleteDividend: (Long) -> Unit,
    onSaveManualAsset: (name: String, assetType: String, nativeValuation: Double, currencyCode: String, quantity: Double, unitLabel: String, purchasePriceDisplay: Double) -> Unit,
    onDeleteManualAsset: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var activeTab by remember { mutableIntStateOf(0) } // 0=FIRE, 1=Mortgage, 2=Dividends, 3=Assets, 4=Returns

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Calculate, contentDescription = null, tint = colors.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Wealth Tools & Assets", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            }

            // Tab selector chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("FIRE", "Mortgage", "Dividends", "Assets", "Returns").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f).testTag("tools_tab_$idx")
                    )
                }
            }

            when (activeTab) {
                0 -> FireCalculatorSection(
                    displayCurrency = displayCurrency,
                    ratesPerUsd = ratesPerUsd,
                    currentInvestedUsd = currentInvestedUsd,
                    monthlyIncomeUsd = monthlyIncomeUsd,
                    monthlyExpensesUsd = monthlyExpensesUsd,
                    savingsRatePercent = savingsRatePercent
                )
                1 -> MortgageSimulatorSection(displayCurrency = displayCurrency, ratesPerUsd = ratesPerUsd)
                2 -> DividendsSection(
                    displayCurrency = displayCurrency,
                    ratesPerUsd = ratesPerUsd,
                    dividends = dividends,
                    onSaveDividend = onSaveDividend,
                    onToggleReceived = onToggleDividendReceived,
                    onDeleteDividend = onDeleteDividend
                )
                3 -> ManualAssetsSection(
                    displayCurrency = displayCurrency,
                    ratesPerUsd = ratesPerUsd,
                    assets = manualAssets,
                    onSaveAsset = onSaveManualAsset,
                    onDeleteAsset = onDeleteManualAsset
                )
                4 -> ReturnsAnalyticsSection()
            }

            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun FireCalculatorSection(
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    currentInvestedUsd: Double,
    monthlyIncomeUsd: Double,
    monthlyExpensesUsd: Double,
    savingsRatePercent: Double
) {
    val colors = MaterialTheme.colorScheme
    val defaultAnnualExp = CurrencyUtils.toDisplay((monthlyExpensesUsd * 12.0).coerceAtLeast(24_000.0), displayCurrency, ratesPerUsd)
    val defaultMonthlySave = CurrencyUtils.toDisplay((monthlyIncomeUsd - monthlyExpensesUsd).coerceAtLeast(500.0), displayCurrency, ratesPerUsd)

    var annualExpStr by remember { mutableStateOf(String.format(Locale.US, "%.0f", defaultAnnualExp)) }
    var monthlySaveStr by remember { mutableStateOf(String.format(Locale.US, "%.0f", defaultMonthlySave)) }
    var swrStr by remember { mutableStateOf("4.0") }
    var realReturnStr by remember { mutableStateOf("6.0") }

    val investedDisplay = CurrencyUtils.toDisplay(currentInvestedUsd, displayCurrency, ratesPerUsd)
    val res = FinancialCalculators.calculateFire(
        currentInvested = investedDisplay,
        annualExpenses = annualExpStr.toDoubleOrNull() ?: 0.0,
        monthlyContribution = monthlySaveStr.toDoubleOrNull() ?: 0.0,
        safeWithdrawalRatePercent = swrStr.toDoubleOrNull() ?: 4.0,
        expectedRealReturnPercent = realReturnStr.toDoubleOrNull() ?: 6.0
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FINANCIAL INDEPENDENCE PROGRESS", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(
                    text = "${String.format(Locale.getDefault(), "%.1f", res.progressPercent)}% of FI (${CurrencyUtils.formatUsdAsDisplay(CurrencyUtils.toUsd(res.fiNumber, displayCurrency, ratesPerUsd), displayCurrency, ratesPerUsd)})",
                    style = NumericTextStyles.figureLarge,
                    color = colors.primary
                )
                LinearProgressIndicator(
                    progress = { (res.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
                val etaText = when {
                    res.yearsToFi == 0.0 -> "You have reached Financial Independence!"
                    res.yearsToFi != null -> "Estimated time to FI: ${String.format(Locale.getDefault(), "%.1f", res.yearsToFi)} years"
                    else -> "Increase monthly savings to reach FI under 80 years."
                }
                Text(etaText, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                Text(
                    text = "Current automatic savings rate: ${String.format(Locale.getDefault(), "%.1f", savingsRatePercent)}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = annualExpStr,
                onValueChange = { annualExpStr = it },
                label = { Text("Annual Expenses (${displayCurrency.symbol})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = monthlySaveStr,
                onValueChange = { monthlySaveStr = it },
                label = { Text("Monthly Invested") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = swrStr,
                onValueChange = { swrStr = it },
                label = { Text("Withdrawal Rate %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = realReturnStr,
                onValueChange = { realReturnStr = it },
                label = { Text("Real Return %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MortgageSimulatorSection(
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>
) {
    val colors = MaterialTheme.colorScheme
    var principalStr by remember { mutableStateOf("250000") }
    var rateStr by remember { mutableStateOf("5.5") }
    var yearsStr by remember { mutableStateOf("30") }
    var extraMonthlyStr by remember { mutableStateOf("250") }
    var lumpSumStr by remember { mutableStateOf("0") }

    val sim = FinancialCalculators.simulateMortgage(
        principal = principalStr.toDoubleOrNull() ?: 0.0,
        annualInterestRatePercent = rateStr.toDoubleOrNull() ?: 0.0,
        termYears = (yearsStr.toIntOrNull() ?: 30).coerceIn(1, 50),
        extraMonthlyPayment = extraMonthlyStr.toDoubleOrNull() ?: 0.0,
        oneTimeLumpSum = lumpSumStr.toDoubleOrNull() ?: 0.0
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Standard payment: ${CurrencyUtils.formatUsdAsDisplay(CurrencyUtils.toUsd(sim.standardMonthlyPayment, displayCurrency, ratesPerUsd), displayCurrency, ratesPerUsd)}/mo", style = NumericTextStyles.figureLarge, color = colors.onSurface)
                Text("Total interest (standard): ${CurrencyUtils.formatUsdAsDisplay(CurrencyUtils.toUsd(sim.standardTotalInterest, displayCurrency, ratesPerUsd), displayCurrency, ratesPerUsd)}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = colors.outline.copy(alpha = 0.4f))
                Text(
                    text = "Interest saved with early payoff: ${CurrencyUtils.formatUsdAsDisplay(CurrencyUtils.toUsd(sim.interestSaved, displayCurrency, ratesPerUsd), displayCurrency, ratesPerUsd)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primary
                )
                Text(
                    text = "Payoff accelerated by ${sim.monthsSaved} months (${sim.acceleratedMonths / 12}y ${sim.acceleratedMonths % 12}m total)",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = principalStr, onValueChange = { principalStr = it }, label = { Text("Principal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = rateStr, onValueChange = { rateStr = it }, label = { Text("APR %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.7f))
            OutlinedTextField(value = yearsStr, onValueChange = { yearsStr = it }, label = { Text("Years") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.7f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = extraMonthlyStr, onValueChange = { extraMonthlyStr = it }, label = { Text("Extra / Month") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = lumpSumStr, onValueChange = { lumpSumStr = it }, label = { Text("One-time Lump Sum") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DividendsSection(
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    dividends: List<DividendEntity>,
    onSaveDividend: (String, Double, Long, Boolean, String) -> Unit,
    onToggleReceived: (DividendEntity, Boolean) -> Unit,
    onDeleteDividend: (Long) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var symbol by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isReceived by remember { mutableStateOf(false) }

    val receivedTotal = dividends.filter { it.isReceived }.sumOf { it.amountUsd }
    val upcomingTotal = dividends.filter { !it.isReceived }.sumOf { it.amountUsd }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = colors.primaryContainer.copy(alpha = 0.55f), modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("RECEIVED", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(CurrencyUtils.formatUsdAsDisplay(receivedTotal, displayCurrency, ratesPerUsd), style = NumericTextStyles.figureLarge, color = colors.primary)
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant.copy(alpha = 0.65f), modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("UPCOMING", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(CurrencyUtils.formatUsdAsDisplay(upcomingTotal, displayCurrency, ratesPerUsd), style = NumericTextStyles.figureLarge, color = colors.onSurface)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = symbol, onValueChange = { symbol = it.uppercase() }, label = { Text("Ticker") }, singleLine = true, modifier = Modifier.weight(0.9f))
            OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Amount (${displayCurrency.symbol})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1.1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Note / Quarter") }, singleLine = true, modifier = Modifier.weight(1f))
            FilterChip(selected = isReceived, onClick = { isReceived = !isReceived }, label = { Text(if (isReceived) "Paid" else "Upcoming") })
        }
        Button(
            onClick = {
                val amt = amountStr.toDoubleOrNull() ?: 0.0
                if (symbol.isNotBlank() && amt > 0.0) {
                    onSaveDividend(symbol, amt, System.currentTimeMillis(), isReceived, notes)
                    symbol = ""; amountStr = ""; notes = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Dividend Payout")
        }

        dividends.forEach { div ->
            Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onToggleReceived(div, !div.isReceived) }) {
                        Icon(
                            imageVector = if (div.isReceived) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = "Toggle received",
                            tint = if (div.isReceived) colors.primary else colors.onSurfaceVariant
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${div.symbol} · ${CurrencyUtils.formatUsdAsDisplay(div.amountUsd, displayCurrency, ratesPerUsd)}", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text("${DateUtils.formatShortDate(div.payDateMillis)}${if (div.notes.isNotBlank()) " · ${div.notes}" else ""}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteDividend(div.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete dividend", tint = colors.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualAssetsSection(
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    assets: List<ManualAssetEntity>,
    onSaveAsset: (String, String, Double, String, Double, String, Double) -> Unit,
    onDeleteAsset: (Long) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ManualAssetEntity.TYPE_REAL_ESTATE) }
    var valueStr by remember { mutableStateOf("") }
    var qtyStr by remember { mutableStateOf("1") }
    var unitLabel by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Real estate, gold, silver, and physical items are valued manually and automatically included in Total Net Worth.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                ManualAssetEntity.TYPE_REAL_ESTATE to "Property",
                ManualAssetEntity.TYPE_GOLD to "Gold",
                ManualAssetEntity.TYPE_SILVER to "Silver",
                ManualAssetEntity.TYPE_PHYSICAL to "Physical"
            ).forEach { (key, label) ->
                FilterChip(selected = type == key, onClick = { type = key }, label = { Text(label, maxLines = 1) }, modifier = Modifier.weight(1f))
            }
        }

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Asset Name (e.g. Home, Gold Coins)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = valueStr, onValueChange = { valueStr = it }, label = { Text("Valuation (${displayCurrency.symbol})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1.2f))
            OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.7f))
            OutlinedTextField(value = unitLabel, onValueChange = { unitLabel = it }, label = { Text("Unit") }, placeholder = { Text("oz") }, singleLine = true, modifier = Modifier.weight(0.7f))
        }
        Button(
            onClick = {
                val valNum = valueStr.toDoubleOrNull() ?: 0.0
                if (name.isNotBlank() && valNum > 0.0) {
                    onSaveAsset(name, type, valNum, displayCurrency.code, qtyStr.toDoubleOrNull() ?: 1.0, unitLabel, valNum)
                    name = ""; valueStr = ""; qtyStr = "1"; unitLabel = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.HomeWork, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Asset to Net Worth")
        }

        assets.forEach { asset ->
            Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (asset.assetType == ManualAssetEntity.TYPE_REAL_ESTATE) Icons.Rounded.HomeWork else Icons.Rounded.Paid,
                        contentDescription = null,
                        tint = colors.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(asset.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text(
                            text = "${asset.assetType.replace("_", " ")} · ${asset.quantity}${if (asset.unitLabel.isNotBlank()) " ${asset.unitLabel}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Text(
                        text = CurrencyUtils.formatUsdAsDisplay(asset.effectiveValuationUsd(ratesPerUsd), displayCurrency, ratesPerUsd),
                        style = NumericTextStyles.figureMedium,
                        color = colors.onSurface
                    )
                    IconButton(onClick = { onDeleteAsset(asset.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove asset", tint = colors.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReturnsAnalyticsSection() {
    val colors = MaterialTheme.colorScheme
    var nominalStr by remember { mutableStateOf("9.5") }
    var inflationStr by remember { mutableStateOf("2.8") }
    var investStr by remember { mutableStateOf("10000") }
    var finalStr by remember { mutableStateOf("12450") }
    var yearsStr by remember { mutableStateOf("2.0") }

    val realReturn = FinancialCalculators.inflationAdjustedReturnPercent(
        nominalPercent = nominalStr.toDoubleOrNull() ?: 0.0,
        inflationPercent = inflationStr.toDoubleOrNull() ?: 0.0
    )
    val now = System.currentTimeMillis()
    val years = (yearsStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
    val xirr = FinancialCalculators.calculateXirrPercent(
        listOf(
            DatedCashFlow((now - years * 365.0 * 86_400_000.0).toLong(), -(investStr.toDoubleOrNull() ?: 0.0)),
            DatedCashFlow(now, finalStr.toDoubleOrNull() ?: 0.0)
        )
    )
    val twr = FinancialCalculators.calculateTwReturnPercent(
        listOf(((finalStr.toDoubleOrNull() ?: 1.0) / (investStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.01)) - 1.0)
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(14.dp), color = colors.surfaceVariant.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Real Return (Inflation-Adjusted): ${String.format(Locale.getDefault(), "%+.2f%%", realReturn)}", style = NumericTextStyles.figureLarge, color = if (realReturn >= 0) colors.primary else colors.error)
                Text("XIRR (Money-Weighted Annualized): ${xirr?.let { String.format(Locale.getDefault(), "%+.2f%%", it) } ?: "—"}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                Text("TWR (Cumulative Period Return): ${String.format(Locale.getDefault(), "%+.2f%%", twr)}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = nominalStr, onValueChange = { nominalStr = it }, label = { Text("Nominal %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = inflationStr, onValueChange = { inflationStr = it }, label = { Text("Inflation %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = investStr, onValueChange = { investStr = it }, label = { Text("Invested") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = finalStr, onValueChange = { finalStr = it }, label = { Text("Current Value") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = yearsStr, onValueChange = { yearsStr = it }, label = { Text("Years") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.7f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualHoldingPriceSheet(
    holding: StockHoldingEntity,
    onSave: (priceNative: Double, currencyCode: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var priceStr by remember { mutableStateOf(holding.lastPriceNative.takeIf { it > 0.0 }?.toString() ?: holding.averageCostBasisNative.toString()) }
    var currency by remember { mutableStateOf(holding.nativeCurrency.ifBlank { "USD" }) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Manual Price · ${holding.symbol}", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            Text("Update share price offline without reaching Yahoo Finance.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            OutlinedTextField(
                value = priceStr,
                onValueChange = { priceStr = it },
                label = { Text("Price per share ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("USD", "EUR", "GBP", "CAD", "JPY").forEach { code ->
                    FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) }, modifier = Modifier.weight(1f))
                }
            }
            Button(
                onClick = {
                    val p = priceStr.replace(",", ".").toDoubleOrNull()
                    if (p != null && p >= 0.0) {
                        onSave(p, currency)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Manual Price")
            }
        }
    }
}
