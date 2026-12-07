package com.example.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.Transaction
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.TransactionModalSheet
import com.example.ui.components.VeloBackdrop
import com.example.ui.components.VeloHaptics
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LandingScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.viewmodel.AuthMode
import com.example.ui.viewmodel.SessionRoute
import com.example.ui.viewmodel.VeloFinanceUiState
import com.example.ui.viewmodel.VeloFinanceViewModel

private enum class MainTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    TRANSACTIONS("transactions", R.string.nav_transactions, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    ANALYTICS("analytics", R.string.nav_analytics, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun VeloFinanceRoot(
    activity: FragmentActivity,
    state: VeloFinanceUiState,
    viewModel: VeloFinanceViewModel
) {
    val routeKey = when (state.sessionRoute) {
        SessionRoute.Initializing -> "init"
        SessionRoute.Landing -> "landing"
        is SessionRoute.Auth -> "auth"
        SessionRoute.BiometricLock -> "lock"
        SessionRoute.Main -> "main"
    }

    Crossfade(
        targetState = routeKey,
        animationSpec = tween(durationMillis = 220),
        label = "session_route_crossfade"
    ) { key ->
        when (key) {
            "init" -> InitializingSplash()
            "landing" -> LandingScreen(
                onGetStarted = { viewModel.openAuth(AuthMode.REGISTER) },
                onLogin = { viewModel.openAuth(AuthMode.LOGIN) }
            )
            "auth" -> AuthScreen(
                authState = state.authState,
                onBackToLanding = viewModel::returnToLanding,
                onSwitchMode = viewModel::switchAuthMode,
                onLoginSubmit = viewModel::login,
                onRegisterSubmit = viewModel::register
            )
            "lock" -> LockScreen(
                lockState = state.lockState,
                onRequestBiometric = { viewModel.triggerBiometricUnlock(activity) },
                onUsePasswordInstead = viewModel::usePasswordInsteadFromLock
            )
            "main" -> AuthenticatedMainShell(
                activity = activity,
                state = state,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun InitializingSplash() {
    val colors = VeloTheme.colors

    VeloBackdrop(accentGlow = true) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_velofinance_logo_1796652692104),
                contentDescription = stringResource(R.string.cd_brand_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, colors.borderAccent, RoundedCornerShape(20.dp))
            )
            Spacer(modifier = Modifier.height(VeloSpacing.md))
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = colors.accentBright
            )
        }
    }
}

@Composable
private fun AuthenticatedMainShell(
    activity: FragmentActivity,
    state: VeloFinanceUiState,
    viewModel: VeloFinanceViewModel
) {
    val colors = VeloTheme.colors
    val view = LocalView.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MainTab.DASHBOARD.route

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var sheetServerError by remember { mutableStateOf<String?>(null) }
    var pendingDeleteTransaction by remember { mutableStateOf<Transaction?>(null) }

    fun navigateToTab(tab: MainTab) {
        if (currentRoute == tab.route) return
        VeloHaptics.light(view)
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openAddModal() {
        editingTransaction = null
        sheetServerError = null
        showTransactionSheet = true
    }

    fun openEditModal(transaction: Transaction) {
        editingTransaction = transaction
        sheetServerError = null
        showTransactionSheet = true
    }

    if (showTransactionSheet) {
        TransactionModalSheet(
            existingTransaction = editingTransaction,
            isSaving = state.isMutatingTransaction,
            serverError = sheetServerError,
            onDismiss = {
                showTransactionSheet = false
                editingTransaction = null
                sheetServerError = null
            },
            onSave = { existingId, type, amount, category, note, epochMillis ->
                sheetServerError = null
                viewModel.saveTransaction(
                    existingId = existingId,
                    type = type,
                    amount = amount,
                    category = category,
                    note = note,
                    epochMillis = epochMillis,
                    onSuccess = {
                        showTransactionSheet = false
                        editingTransaction = null
                        sheetServerError = null
                    },
                    onError = { err ->
                        sheetServerError = err
                    }
                )
            }
        )
    }

    pendingDeleteTransaction?.let { tx ->
        ConfirmDialog(
            title = stringResource(R.string.transactions_delete_title),
            message = stringResource(R.string.transactions_delete_message),
            confirmText = stringResource(R.string.action_delete),
            isDestructive = true,
            isLoading = state.isMutatingTransaction,
            onConfirm = {
                val id = tx.id
                pendingDeleteTransaction = null
                viewModel.deleteTransaction(id)
            },
            onDismiss = { pendingDeleteTransaction = null }
        )
    }

    VeloBackdrop(accentGlow = true) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    NavigationRail(
                        containerColor = colors.tabBarBackground,
                        contentColor = colors.primaryText,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(VeloSpacing.md))
                        MainTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.accentBright,
                                    selectedTextColor = colors.accentBright,
                                    indicatorColor = colors.accentContainer,
                                    unselectedIconColor = colors.secondaryText,
                                    unselectedTextColor = colors.secondaryText
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        MainTabNavHost(
                            navController = navController,
                            activity = activity,
                            state = state,
                            viewModel = viewModel,
                            onAddTransaction = ::openAddModal,
                            onEditTransaction = ::openEditModal,
                            onRequestDelete = { pendingDeleteTransaction = it },
                            onNavigateTab = ::navigateToTab
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.statusBars,
                    bottomBar = {
                        Column(
                            modifier = Modifier.background(colors.tabBarBackground)
                        ) {
                            HorizontalDivider(color = colors.border, thickness = 1.dp)
                            NavigationBar(
                                containerColor = Color.Transparent,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 0.dp
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = colors.accentBright,
                                            selectedTextColor = colors.accentBright,
                                            indicatorColor = colors.accentContainer,
                                            unselectedIconColor = colors.secondaryText,
                                            unselectedTextColor = colors.secondaryText
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        MainTabNavHost(
                            navController = navController,
                            activity = activity,
                            state = state,
                            viewModel = viewModel,
                            onAddTransaction = ::openAddModal,
                            onEditTransaction = ::openEditModal,
                            onRequestDelete = { pendingDeleteTransaction = it },
                            onNavigateTab = ::navigateToTab
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainTabNavHost(
    navController: androidx.navigation.NavHostController,
    activity: FragmentActivity,
    state: VeloFinanceUiState,
    viewModel: VeloFinanceViewModel,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onRequestDelete: (Transaction) -> Unit,
    onNavigateTab: (MainTab) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = MainTab.DASHBOARD.route
    ) {
        composable(MainTab.DASHBOARD.route) {
            DashboardScreen(
                state = state,
                onRefresh = { viewModel.refreshAllData(isPullRefresh = true) },
                onAddTransaction = onAddTransaction,
                onEditTransaction = onEditTransaction,
                onSeeAllTransactions = { onNavigateTab(MainTab.TRANSACTIONS) },
                onOpenSettings = { onNavigateTab(MainTab.SETTINGS) },
                onDismissBanner = viewModel::clearBanner
            )
        }
        composable(MainTab.TRANSACTIONS.route) {
            TransactionsScreen(
                state = state,
                onRefresh = { viewModel.refreshAllData(isPullRefresh = true) },
                onSearchChange = viewModel::updateSearchQuery,
                onTypeFilterChange = viewModel::updateTypeFilter,
                onCategoryFilterChange = viewModel::updateCategoryFilter,
                onSortChange = viewModel::updateSortOption,
                onClearFilters = viewModel::clearTransactionFilters,
                onAddTransaction = onAddTransaction,
                onEditTransaction = onEditTransaction,
                onRequestDeleteTransaction = onRequestDelete,
                onDismissBanner = viewModel::clearBanner
            )
        }
        composable(MainTab.ANALYTICS.route) {
            AnalyticsScreen(
                state = state,
                onRefresh = { viewModel.refreshAllData(isPullRefresh = true) },
                onAddTransaction = onAddTransaction,
                onOpenSettingsForBudget = { onNavigateTab(MainTab.SETTINGS) }
            )
        }
        composable(MainTab.SETTINGS.route) {
            SettingsScreen(
                state = state,
                onSaveProfile = viewModel::updateProfile,
                onSaveBudget = viewModel::updateMonthlyBudget,
                onSelectThemeMode = viewModel::setThemeMode,
                onToggleBiometric = { enabled ->
                    viewModel.toggleBiometricLogin(enabled, activity)
                },
                onLogout = viewModel::logout,
                onDismissBanner = viewModel::clearBanner,
                onDismissBiometricStatus = viewModel::clearBiometricStatus
            )
        }
    }
}
