package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.SupportedCurrency
import com.example.ui.theme.NumericTextStyles
import com.example.ui.viewmodel.BudgetAlertBannerUi
import com.example.util.CurrencyUtils

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

val BudgetIconOptions = listOf(
    CategoryIconOption("dining", "Dining", Icons.Rounded.Restaurant),
    CategoryIconOption("groceries", "Groceries", Icons.Rounded.ShoppingCart),
    CategoryIconOption("housing", "Housing", Icons.Rounded.Home),
    CategoryIconOption("transport", "Transport", Icons.Rounded.DirectionsCar),
    CategoryIconOption("utilities", "Utilities", Icons.Rounded.Bolt),
    CategoryIconOption("shopping", "Shopping", Icons.Rounded.ShoppingBag),
    CategoryIconOption("entertainment", "Leisure", Icons.Rounded.Movie),
    CategoryIconOption("health", "Health", Icons.Rounded.Favorite)
)

val GoalIconOptions = listOf(
    CategoryIconOption("emergency", "Safety", Icons.Rounded.Shield),
    CategoryIconOption("savings", "Wealth", Icons.Rounded.Savings),
    CategoryIconOption("travel", "Travel", Icons.Rounded.Flight),
    CategoryIconOption("home", "Home", Icons.Rounded.Home),
    CategoryIconOption("tech", "Tech", Icons.Rounded.LaptopMac),
    CategoryIconOption("bank", "Reserve", Icons.Rounded.AccountBalance)
)

fun iconForKey(key: String): ImageVector {
    return (BudgetIconOptions + GoalIconOptions)
        .firstOrNull { it.key == key }
        ?.icon ?: Icons.Rounded.Savings
}

@Composable
fun WealthCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), content = content)
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), content = content)
        }
    }
}

@Composable
fun BudgetAlertCard(
    alert: BudgetAlertBannerUi,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (alert.isExceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
    val container = if (alert.isExceeded) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val spentFormatted = CurrencyUtils.formatUsdAsDisplay(alert.spentUsd, displayCurrency, ratesPerUsd)
    val limitFormatted = CurrencyUtils.formatUsdAsDisplay(alert.limitUsd, displayCurrency, ratesPerUsd)

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = container.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(accent.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = alert.categoryName,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = alert.categoryName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = if (alert.isExceeded) {
                                stringResource(R.string.alert_over_limit)
                            } else {
                                stringResource(R.string.alert_at_pct, alert.thresholdPercent)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.alert_spent_of, spentFormatted, limitFormatted, alert.percentUsed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )
            }
            Text(
                text = "${alert.percentUsed}%",
                style = NumericTextStyles.figureLarge,
                color = accent
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    WealthCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.size(14.dp))
                androidx.compose.material3.FilledTonalButton(onClick = onAction) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}
