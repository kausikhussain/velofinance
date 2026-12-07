package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.domain.DateUtils
import com.example.ui.components.AnalyticsSkeleton
import com.example.ui.components.BudgetVsActualAnalyticsCard
import com.example.ui.components.ExpenseBreakdownCard
import com.example.ui.components.IncomeVsExpenseChartCard
import com.example.ui.components.VeloEmptyState
import com.example.ui.components.VeloHeader
import com.example.ui.components.VeloStatusBanner
import com.example.ui.theme.VeloSpacing
import com.example.ui.viewmodel.VeloFinanceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    state: VeloFinanceUiState,
    onRefresh: () -> Unit,
    onAddTransaction: () -> Unit,
    onOpenSettingsForBudget: () -> Unit
) {
    val monthSubtitle = remember {
        DateUtils.formatMonthYear(DateUtils.currentMonthZeroIndexed(), DateUtils.currentYear())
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
                        title = stringResource(R.string.analytics_title),
                        subtitle = "Insights · $monthSubtitle"
                    )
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
                    item { AnalyticsSkeleton() }
                } else if (state.allTransactions.isEmpty()) {
                    item {
                        VeloEmptyState(
                            icon = Icons.Rounded.BarChart,
                            title = "Not enough data for analytics",
                            description = "Add income and expense transactions in ₹ to unlock your cash flow trends and category breakdown.",
                            actionLabel = "Add Transaction",
                            onAction = onAddTransaction
                        )
                    }
                    item {
                        BudgetVsActualAnalyticsCard(
                            status = state.budgetStatus,
                            onSetBudgetClick = onOpenSettingsForBudget
                        )
                    }
                } else {
                    item {
                        IncomeVsExpenseChartCard(timeline = state.monthlyTimeline)
                    }
                    item {
                        ExpenseBreakdownCard(breakdown = state.categoryBreakdown)
                    }
                    item {
                        BudgetVsActualAnalyticsCard(
                            status = state.budgetStatus,
                            onSetBudgetClick = onOpenSettingsForBudget
                        )
                    }
                    item { Spacer(modifier = Modifier.height(VeloSpacing.xl)) }
                }
            }
        }
    }
}
