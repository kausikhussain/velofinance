package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Transaction
import com.example.data.model.VeloCurrency
import com.example.domain.DateUtils
import com.example.ui.components.AnimatedCurrencyText
import com.example.ui.components.BudgetProgressCard
import com.example.ui.components.DashboardSkeleton
import com.example.ui.components.StatCard
import com.example.ui.components.TransactionItem
import com.example.ui.components.VeloEmptyState
import com.example.ui.components.VeloHaptics
import com.example.ui.components.VeloHeader
import com.example.ui.components.VeloStatusBanner
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.theme.VeloTypographyTokens
import com.example.ui.viewmodel.VeloFinanceUiState
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: VeloFinanceUiState,
    onRefresh: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val colors = VeloTheme.colors
    val view = LocalView.current

    val firstName = remember(state.user?.name) {
        state.user?.name?.trim()?.substringBefore(" ")?.ifBlank { "there" } ?: "there"
    }
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val monthSubtitle = remember {
        DateUtils.formatMonthYear(DateUtils.currentMonthZeroIndexed(), DateUtils.currentYear())
    }
    val recentTransactions = remember(state.allTransactions) {
        state.allTransactions.take(5)
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = VeloSpacing.maxContentWidth),
                contentPadding = PaddingValues(
                    horizontal = VeloSpacing.screenHorizontal,
                    vertical = VeloSpacing.md
                ),
                verticalArrangement = Arrangement.spacedBy(VeloSpacing.md)
            ) {
                item {
                    VeloHeader(
                        title = "$greeting, $firstName",
                        subtitle = monthSubtitle,
                        trailing = {
                            IconButton(
                                onClick = {
                                    VeloHaptics.light(view)
                                    onOpenSettings()
                                },
                                modifier = Modifier
                                    .size(VeloSpacing.minTouchTarget)
                                    .clip(CircleShape)
                                    .background(colors.surface)
                                    .border(1.dp, colors.border, CircleShape)
                                    .testTag("dashboard_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.nav_settings),
                                    tint = colors.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                }

                if (!state.bannerMessage.isNullOrBlank()) {
                    item {
                        VeloStatusBanner(
                            message = state.bannerMessage,
                            isError = state.bannerIsError,
                            onDismiss = onDismissBanner
                        )
                    }
                }

                if (!state.dashboardError.isNullOrBlank()) {
                    item {
                        VeloStatusBanner(
                            message = state.dashboardError,
                            isError = true,
                            onRetry = onRefresh
                        )
                    }
                }

                if (state.isDashboardLoading) {
                    item { DashboardSkeleton() }
                } else {
                    item {
                        AvailableBalanceHeroCard(
                            balance = state.summary.availableBalance,
                            onAddTransaction = {
                                VeloHaptics.medium(view)
                                onAddTransaction()
                            }
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(VeloSpacing.sm)
                        ) {
                            StatCard(
                                label = stringResource(R.string.dashboard_total_income),
                                amount = state.summary.totalIncome,
                                icon = Icons.Rounded.ArrowDownward,
                                accentColor = colors.income,
                                accentSoft = colors.incomeSoft,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_income_card")
                            )
                            StatCard(
                                label = stringResource(R.string.dashboard_total_expense),
                                amount = state.summary.totalExpense,
                                icon = Icons.Rounded.ArrowUpward,
                                accentColor = colors.expense,
                                accentSoft = colors.expenseSoft,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_expense_card")
                            )
                        }
                    }

                    item {
                        BudgetProgressCard(
                            status = state.budgetStatus,
                            onConfigureBudget = onOpenSettings
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = VeloSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_recent_transactions),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.primaryText
                            )
                            if (state.allTransactions.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        VeloHaptics.light(view)
                                        onSeeAllTransactions()
                                    },
                                    modifier = Modifier.testTag("dashboard_see_all_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.dashboard_view_all),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.accentBright
                                    )
                                }
                            }
                        }
                    }

                    if (recentTransactions.isEmpty()) {
                        item {
                            VeloEmptyState(
                                icon = Icons.Rounded.ReceiptLong,
                                title = "No transactions yet",
                                description = "Add your first income or expense in ₹ to start tracking your available balance.",
                                actionLabel = "Add Transaction",
                                onAction = onAddTransaction
                            )
                        }
                    } else {
                        items(
                            items = recentTransactions,
                            key = { it.id }
                        ) { tx ->
                            TransactionItem(
                                transaction = tx,
                                onClick = {
                                    VeloHaptics.light(view)
                                    onEditTransaction(tx)
                                }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(VeloSpacing.xl)) }
                }
            }
        }
    }
}

@Composable
private fun AvailableBalanceHeroCard(
    balance: Double,
    onAddTransaction: () -> Unit
) {
    val colors = VeloTheme.colors
    val shape = RoundedCornerShape(VeloRadius.xl)
    val elevation = if (colors.isDark) 0.dp else 8.dp
    val cardBrush = if (colors.isDark) {
        Brush.linearGradient(
            colors = listOf(colors.surfaceGlassHigh, colors.surface, colors.backgroundElevated)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(colors.surface, colors.elevatedSurface.copy(alpha = 0.45f))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        ambientColor = colors.shadowColor,
                        spotColor = colors.shadowColor
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(cardBrush)
            .border(1.dp, colors.borderAccent, shape)
            .padding(VeloSpacing.lg)
            .testTag("dashboard_balance_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.dashboard_available_balance),
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(VeloRadius.pill))
                    .background(colors.accentContainer)
                    .border(1.dp, colors.borderAccent, RoundedCornerShape(VeloRadius.pill))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${VeloCurrency.SYMBOL} ${VeloCurrency.CODE}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentBright
                )
            }
        }

        Spacer(modifier = Modifier.height(VeloSpacing.sm))

        AnimatedCurrencyText(
            amount = balance,
            style = VeloTypographyTokens.BalanceHero,
            color = if (balance < 0) colors.expense else colors.primaryText
        )

        Spacer(modifier = Modifier.height(VeloSpacing.lg))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(VeloRadius.md))
                .background(colors.accent)
                .clickable(onClick = onAddTransaction)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("dashboard_add_tx_button"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_transaction),
                tint = colors.textOnAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Record Transaction",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textOnAccent
            )
        }
    }
}
