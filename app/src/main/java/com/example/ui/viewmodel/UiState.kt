package com.example.ui.viewmodel

import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.TransactionSort
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.domain.CategoryBreakdownItem
import com.example.domain.FinancialSummary
import com.example.domain.MonthlyBudgetStatus
import com.example.domain.MonthlyCashFlowPoint
import com.example.ui.theme.ThemeMode

enum class AuthMode {
    LOGIN,
    REGISTER
}

sealed interface SessionRoute {
    data object Initializing : SessionRoute
    data object Landing : SessionRoute
    data class Auth(
        val initialMode: AuthMode = AuthMode.LOGIN,
        val noticeMessage: String? = null
    ) : SessionRoute
    data object BiometricLock : SessionRoute
    data object Main : SessionRoute
}

data class LockScreenState(
    val isAuthenticating: Boolean = false,
    val isValidatingSession: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val isLockout: Boolean = false,
    val isNetworkError: Boolean = false,
    val hasUnlockedTokenInMemory: Boolean = false
)

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val noticeMessage: String? = null
)

data class TransactionsFilterState(
    val searchQuery: String = "",
    val typeFilter: TransactionType? = null,
    val categoryFilter: String? = null,
    val sort: TransactionSort = TransactionSort.DATE_DESC
)

data class VeloFinanceUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val sessionRoute: SessionRoute = SessionRoute.Initializing,
    val authState: AuthUiState = AuthUiState(),
    val lockState: LockScreenState = LockScreenState(),
    val user: UserProfile? = null,
    val allTransactions: List<Transaction> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val currentBudget: Budget? = null,
    val summary: FinancialSummary = FinancialSummary(0.0, 0.0, 0.0),
    val budgetStatus: MonthlyBudgetStatus? = null,
    val categoryBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val monthlyTimeline: List<MonthlyCashFlowPoint> = emptyList(),
    val filterState: TransactionsFilterState = TransactionsFilterState(),
    val isDashboardLoading: Boolean = false,
    val isTransactionsLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isMutatingTransaction: Boolean = false,
    val isSavingProfile: Boolean = false,
    val isSavingBudget: Boolean = false,
    val biometricEnabled: Boolean = false,
    val biometricStatusMessage: String? = null,
    val biometricStatusIsError: Boolean = false,
    val dashboardError: String? = null,
    val transactionsError: String? = null,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false
)
