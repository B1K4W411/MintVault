package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NetWorthSnapshotEntity
import com.example.data.preferences.SupportedCurrency
import com.example.ui.theme.NumericTextStyles
import com.example.ui.viewmodel.CategoryProgressUi
import com.example.ui.viewmodel.DailySpendingPoint
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import kotlin.math.roundToInt

@Composable
fun NetWorthLineChart(
    snapshots: List<NetWorthSnapshotEntity>,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(snapshots) { mutableStateOf<Int?>(null) }
    val drawProgress = remember { Animatable(0f) }

    val colors = MaterialTheme.colorScheme
    val primaryColor = colors.primary
    val dangerColor = colors.error
    val trackColor = colors.surfaceVariant
    val borderColor = colors.outline
    val elevatedColor = colors.surfaceContainerHigh
    val onSurface = colors.onSurface
    val onSurfaceVariant = colors.onSurfaceVariant

    LaunchedEffect(snapshots) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, animationSpec = tween(durationMillis = 550))
    }

    if (snapshots.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(176.dp)
                .background(trackColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .border(1.dp, borderColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.chart_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.chart_empty_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSurfaceVariant
                )
            }
        }
        return
    }

    val values = remember(snapshots, displayCurrency, ratesPerUsd) {
        snapshots.map { CurrencyUtils.toDisplay(it.netWorthUsd, displayCurrency, ratesPerUsd) }
    }
    val latestValue = values.last()
    val firstValue = values.first()
    val lineColor = if (latestValue >= firstValue && latestValue >= 0.0) primaryColor else dangerColor

    val activeIdx = selectedIndex?.coerceIn(0, snapshots.lastIndex)

    Column(modifier = modifier.fillMaxWidth()) {
        if (activeIdx != null) {
            val snap = snapshots[activeIdx]
            val valStr = CurrencyUtils.formatMoney(values[activeIdx], displayCurrency)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .background(elevatedColor, RoundedCornerShape(12.dp))
                    .border(1.dp, lineColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateUtils.formatShortDate(snap.timestampMillis),
                    style = MaterialTheme.typography.labelLarge,
                    color = onSurfaceVariant
                )
                Text(
                    text = valStr,
                    style = NumericTextStyles.figureMedium,
                    color = lineColor
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(snapshots) {
                    detectTapGestures { offset ->
                        if (snapshots.size > 1) {
                            val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            selectedIndex = (ratio * (snapshots.size - 1)).roundToInt()
                        } else {
                            selectedIndex = 0
                        }
                    }
                }
                .pointerInput(snapshots) {
                    detectHorizontalDragGestures(
                        onDragEnd = { selectedIndex = null },
                        onDragCancel = { selectedIndex = null }
                    ) { change, _ ->
                        change.consume()
                        if (snapshots.size > 1) {
                            val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            selectedIndex = (ratio * (snapshots.size - 1)).roundToInt()
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padTop = 14.dp.toPx()
                val padBottom = 14.dp.toPx()
                val padHorizontal = 8.dp.toPx()
                val chartW = (size.width - padHorizontal * 2).coerceAtLeast(1f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                for (i in 0..2) {
                    val y = padTop + (chartH / 2f) * i
                    drawLine(
                        color = borderColor.copy(alpha = 0.55f),
                        start = Offset(padHorizontal, y),
                        end = Offset(size.width - padHorizontal, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                val minVal = values.minOrNull() ?: 0.0
                val maxVal = values.maxOrNull() ?: 0.0
                val span = (maxVal - minVal).takeIf { it > 0.001 } ?: 1.0

                val points = if (values.size == 1) {
                    val y = padTop + chartH * 0.5f
                    listOf(
                        Offset(padHorizontal, y),
                        Offset(size.width - padHorizontal, y)
                    )
                } else {
                    values.mapIndexed { idx, value ->
                        val x = padHorizontal + (idx.toFloat() / (values.size - 1)) * chartW
                        val normY = ((value - minVal) / span).toFloat()
                        val y = padTop + chartH * (1f - normY)
                        Offset(x, y)
                    }
                }

                val strokePath = Path()
                val fillPath = Path()

                points.forEachIndexed { index, pt ->
                    if (index == 0) {
                        strokePath.moveTo(pt.x, pt.y)
                        fillPath.moveTo(pt.x, size.height - padBottom)
                        fillPath.lineTo(pt.x, pt.y)
                    } else {
                        val prev = points[index - 1]
                        val midX = (prev.x + pt.x) / 2f
                        strokePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                        fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                    }
                }
                val lastPt = points.last()
                fillPath.lineTo(lastPt.x, size.height - padBottom)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.28f * drawProgress.value),
                            lineColor.copy(alpha = 0.0f)
                        ),
                        startY = padTop,
                        endY = size.height - padBottom
                    )
                )

                drawPath(
                    path = strokePath,
                    color = lineColor.copy(alpha = drawProgress.value),
                    style = Stroke(
                        width = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                val focalPoint = if (activeIdx != null && values.size > 1) {
                    points[activeIdx]
                } else {
                    lastPt
                }

                if (activeIdx != null) {
                    drawLine(
                        color = onSurface.copy(alpha = 0.35f),
                        start = Offset(focalPoint.x, padTop),
                        end = Offset(focalPoint.x, size.height - padBottom),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                drawCircle(
                    color = lineColor.copy(alpha = 0.25f),
                    radius = 10.dp.toPx(),
                    center = focalPoint
                )
                drawCircle(
                    color = lineColor,
                    radius = 4.5.dp.toPx(),
                    center = focalPoint
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = DateUtils.formatShortDate(snapshots.first().timestampMillis),
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
            Text(
                text = if (snapshots.size == 1) {
                    stringResource(R.string.chart_today_hint)
                } else {
                    stringResource(R.string.chart_drag_hint)
                },
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
            Text(
                text = DateUtils.formatShortDate(snapshots.last().timestampMillis),
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant
            )
        }
    }
}

@Composable
fun SpendingDonutChart(
    categories: List<CategoryProgressUi>,
    totalSpentFormatted: String,
    centerSubtitle: String,
    size: Dp = 172.dp,
    strokeWidth: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val activeCategories = remember(categories) {
        categories.filter { it.spentUsd > 0.0 }
    }
    val totalSpent = remember(activeCategories) {
        activeCategories.sumOf { it.spentUsd }
    }
    val animatedSweep by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "donutSweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (totalSpent > 0.0) {
                var startAngle = -90f
                val gapDegrees = if (activeCategories.size > 1) 3.5f else 0f
                activeCategories.forEach { catUi ->
                    val fraction = (catUi.spentUsd / totalSpent).toFloat()
                    val fullSweep = (fraction * 360f * animatedSweep)
                    val sweep = (fullSweep - gapDegrees).coerceAtLeast(1.5f)
                    drawArc(
                        color = Color(catUi.category.colorHex),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += fullSweep
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = totalSpentFormatted,
                style = NumericTextStyles.figureLarge,
                color = onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DailySpendingBarChart(
    points: List<DailySpendingPoint>,
    displayCurrency: SupportedCurrency,
    ratesPerUsd: Map<String, Double>,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val maxUsd = remember(points) {
        (points.maxOfOrNull { it.amountUsd } ?: 0.0).coerceAtLeast(1.0)
    }
    val avgUsd = remember(points) {
        if (points.isEmpty()) 0.0 else points.sumOf { it.amountUsd } / points.size
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.pace_title),
                style = MaterialTheme.typography.titleMedium,
                color = onSurface
            )
            val labelText = if (selectedIdx != null && selectedIdx!! in points.indices) {
                val pt = points[selectedIdx!!]
                stringResource(
                    R.string.pace_day_label,
                    pt.dayLabel,
                    CurrencyUtils.formatUsdAsDisplay(pt.amountUsd, displayCurrency, ratesPerUsd)
                )
            } else {
                stringResource(
                    R.string.pace_avg_label,
                    CurrencyUtils.formatUsdAsDisplay(avgUsd, displayCurrency, ratesPerUsd)
                )
            }
            Text(
                text = labelText,
                style = NumericTextStyles.figureSmall,
                color = secondaryColor
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty()) {
                            val idx = ((offset.x / size.width.toFloat()) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            selectedIdx = if (selectedIdx == idx) null else idx
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (points.isEmpty()) return@Canvas
                val barSlot = size.width / points.size.toFloat()
                val barWidth = (barSlot * 0.46f).coerceAtMost(28.dp.toPx())
                val usableHeight = size.height - 8.dp.toPx()

                if (avgUsd > 0.0) {
                    val avgY = size.height - ((avgUsd / maxUsd).toFloat() * usableHeight)
                    drawLine(
                        color = secondaryColor.copy(alpha = 0.45f),
                        start = Offset(0f, avgY),
                        end = Offset(size.width, avgY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                points.forEachIndexed { index, pt ->
                    val ratio = (pt.amountUsd / maxUsd).toFloat().coerceIn(0f, 1f)
                    val barHeight = (ratio * usableHeight).coerceAtLeast(if (pt.amountUsd > 0.0) 6.dp.toPx() else 3.dp.toPx())
                    val left = index * barSlot + (barSlot - barWidth) / 2f
                    val top = size.height - barHeight
                    val isSelected = selectedIdx == index

                    val barColor = when {
                        pt.amountUsd <= 0.0 -> trackColor
                        isSelected -> secondaryColor
                        else -> primaryColor
                    }

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEachIndexed { idx, pt ->
                Text(
                    text = pt.dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selectedIdx == idx) FontWeight.Bold else FontWeight.Medium,
                    color = if (selectedIdx == idx) secondaryColor else onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SparklineChart(
    prices: List<Double>,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val strokeColor = if (isPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Canvas(modifier = modifier) {
        if (prices.size < 2) {
            drawLine(
                color = strokeColor.copy(alpha = 0.5f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.5.dp.toPx()
            )
            return@Canvas
        }
        val min = prices.minOrNull() ?: 0.0
        val max = prices.maxOrNull() ?: 0.0
        val span = (max - min).takeIf { it > 0.0001 } ?: 1.0
        val padY = 3.dp.toPx()
        val usableH = (size.height - padY * 2).coerceAtLeast(1f)

        val path = Path()
        val fillPath = Path()
        prices.forEachIndexed { idx, price ->
            val x = (idx.toFloat() / (prices.size - 1)) * size.width
            val y = padY + usableH * (1f - ((price - min) / span).toFloat())
            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(strokeColor.copy(alpha = 0.25f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun CircularGoalRing(
    progress: Float,
    ringColor: Color,
    size: Dp = 64.dp,
    strokeWidth: Dp = 6.dp,
    isPrivate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = if (isPrivate) 0f else progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "goalRing"
    )
    val percentText = if (isPrivate) "•••" else "${(progress * 100f).roundToInt().coerceAtMost(999)}%"
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = percentText,
            style = NumericTextStyles.figureSmall,
            color = onSurface
        )
    }
}
