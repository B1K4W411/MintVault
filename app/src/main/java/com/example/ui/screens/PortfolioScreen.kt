package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.StockHoldingEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SparklineChart
import com.example.ui.components.WealthCard
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.NumericTextStyles
import com.example.ui.viewmodel.MainFinanceUiState
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import java.util.Locale

@Composable
fun PortfolioScreen(
    state: MainFinanceUiState,
    onAddHolding: () -> Unit,
    onEditHolding: (StockHoldingEntity) -> Unit,
    onEditManualPrice: (StockHoldingEntity) -> Unit = {},
    onRefreshQuotes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.preferences.displayCurrency
    val rates = state.preferences.fxRatesPerUsd
    val isPrivate = state.preferences.privacyMaskEnabled
    val colors = MaterialTheme.colorScheme
    val totalGainUsd = state.totalPortfolioValueUsd - state.totalPortfolioCostUsd
    val totalGainPct = if (state.totalPortfolioCostUsd > 0.0) {
        (totalGainUsd / state.totalPortfolioCostUsd) * 100.0
    } else 0.0
    val dayColor = if (state.totalPortfolioDayChangeUsd >= 0.0) colors.primary else colors.error
    val totalGainColor = if (totalGainUsd >= 0.0) colors.primary else colors.error

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.secondary.copy(alpha = 0.14f),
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
                        Column {
                            Text(
                                text = stringResource(R.string.investment_portfolio),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = CurrencyUtils.maskIfPrivate(
                                    CurrencyUtils.formatUsdAsDisplay(state.totalPortfolioValueUsd, currency, rates),
                                    isPrivate
                                ),
                                style = NumericTextStyles.hero,
                                color = colors.onSurface
                            )
                        }
                        IconButton(
                            onClick = onRefreshQuotes,
                            enabled = !state.isRefreshingQuotes,
                            modifier = Modifier.testTag("portfolio_refresh_button")
                        ) {
                            if (state.isRefreshingQuotes) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.retry),
                                    tint = colors.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = stringResource(R.string.day_change),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = CurrencyUtils.maskIfPrivate(
                                        CurrencyUtils.formatUsdAsDisplay(
                                            state.totalPortfolioDayChangeUsd, currency, rates, includeSign = true
                                        ),
                                        isPrivate
                                    ),
                                    style = NumericTextStyles.figureMedium,
                                    color = dayColor
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = stringResource(R.string.total_return),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isPrivate) {
                                        "••••••"
                                    } else {
                                        "${CurrencyUtils.formatUsdAsDisplay(totalGainUsd, currency, rates, includeSign = true)} (${CurrencyUtils.formatPercent(totalGainPct, includeSign = true)})"
                                    },
                                    style = NumericTextStyles.figureMedium,
                                    color = totalGainColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Yahoo Finance · ${DateUtils.formatTimeAgo(state.lastPortfolioSyncMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = onAddHolding,
                            modifier = Modifier.testTag("add_holding_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.add_ticker),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.add_ticker))
                        }
                    }

                    if (state.quoteStatusMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.tertiaryContainer,
                            border = BorderStroke(1.dp, colors.tertiary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.quoteStatusMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.tertiary
                                )
                                TextButton(onClick = onRefreshQuotes) {
                                    Text(stringResource(R.string.retry), color = colors.tertiary)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.holdings.isNotEmpty() && state.totalPortfolioValueUsd > 0.0) {
            item {
                WealthCard {
                    Text(
                        text = stringResource(R.string.portfolio_allocation),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        state.holdings.forEachIndexed { idx, item ->
                            val weight = (item.portfolioWeightPercent / 100.0).toFloat().coerceAtLeast(0.02f)
                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .fillMaxHeight()
                                    .background(ChartPalette[idx % ChartPalette.size])
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        state.holdings.take(4).forEachIndexed { idx, item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(ChartPalette[idx % ChartPalette.size], RoundedCornerShape(2.dp))
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${item.entity.symbol} ${String.format(Locale.US, "%.0f%%", item.portfolioWeightPercent)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.holdings.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    title = stringResource(R.string.no_holdings_title),
                    subtitle = stringResource(R.string.no_holdings_sub),
                    actionLabel = stringResource(R.string.add_first_stock),
                    onAction = onAddHolding
                )
            }
        } else {
            itemsIndexed(state.holdings, key = { _, item -> item.entity.id }) { idx, holding ->
                val isDayUp = holding.dayChangeUsd >= 0.0
                val isTotalUp = holding.totalGainUsd >= 0.0
                val dayTint = if (isDayUp) colors.primary else colors.error
                val totalTint = if (isTotalUp) colors.primary else colors.error
                val accentColor = ChartPalette[idx % ChartPalette.size]

                WealthCard(onClick = { onEditHolding(holding.entity) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = holding.entity.symbol,
                                    style = NumericTextStyles.figureMedium,
                                    color = accentColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = holding.entity.companyName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.shares_avg_line,
                                    formatShares(holding.entity.shares),
                                    CurrencyUtils.formatNativePrice(holding.entity.averageCostBasisNative, holding.entity.nativeCurrency)
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }

                        SparklineChart(
                            prices = holding.sparkline,
                            isPositive = isDayUp,
                            modifier = Modifier
                                .width(64.dp)
                                .height(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.live_price),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = CurrencyUtils.formatNativePrice(holding.effectivePriceNative, holding.entity.nativeCurrency),
                                    style = NumericTextStyles.figureMedium,
                                    color = colors.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isDayUp) colors.primaryContainer else colors.errorContainer
                                ) {
                                    Text(
                                        text = CurrencyUtils.formatPercent(holding.dayChangePercent, includeSign = true),
                                        style = NumericTextStyles.figureSmall,
                                        color = dayTint,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyUtils.maskIfPrivate(
                                    CurrencyUtils.formatUsdAsDisplay(holding.marketValueUsd, currency, rates),
                                    isPrivate
                                ),
                                style = NumericTextStyles.figureLarge,
                                color = colors.onSurface
                            )
                            Text(
                                text = if (isPrivate) {
                                    "••••••"
                                } else {
                                    "${CurrencyUtils.formatUsdAsDisplay(holding.totalGainUsd, currency, rates, includeSign = true)} (${CurrencyUtils.formatPercent(holding.totalGainPercent, includeSign = true)})"
                                },
                                style = NumericTextStyles.figureSmall,
                                color = totalTint
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.preferences.offlineOnlyMode) "Offline manual pricing" else "Tap card to edit shares",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { onEditManualPrice(holding.entity) },
                            modifier = Modifier.testTag("manual_price_${holding.entity.symbol}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Manual Price", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

private fun formatShares(shares: Double): String {
    return if (shares % 1.0 == 0.0) {
        shares.toInt().toString()
    } else {
        String.format(Locale.US, "%.4f", shares).trimEnd('0').trimEnd('.')
    }
}
