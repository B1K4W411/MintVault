package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SavingsGoalEntity
import com.example.ui.components.CircularGoalRing
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.WealthCard
import com.example.ui.components.iconForKey
import com.example.ui.theme.NumericTextStyles
import com.example.ui.viewmodel.MainFinanceUiState
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun GoalsScreen(
    state: MainFinanceUiState,
    onCreateGoal: () -> Unit,
    onEditGoal: (SavingsGoalEntity) -> Unit,
    onAdjustGoal: (SavingsGoalEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.preferences.displayCurrency
    val rates = state.preferences.fxRatesPerUsd
    val isPrivate = state.preferences.privacyMaskEnabled
    val completedCount = state.savingsGoals.count { it.currentAmountUsd >= it.targetAmountUsd && it.targetAmountUsd > 0.0 }
    val totalTargetUsd = state.savingsGoals.sumOf { it.targetAmountUsd }
    val colors = MaterialTheme.colorScheme

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            WealthCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.total_saved_goals),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyUtils.maskIfPrivate(
                                CurrencyUtils.formatUsdAsDisplay(state.totalSavingsUsd, currency, rates),
                                isPrivate
                            ),
                            style = NumericTextStyles.hero,
                            color = colors.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.savingsGoals.isEmpty()) {
                                stringResource(R.string.goals_empty_header_sub)
                            } else {
                                stringResource(
                                    R.string.goals_summary_line,
                                    state.savingsGoals.size,
                                    completedCount,
                                    CurrencyUtils.maskIfPrivate(
                                        CurrencyUtils.formatUsdAsDisplay(totalTargetUsd, currency, rates, showDecimals = false),
                                        isPrivate
                                    )
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                FilledTonalButton(
                    onClick = onCreateGoal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_goal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.create_custom_goal),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.create_custom_goal))
                }
            }
        }

        if (state.savingsGoals.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Savings,
                    title = stringResource(R.string.no_goals_title),
                    subtitle = stringResource(R.string.no_goals_sub),
                    actionLabel = stringResource(R.string.add_first_goal),
                    onAction = onCreateGoal
                )
            }
        } else {
            items(state.savingsGoals, key = { it.id }) { goal ->
                val accent = Color(goal.accentColorHex)
                val progress = if (goal.targetAmountUsd > 0.0) {
                    (goal.currentAmountUsd / goal.targetAmountUsd).toFloat()
                } else 0f
                val isCompleted = goal.currentAmountUsd >= goal.targetAmountUsd && goal.targetAmountUsd > 0.0
                val remainingUsd = max(0.0, goal.targetAmountUsd - goal.currentAmountUsd)

                WealthCard(
                    onClick = { onEditGoal(goal) },
                    borderColor = if (isCompleted) colors.primary.copy(alpha = 0.65f) else colors.outline
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularGoalRing(
                            progress = progress,
                            ringColor = if (isCompleted) colors.primary else accent,
                            size = 64.dp,
                            strokeWidth = 6.dp,
                            isPrivate = isPrivate
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .background(accent.copy(alpha = 0.16f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconForKey(goal.iconKey),
                                        contentDescription = goal.title,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = goal.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            if (goal.isDebtPayoff) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.errorContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.debt_payoff_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.error,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isPrivate) {
                                    "•••••• / ••••••"
                                } else {
                                    "${CurrencyUtils.formatUsdAsDisplay(goal.currentAmountUsd, currency, rates)} / ${CurrencyUtils.formatUsdAsDisplay(goal.targetAmountUsd, currency, rates)}"
                                },
                                style = NumericTextStyles.figureMedium,
                                color = colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            if (isCompleted) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (goal.isDebtPayoff) {
                                                stringResource(R.string.paid_off_in_full_badge)
                                            } else {
                                                stringResource(R.string.target_reached)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primary
                                        )
                                    }
                                }
                            } else if (goal.isDebtPayoff) {
                                Text(
                                    text = stringResource(
                                        R.string.remaining_debt_to_pay_off,
                                        CurrencyUtils.maskIfPrivate(
                                            CurrencyUtils.formatUsdAsDisplay(remainingUsd, currency, rates),
                                            isPrivate
                                        )
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.error
                                )
                                if (goal.paymentAmountUsd > 0.0) {
                                    val paymentsLeft = ceil(remainingUsd / goal.paymentAmountUsd).toInt().coerceAtLeast(1)
                                    Text(
                                        text = if (isPrivate) {
                                            "••••••"
                                        } else {
                                            stringResource(
                                                R.string.payments_left_summary,
                                                paymentsLeft,
                                                CurrencyUtils.formatUsdAsDisplay(goal.paymentAmountUsd, currency, rates)
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.primary
                                    )
                                }
                            } else {
                                val targetDateLabel = goal.targetDateMillis?.let { targetMs ->
                                    val monthsLeft = ((targetMs - System.currentTimeMillis()) / (30.0 * 86_400_000.0)).coerceAtLeast(1.0)
                                    val perMonth = remainingUsd / monthsLeft
                                    stringResource(
                                        R.string.goal_due_pace,
                                        DateUtils.formatShortDate(targetMs),
                                        CurrencyUtils.maskIfPrivate(
                                            CurrencyUtils.formatUsdAsDisplay(perMonth, currency, rates, showDecimals = false),
                                            isPrivate
                                        )
                                    )
                                } ?: stringResource(
                                    R.string.goal_left_to_reach,
                                    CurrencyUtils.maskIfPrivate(
                                        CurrencyUtils.formatUsdAsDisplay(remainingUsd, currency, rates),
                                        isPrivate
                                    )
                                )

                                Text(
                                    text = targetDateLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onAdjustGoal(goal, false) },
                            enabled = goal.currentAmountUsd > 0.0,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.withdraw),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.withdraw))
                        }
                        FilledTonalButton(
                            onClick = { onAdjustGoal(goal, true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(
                                    if (goal.isDebtPayoff) R.string.record_payment_short else R.string.contribute
                                ),
                                tint = colors.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                stringResource(
                                    if (goal.isDebtPayoff) R.string.record_payment_short else R.string.contribute
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
