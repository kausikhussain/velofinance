package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BudgetHealthState
import com.example.domain.CategoryBreakdownItem
import com.example.domain.CurrencyFormatter
import com.example.domain.DateUtils
import com.example.domain.MonthlyBudgetStatus
import com.example.domain.MonthlyCashFlowPoint
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.theme.VeloTypographyTokens
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

@Composable
fun IncomeVsExpenseChartCard(
    timeline: List<MonthlyCashFlowPoint>,
    modifier: Modifier = Modifier
) {
    val colors = VeloTheme.colors
    val view = LocalView.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(timeline) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }

    var selectedIndex by remember(timeline) {
        mutableIntStateOf((timeline.lastIndex).coerceAtLeast(0))
    }

    VeloGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = VeloRadius.xl,
        contentPadding = PaddingValues(VeloSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Income vs Expenses",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Text(
                    text = "Tap any month to inspect totals",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(label = "Income", color = colors.income)
                LegendDot(label = "Expense", color = colors.expense)
            }
        }

        if (timeline.isEmpty()) {
            Spacer(modifier = Modifier.height(VeloSpacing.lg))
            Text(
                text = "Record income or expenses to visualize your monthly cash flow trend.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
            return@VeloGlassCard
        }

        val activePoint = timeline.getOrNull(selectedIndex) ?: timeline.last()
        Spacer(modifier = Modifier.height(VeloSpacing.md))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VeloRadius.sm))
                .background(colors.elevatedSurface.copy(alpha = if (colors.isDark) 0.7f else 0.9f))
                .border(1.dp, colors.border, RoundedCornerShape(VeloRadius.sm))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = DateUtils.formatMonthYear(activePoint.month, activePoint.year),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primaryText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "+${CurrencyFormatter.formatCompactINR(activePoint.income)}",
                    style = VeloTypographyTokens.NumericCaption,
                    color = colors.accentBright
                )
                Text(
                    text = "-${CurrencyFormatter.formatCompactINR(activePoint.expense)}",
                    style = VeloTypographyTokens.NumericCaption,
                    color = colors.expense
                )
            }
        }

        Spacer(modifier = Modifier.height(VeloSpacing.md))

        val maxVal = remember(timeline) {
            max(1.0, timeline.maxOf { max(it.income, it.expense) })
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .pointerInput(timeline) {
                        detectTapGestures { offset ->
                            if (timeline.isNotEmpty()) {
                                val slotWidth = size.width / timeline.size.toFloat()
                                val tapped = (offset.x / slotWidth).toInt().coerceIn(0, timeline.lastIndex)
                                if (tapped != selectedIndex) {
                                    VeloHaptics.light(view)
                                    selectedIndex = tapped
                                }
                            }
                        }
                    }
            ) {
                val chartHeight = size.height - 12.dp.toPx()
                val gridLines = 3
                for (i in 0..gridLines) {
                    val y = chartHeight * (i / gridLines.toFloat())
                    drawLine(
                        color = colors.chartGrid,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val slotWidth = size.width / timeline.size.toFloat()
                val barWidth = (slotWidth * 0.28f).coerceIn(8.dp.toPx(), 18.dp.toPx())
                val gap = 4.dp.toPx()
                val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                timeline.forEachIndexed { index, point ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val isSelected = index == selectedIndex

                    if (isSelected) {
                        drawRoundRect(
                            color = colors.primaryText.copy(alpha = if (colors.isDark) 0.05f else 0.06f),
                            topLeft = Offset(slotWidth * index + 4.dp.toPx(), 0f),
                            size = Size(slotWidth - 8.dp.toPx(), chartHeight),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }

                    val incHeight = ((point.income / maxVal).toFloat() * chartHeight * progress.value)
                        .coerceAtLeast(if (point.income > 0) 4.dp.toPx() else 0f)
                    val expHeight = ((point.expense / maxVal).toFloat() * chartHeight * progress.value)
                        .coerceAtLeast(if (point.expense > 0) 4.dp.toPx() else 0f)

                    if (incHeight > 0f) {
                        drawRoundRect(
                            color = if (isSelected) colors.accent else colors.income.copy(alpha = 0.65f),
                            topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - incHeight),
                            size = Size(barWidth, incHeight),
                            cornerRadius = radius
                        )
                    }

                    if (expHeight > 0f) {
                        drawRoundRect(
                            color = if (isSelected) colors.expense else colors.expense.copy(alpha = 0.60f),
                            topLeft = Offset(centerX + gap / 2f, chartHeight - expHeight),
                            size = Size(barWidth, expHeight),
                            cornerRadius = radius
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            timeline.forEachIndexed { index, point ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            VeloHaptics.light(view)
                            selectedIndex = index
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) colors.primaryText else colors.tertiaryText
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseBreakdownCard(
    breakdown: List<CategoryBreakdownItem>,
    modifier: Modifier = Modifier
) {
    val colors = VeloTheme.colors
    val view = LocalView.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(breakdown) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }

    var selectedIndex by remember(breakdown) { mutableIntStateOf(0) }
    val totalExpense = remember(breakdown) { breakdown.sumOf { it.amount } }

    VeloGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = VeloRadius.xl,
        contentPadding = PaddingValues(VeloSpacing.md)
    ) {
        Text(
            text = "Expense Breakdown",
            style = MaterialTheme.typography.titleMedium,
            color = colors.primaryText
        )
        Text(
            text = "Category share across recorded expenses",
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText
        )

        if (breakdown.isEmpty()) {
            Spacer(modifier = Modifier.height(VeloSpacing.lg))
            Text(
                text = "No expense transactions recorded yet. Add an expense to see category distribution.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
            return@VeloGlassCard
        }

        Spacer(modifier = Modifier.height(VeloSpacing.lg))

        val activeItem = breakdown.getOrNull(selectedIndex) ?: breakdown.first()
        val palette = colors.chartPalette
        val activeColor = palette[selectedIndex % palette.size]

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(176.dp)) {
                val strokeWidth = 22.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = colors.elevatedSurface,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                var startAngle = -90f
                val gapDegrees = if (breakdown.size > 1) 3f else 0f

                breakdown.forEachIndexed { index, item ->
                    val rawSweep = ((item.amount / totalExpense) * 360.0).toFloat()
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(1f) * progress.value
                    val sliceColor = palette[index % palette.size]
                    val isSelected = index == selectedIndex

                    drawArc(
                        color = if (isSelected) sliceColor else sliceColor.copy(alpha = 0.72f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = if (isSelected) strokeWidth + 4.dp.toPx() else strokeWidth,
                            cap = StrokeCap.Butt
                        )
                    )
                    startAngle += rawSweep
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = activeItem.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", activeItem.percentage)}%",
                    style = VeloTypographyTokens.StatAmount,
                    color = activeColor
                )
                Text(
                    text = CurrencyFormatter.formatCompactINR(activeItem.amount),
                    style = VeloTypographyTokens.NumericCaption,
                    color = colors.primaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(VeloSpacing.md))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            breakdown.forEachIndexed { index, item ->
                val sliceColor = palette[index % palette.size]
                val isSelected = index == selectedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VeloRadius.sm))
                        .background(
                            if (isSelected) colors.elevatedSurface else Color.Transparent
                        )
                        .clickable {
                            VeloHaptics.light(view)
                            selectedIndex = index
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(sliceColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = colors.primaryText,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", item.percentage)}%",
                        style = VeloTypographyTokens.NumericCaption,
                        color = colors.secondaryText,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Text(
                        text = CurrencyFormatter.formatINR(item.amount),
                        style = VeloTypographyTokens.TransactionAmount,
                        color = colors.primaryText
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetVsActualAnalyticsCard(
    status: MonthlyBudgetStatus?,
    onSetBudgetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VeloTheme.colors
    val monthLabel = if (status != null) {
        DateUtils.formatMonthYear(status.month, status.year)
    } else {
        DateUtils.formatMonthYear(DateUtils.currentMonthZeroIndexed(), DateUtils.currentYear())
    }

    VeloGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = VeloRadius.xl,
        contentPadding = PaddingValues(VeloSpacing.md)
    ) {
        Text(
            text = "Monthly Budget vs Actual",
            style = MaterialTheme.typography.titleMedium,
            color = colors.primaryText
        )
        Text(
            text = monthLabel,
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText
        )

        Spacer(modifier = Modifier.height(VeloSpacing.md))

        if (status == null || status.state == BudgetHealthState.NOT_SET) {
            Text(
                text = "Set a monthly spending limit in Settings to compare your target against real spending for $monthLabel.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(VeloSpacing.md))
            VeloButton(
                text = "Configure Monthly Budget",
                onClick = onSetBudgetClick,
                variant = VeloButtonVariant.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            )
            return@VeloGlassCard
        }

        val scaleMax = max(status.limit, status.spent).coerceAtLeast(1.0)
        val limitFraction = (status.limit / scaleMax).toFloat().coerceIn(0f, 1f)
        val spentFraction = (status.spent / scaleMax).toFloat().coerceIn(0f, 1f)
        val spentColor = when (status.state) {
            BudgetHealthState.NORMAL -> colors.accent
            BudgetHealthState.APPROACHING -> colors.warning
            BudgetHealthState.LIMIT_REACHED, BudgetHealthState.EXCEEDED -> colors.expense
            BudgetHealthState.NOT_SET -> colors.accent
        }

        ComparisonBarRow(
            label = "Budget Limit",
            value = CurrencyFormatter.formatINR(status.limit),
            fraction = limitFraction,
            color = colors.info
        )
        Spacer(modifier = Modifier.height(VeloSpacing.sm))
        ComparisonBarRow(
            label = "Actual Spending",
            value = CurrencyFormatter.formatINR(status.spent),
            fraction = spentFraction,
            color = spentColor
        )

        Spacer(modifier = Modifier.height(VeloSpacing.md))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VeloRadius.sm))
                .background(colors.elevatedSurface.copy(alpha = if (colors.isDark) 0.7f else 0.9f))
                .border(1.dp, colors.border, RoundedCornerShape(VeloRadius.sm))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (status.remaining >= 0) "Remaining Allowance" else "Exceeded By",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
            Text(
                text = CurrencyFormatter.formatINR(abs(status.remaining)),
                style = VeloTypographyTokens.TransactionAmount,
                color = if (status.remaining >= 0) colors.accentBright else colors.expense
            )
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color
) {
    val colors = VeloTheme.colors

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText
            )
            Text(
                text = value,
                style = VeloTypographyTokens.NumericCaption,
                color = colors.primaryText
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(VeloRadius.pill))
                .background(colors.elevatedSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(VeloRadius.pill))
                    .background(color)
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val colors = VeloTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText
        )
    }
}
