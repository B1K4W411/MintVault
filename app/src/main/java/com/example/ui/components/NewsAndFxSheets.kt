package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.SupportedCurrency
import com.example.data.remote.FinancialRssRepository
import com.example.data.remote.FxConversionSnapshot
import com.example.data.remote.FxHistoricalDateQuote
import com.example.data.remote.FxHistoryPoint
import com.example.data.remote.FxHistoryRange
import com.example.data.remote.RssArticle
import com.example.ui.theme.NumericTextStyles
import com.example.util.DateUtils
import java.util.Locale

data class FinancialNewsUiState(
    val isLoading: Boolean = false,
    val selectedSourceId: String = FinancialRssRepository.SOURCE_ALL_ID,
    val articles: List<RssArticle> = emptyList(),
    val failedSources: List<String> = emptyList(),
    val lastUpdatedMillis: Long = 0L,
    val errorMessage: String? = null
)

data class FxConverterUiState(
    val fromCode: String = "USD",
    val toCode: String = "EUR",
    val range: FxHistoryRange = FxHistoryRange.ONE_MONTH,
    val isLoading: Boolean = false,
    val isLoadingHistoricalDate: Boolean = false,
    val snapshot: FxConversionSnapshot? = null,
    val historicalDateQuote: FxHistoricalDateQuote? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialNewsSheet(
    newsState: FinancialNewsUiState,
    offlineOnlyMode: Boolean,
    onSelectSource: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    LaunchedEffect(offlineOnlyMode) {
        if (!offlineOnlyMode && newsState.articles.isEmpty() && !newsState.isLoading) {
            onRefresh()
        }
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Newspaper, contentDescription = null, tint = colors.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Financial News", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                        Text(
                            text = if (newsState.lastUpdatedMillis > 0L) {
                                "Updated ${DateUtils.formatTimeAgo(newsState.lastUpdatedMillis)}"
                            } else {
                                "Bloomberg · WSJ · NYT · Brussels Times & more"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !offlineOnlyMode && !newsState.isLoading,
                    modifier = Modifier.testTag("rss_refresh_button")
                ) {
                    if (newsState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh news", tint = colors.primary)
                    }
                }
            }

            if (offlineOnlyMode) {
                OfflineModeNoticeCard(
                    title = "Offline Only Mode is Active",
                    message = "RSS news requests are blocked to protect your privacy. Turn off Offline Only Mode in Settings → Privacy Dashboard to load live headlines."
                )
            } else {
                // Source filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = newsState.selectedSourceId == FinancialRssRepository.SOURCE_ALL_ID,
                        onClick = { onSelectSource(FinancialRssRepository.SOURCE_ALL_ID) },
                        label = { Text("All") },
                        modifier = Modifier.testTag("rss_source_all")
                    )
                    FinancialRssRepository.curatedSources.forEach { source ->
                        FilterChip(
                            selected = newsState.selectedSourceId == source.id,
                            onClick = { onSelectSource(source.id) },
                            label = { Text(source.shortName, maxLines = 1) },
                            modifier = Modifier.testTag("rss_source_${source.id}")
                        )
                    }
                }

                if (newsState.errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.errorContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = newsState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (newsState.failedSources.isNotEmpty() && newsState.articles.isNotEmpty()) {
                    Text(
                        text = "Unavailable right now: ${newsState.failedSources.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }

                if (newsState.isLoading && newsState.articles.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator()
                            Text("Fetching financial headlines…", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                } else if (newsState.articles.isEmpty() && newsState.errorMessage == null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No articles loaded yet.", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text(
                                text = "Some publishers occasionally block direct feed requests. Tap refresh or pick another newspaper.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            FilledTonalButton(onClick = onRefresh) {
                                Text("Try Again")
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        newsState.articles.forEach { article ->
                            Surface(
                                onClick = {
                                    val safe = FinancialRssRepository.validateSafeHttpUrl(article.link)
                                    if (safe != null) {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safe)).apply {
                                                addCategory(Intent.CATEGORY_BROWSABLE)
                                            }
                                            context.startActivity(intent)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.primaryContainer
                                        ) {
                                            Text(
                                                text = article.sourceName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (article.publishedAtMillis > 0L) {
                                                Text(
                                                    text = DateUtils.formatTimeAgo(article.publishedAtMillis),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = "Open article",
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = article.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (article.summary.isNotBlank()) {
                                        Text(
                                            text = article.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyConverterSheet(
    fxState: FxConverterUiState,
    offlineOnlyMode: Boolean,
    onChangePair: (fromCode: String, toCode: String, range: FxHistoryRange) -> Unit,
    onLookupHistoricalDate: (dateMillis: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var amountInput by remember { mutableStateOf("100") }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedAmount = amountInput.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    LaunchedEffect(offlineOnlyMode) {
        if (!offlineOnlyMode && fxState.snapshot == null && !fxState.isLoading) {
            onChangePair(fxState.fromCode, fxState.toCode, fxState.range)
        }
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = colors.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("FX Rate Converter", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                        Text("Online only · Live & historical rates", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
                IconButton(
                    onClick = { onChangePair(fxState.fromCode, fxState.toCode, fxState.range) },
                    enabled = !offlineOnlyMode && !fxState.isLoading,
                    modifier = Modifier.testTag("fx_refresh_button")
                ) {
                    if (fxState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh rate", tint = colors.primary)
                    }
                }
            }

            if (offlineOnlyMode) {
                OfflineModeNoticeCard(
                    title = "Online Connection Required",
                    message = "The live currency converter is disabled while Offline Only Mode is active. Turn it off in Settings → Privacy Dashboard to fetch current and historical exchange rates."
                )
            } else {
                // Currency pair selector row + swap
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyPickerDropdown(
                        label = "From",
                        selectedCode = fxState.fromCode,
                        onSelect = { newFrom -> onChangePair(newFrom, fxState.toCode, fxState.range) },
                        modifier = Modifier.weight(1f),
                        testTag = "fx_from_dropdown"
                    )
                    IconButton(
                        onClick = { onChangePair(fxState.toCode, fxState.fromCode, fxState.range) },
                        modifier = Modifier.testTag("fx_swap_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap currencies", tint = colors.primary)
                    }
                    CurrencyPickerDropdown(
                        label = "To",
                        selectedCode = fxState.toCode,
                        onSelect = { newTo -> onChangePair(fxState.fromCode, newTo, fxState.range) },
                        modifier = Modifier.weight(1f),
                        testTag = "fx_to_dropdown"
                    )
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text("Amount (${fxState.fromCode})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fx_amount_input")
                )

                if (fxState.errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.errorContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = fxState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                val snap = fxState.snapshot
                if (snap != null) {
                    val converted = parsedAmount * snap.liveRate
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${formatFxNumber(parsedAmount, 2)} ${snap.fromCode} =",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = "${formatFxNumber(converted, 4)} ${snap.toCode}",
                                style = NumericTextStyles.hero,
                                color = colors.onSurface
                            )
                            Text(
                                text = "1 ${snap.fromCode} = ${formatFxNumber(snap.liveRate, 4)} ${snap.toCode}  ·  1 ${snap.toCode} = ${formatFxNumber(if (snap.liveRate > 0) 1.0 / snap.liveRate else 0.0, 4)} ${snap.fromCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = "${snap.sourceLabel} · ${snap.liveDateIso}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary
                            )
                        }
                    }

                    // Range chips & historical chart
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FxHistoryRange.entries.forEach { range ->
                            FilterChip(
                                selected = fxState.range == range,
                                onClick = { onChangePair(fxState.fromCode, fxState.toCode, range) },
                                label = { Text(range.label, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fx_range_${range.label}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val changeColor = if (snap.rangeChangePercent >= 0.0) colors.primary else colors.error
                            val sign = if (snap.rangeChangePercent >= 0.0) "+" else ""
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Previous ${fxState.range.label} Trend",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "$sign${String.format(Locale.US, "%.2f%%", snap.rangeChangePercent)}",
                                    style = NumericTextStyles.figureMedium,
                                    color = changeColor
                                )
                            }

                            FxTrendCanvas(
                                points = snap.rangePoints,
                                lineColor = changeColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                FxStatItem("Low", formatFxNumber(snap.rangeMin, 4))
                                FxStatItem("Avg", formatFxNumber(snap.rangeAvg, 4))
                                FxStatItem("High", formatFxNumber(snap.rangeMax, 4))
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.outline.copy(alpha = 0.45f))

                // Check a specific previous date
                Text(
                    text = "CHECK RATE FROM A PREVIOUS DATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = { showDatePicker = true },
                    enabled = !fxState.isLoadingHistoricalDate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fx_pick_past_date_button")
                ) {
                    if (fxState.isLoadingHistoricalDate) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Past Date to Compare")
                }

                fxState.historicalDateQuote?.let { hist ->
                    val pastConverted = parsedAmount * hist.historicalRate
                    val liveRate = fxState.snapshot?.liveRate
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.secondaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "On ${hist.actualDateIso} (${hist.sourceLabel})",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSecondaryContainer
                            )
                            Text(
                                text = "1 ${hist.fromCode} = ${formatFxNumber(hist.historicalRate, 4)} ${hist.toCode}",
                                style = NumericTextStyles.figureLarge,
                                color = colors.onSurface
                            )
                            Text(
                                text = "${formatFxNumber(parsedAmount, 2)} ${hist.fromCode} was worth ${formatFxNumber(pastConverted, 4)} ${hist.toCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            if (liveRate != null && hist.historicalRate > 0.0) {
                                val deltaPct = ((liveRate - hist.historicalRate) / hist.historicalRate) * 100.0
                                val deltaAmount = (parsedAmount * liveRate) - pastConverted
                                val sign = if (deltaPct >= 0.0) "+" else ""
                                val color = if (deltaPct >= 0.0) colors.primary else colors.error
                                Text(
                                    text = "Now vs then: $sign${String.format(Locale.US, "%.2f%%", deltaPct)} ($sign${formatFxNumber(deltaAmount, 2)} ${hist.toCode})",
                                    style = NumericTextStyles.figureSmall,
                                    color = color
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }

    if (showDatePicker) {
        val now = System.currentTimeMillis()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = now - 30L * 86_400_000L,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= now
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onLookupHistoricalDate(it) }
                        showDatePicker = false
                    }
                ) {
                    Text("Check Rate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun CurrencyPickerDropdown(
    label: String,
    selectedCode: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val selected = SupportedCurrency.entries.firstOrNull { it.code == selectedCode }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag(testTag)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(
                    text = "${selected?.symbol?.trim().orEmpty()} $selectedCode".trim(),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
            }
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onSurfaceVariant)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 300.dp)
        ) {
            val ctx = LocalContext.current
            SupportedCurrency.entries.forEach { currency ->
                DropdownMenuItem(
                    text = {
                        Text("${currency.code} (${currency.symbol.trim()}) · ${currency.localizedName(ctx)}")
                    },
                    onClick = {
                        expanded = false
                        onSelect(currency.code)
                    }
                )
            }
        }
    }
}

@Composable
private fun FxTrendCanvas(
    points: List<FxHistoryPoint>,
    lineColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    Canvas(modifier = modifier) {
        if (points.size < 2) {
            drawLine(
                color = lineColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 3f
            )
            return@Canvas
        }
        val minVal = points.minOf { it.rate }
        val maxVal = points.maxOf { it.rate }
        val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val padY = 12f
        val usableH = (size.height - padY * 2f).coerceAtLeast(10f)

        // Subtle horizontal guides
        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
            val y = padY + usableH * frac
            drawLine(color = gridColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
        }

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, pt ->
            val x = (idx.toFloat() / (points.size - 1)) * size.width
            val norm = ((pt.rate - minVal) / span).toFloat()
            val y = padY + (1f - norm) * usableH
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.0f))
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun FxStatItem(label: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Text(value, style = NumericTextStyles.figureSmall, color = colors.onSurface)
    }
}

@Composable
private fun OfflineModeNoticeCard(title: String, message: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(colors.primaryContainer, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = colors.primary)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Text(message, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

private fun formatFxNumber(value: Double, maxDecimals: Int): String {
    return if (value >= 1000.0) {
        String.format(Locale.getDefault(), "%,.2f", value)
    } else {
        String.format(Locale.getDefault(), "%.${maxDecimals}f", value)
    }
}
