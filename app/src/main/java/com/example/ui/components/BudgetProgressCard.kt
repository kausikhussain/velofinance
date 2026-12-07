package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BudgetHealthState
import com.example.domain.CurrencyFormatter
import com.example.domain.DateUtils
import com.example.domain.MonthlyBudgetStatus
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.theme.VeloTypographyTokens
import kotlin.math.abs

@Composable
fun BudgetProgressCard(
    status: MonthlyBudgetStatus?,
    onConfigureBudget: (() -> Unit)? = null,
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
        cornerRadius = VeloRadius.lg,
        contentPadding = PaddingValues(VeloSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Monthly Budget",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            if (status != null && status.state != BudgetHealthState.NOT_SET) {
                val badgeColor = when (status.state) {
                    BudgetHealthState.NORMAL -> colors.accent
                    BudgetHealthState.APPROACHING -> colors.warning
                    BudgetHealthState.LIMIT_REACHED, BudgetHealthState.EXCEEDED -> colors.expense
                    BudgetHealthState.NOT_SET -> colors.tertiaryText
                }
                val badgeLabel = when (status.state) {
                    BudgetHealthState.NORMAL -> "${status.utilizationPercent.toInt()}% used"
                    BudgetHealthState.APPROACHING -> "Approaching · ${status.utilizationPercent.toInt()}%"
                    BudgetHealthState.LIMIT_REACHED -> "Limit reached"
                    BudgetHealthState.EXCEEDED -> "Exceeded · ${status.utilizationPercent.toInt()}%"
                    BudgetHealthState.NOT_SET -> ""
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VeloRadius.pill))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(VeloRadius.pill))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        style = VeloTypographyTokens.NumericCaption,
                        color = badgeColor
                    )
                }
            } else if (onConfigureBudget != null) {
                TextButton(onClick = onConfigureBudget) {
                    Text(
                        text = "Set Limit",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentBright
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(VeloSpacing.md))

        if (status == null || status.state == BudgetHealthState.NOT_SET) {
            Text(
                text = "No monthly spending limit set for $monthLabel yet.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
            if (status != null && status.spent > 0.0) {
                Spacer(modifier = Modifier.height(VeloSpacing.xxs))
                Text(
                    text = "Spent so far: ${CurrencyFormatter.formatINR(status.spent)}",
                    style = VeloTypographyTokens.NumericCaption,
                    color = colors.primaryText
                )
            }
            return@VeloGlassCard
        }

        val targetColor = when (status.state) {
            BudgetHealthState.NORMAL -> colors.accent
            BudgetHealthState.APPROACHING -> colors.warning
            BudgetHealthState.LIMIT_REACHED, BudgetHealthState.EXCEEDED -> colors.expense
            BudgetHealthState.NOT_SET -> colors.accent
        }
        val barColor by animateColorAsState(targetValue = targetColor, label = "budget_bar_color")
        val targetFraction = (status.utilizationPercent / 100.0).coerceIn(0.0, 1.0).toFloat()
        val animatedFraction by animateFloatAsState(
            targetValue = targetFraction,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "budget_progress"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(VeloRadius.pill))
                .background(colors.elevatedSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(VeloRadius.pill))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(barColor.copy(alpha = 0.85f), barColor)
                        )
                    )
            )
        }

        Spacer(modifier = Modifier.height(VeloSpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Spent",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.tertiaryText
                )
                Text(
                    text = CurrencyFormatter.formatINR(status.spent),
                    style = VeloTypographyTokens.TransactionAmount,
                    color = colors.primaryText
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (status.remaining >= 0) "Remaining" else "Over Budget",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.tertiaryText
                )
                Text(
                    text = CurrencyFormatter.formatINR(abs(status.remaining)),
                    style = VeloTypographyTokens.TransactionAmount,
                    color = if (status.remaining >= 0) colors.accentBright else colors.expense
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Limit",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.tertiaryText
                )
                Text(
                    text = CurrencyFormatter.formatINR(status.limit),
                    style = VeloTypographyTokens.TransactionAmount.copy(fontWeight = FontWeight.Medium),
                    color = colors.secondaryText
                )
            }
        }
    }
}
