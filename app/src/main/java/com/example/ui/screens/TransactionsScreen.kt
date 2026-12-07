package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Transaction
import com.example.data.model.TransactionCategories
import com.example.data.model.TransactionSort
import com.example.data.model.TransactionType
import com.example.ui.components.TransactionItem
import com.example.ui.components.TransactionsSkeleton
import com.example.ui.components.VeloEmptyState
import com.example.ui.components.VeloHaptics
import com.example.ui.components.VeloHeader
import com.example.ui.components.VeloStatusBanner
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.viewmodel.VeloFinanceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: VeloFinanceUiState,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onSortChange: (TransactionSort) -> Unit,
    onClearFilters: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onRequestDeleteTransaction: (Transaction) -> Unit,
    onDismissBanner: () -> Unit
) {
    val colors = VeloTheme.colors
    val view = LocalView.current
    val filter = state.filterState
    val hasActiveFilters = filter.searchQuery.isNotBlank() ||
        filter.typeFilter != null ||
        !filter.categoryFilter.isNullOrBlank() ||
        filter.sort != TransactionSort.DATE_DESC

    var showCategoryMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val availableCategories = remember(state.allTransactions, filter.typeFilter) {
        val base = when (filter.typeFilter) {
            TransactionType.INCOME -> TransactionCategories.incomeCategories
            TransactionType.EXPENSE -> TransactionCategories.expenseCategories
            null -> TransactionCategories.allCategories
        }
        val fromData = state.allTransactions.map { it.category }
        (base + fromData).distinct()
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                        start = VeloSpacing.screenHorizontal,
                        end = VeloSpacing.screenHorizontal,
                        top = VeloSpacing.md,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(VeloSpacing.sm)
                ) {
                    item {
                        VeloHeader(
                            title = stringResource(R.string.transactions_title),
                            subtitle = "${state.filteredTransactions.size} entries shown"
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = filter.searchQuery,
                            onValueChange = onSearchChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("transactions_search_input"),
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.transactions_search_hint),
                                    color = colors.tertiaryText,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = colors.secondaryText
                                )
                            },
                            trailingIcon = {
                                if (filter.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search",
                                            tint = colors.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.primaryText),
                            shape = RoundedCornerShape(VeloRadius.md),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = if (colors.isDark) colors.elevatedSurface else colors.surface,
                                unfocusedContainerColor = if (colors.isDark) colors.surface else colors.surface,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.borderStrong,
                                cursorColor = colors.accentBright
                            )
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterPill(
                                label = "All",
                                selected = filter.typeFilter == null,
                                onClick = {
                                    VeloHaptics.light(view)
                                    onTypeFilterChange(null)
                                },
                                testTag = "filter_type_all"
                            )
                            FilterPill(
                                label = "Income",
                                selected = filter.typeFilter == TransactionType.INCOME,
                                onClick = {
                                    VeloHaptics.light(view)
                                    onTypeFilterChange(TransactionType.INCOME)
                                },
                                testTag = "filter_type_income"
                            )
                            FilterPill(
                                label = "Expenses",
                                selected = filter.typeFilter == TransactionType.EXPENSE,
                                onClick = {
                                    VeloHaptics.light(view)
                                    onTypeFilterChange(TransactionType.EXPENSE)
                                },
                                testTag = "filter_type_expense"
                            )

                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(VeloRadius.pill))
                                        .background(
                                            if (filter.categoryFilter != null) colors.accentContainer
                                            else colors.surface
                                        )
                                        .border(
                                            1.dp,
                                            if (filter.categoryFilter != null) colors.accent
                                            else colors.borderStrong,
                                            RoundedCornerShape(VeloRadius.pill)
                                        )
                                        .clickable {
                                            VeloHaptics.light(view)
                                            showCategoryMenu = true
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("filter_category_button"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FilterList,
                                        contentDescription = null,
                                        tint = if (filter.categoryFilter != null) colors.accentBright else colors.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = filter.categoryFilter ?: "Category",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (filter.categoryFilter != null) colors.accentBright else colors.secondaryText
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showCategoryMenu,
                                    onDismissRequest = { showCategoryMenu = false },
                                    containerColor = if (colors.isDark) colors.elevatedSurface else colors.surface
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Categories", color = colors.primaryText) },
                                        onClick = {
                                            showCategoryMenu = false
                                            VeloHaptics.light(view)
                                            onCategoryFilterChange(null)
                                        }
                                    )
                                    availableCategories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = cat,
                                                    color = if (filter.categoryFilter == cat) colors.accentBright else colors.primaryText
                                                )
                                            },
                                            onClick = {
                                                showCategoryMenu = false
                                                VeloHaptics.light(view)
                                                onCategoryFilterChange(cat)
                                            }
                                        )
                                    }
                                }
                            }

                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(VeloRadius.pill))
                                        .background(colors.surface)
                                        .border(1.dp, colors.borderStrong, RoundedCornerShape(VeloRadius.pill))
                                        .clickable {
                                            VeloHaptics.light(view)
                                            showSortMenu = true
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("filter_sort_button"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = null,
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = filter.sort.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.secondaryText
                                    )
                                }

                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false },
                                    containerColor = if (colors.isDark) colors.elevatedSurface else colors.surface
                                ) {
                                    TransactionSort.entries.forEach { sortOption ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = sortOption.label,
                                                    color = if (filter.sort == sortOption) colors.accentBright else colors.primaryText
                                                )
                                            },
                                            onClick = {
                                                showSortMenu = false
                                                VeloHaptics.light(view)
                                                onSortChange(sortOption)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (hasActiveFilters) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = {
                                    VeloHaptics.light(view)
                                    onClearFilters()
                                }) {
                                    Text(
                                        text = "Reset Filters",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentBright
                                    )
                                }
                            }
                        }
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

                    if (!state.transactionsError.isNullOrBlank()) {
                        item {
                            VeloStatusBanner(
                                message = state.transactionsError,
                                isError = true,
                                onRetry = onRefresh
                            )
                        }
                    }

                    if (state.isTransactionsLoading) {
                        item { TransactionsSkeleton() }
                    } else if (state.filteredTransactions.isEmpty()) {
                        item {
                            if (hasActiveFilters) {
                                VeloEmptyState(
                                    icon = Icons.Rounded.Search,
                                    title = "No matching transactions",
                                    description = "Try clearing your search or adjusting the type and category filters.",
                                    actionLabel = "Reset Filters",
                                    onAction = onClearFilters
                                )
                            } else {
                                VeloEmptyState(
                                    icon = Icons.Rounded.ReceiptLong,
                                    title = "No transactions recorded",
                                    description = "Tap the + button to add your first income or expense entry in ₹.",
                                    actionLabel = "Add Transaction",
                                    onAction = onAddTransaction
                                )
                            }
                        }
                    } else {
                        items(
                            items = state.filteredTransactions,
                            key = { it.id }
                        ) { tx ->
                            TransactionItem(
                                transaction = tx,
                                showActions = true,
                                onClick = {
                                    VeloHaptics.light(view)
                                    onEditTransaction(tx)
                                },
                                onEdit = {
                                    VeloHaptics.light(view)
                                    onEditTransaction(tx)
                                },
                                onDelete = {
                                    VeloHaptics.medium(view)
                                    onRequestDeleteTransaction(tx)
                                }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                VeloHaptics.medium(view)
                onAddTransaction()
            },
            containerColor = colors.accent,
            contentColor = colors.textOnAccent,
            shape = RoundedCornerShape(VeloRadius.md),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(VeloSpacing.md)
                .testTag("transactions_add_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_transaction)
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = VeloTheme.colors

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(VeloRadius.pill))
            .background(if (selected) colors.accentContainer else colors.surface)
            .border(
                1.dp,
                if (selected) colors.accent else colors.borderStrong,
                RoundedCornerShape(VeloRadius.pill)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.accentBright else colors.secondaryText
        )
    }
}
