package com.example.ui.viewmodel

import android.app.Application
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.TransactionSort
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.remote.ApiClient
import com.example.data.remote.AuthTokenHolder
import com.example.data.repository.ApiResult
import com.example.data.repository.VeloFinanceRepository
import com.example.data.security.BiometricAvailability
import com.example.data.security.BiometricCryptoManager
import com.example.data.security.BiometricCryptoResult
import com.example.data.security.ThemePreferences
import com.example.data.security.TokenStorage
import com.example.domain.DateUtils
import com.example.domain.FinancialCalculator
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VeloFinanceViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenHolder = AuthTokenHolder()
    private val api = ApiClient.create(tokenHolder)
    private val repository = VeloFinanceRepository(api, tokenHolder)
    private val biometricCrypto = BiometricCryptoManager()
    private val tokenStorage = TokenStorage(application.applicationContext, biometricCrypto)
    private val themePreferences = ThemePreferences(application.applicationContext)

    private val _uiState = MutableStateFlow(VeloFinanceUiState())
    val uiState: StateFlow<VeloFinanceUiState> = _uiState.asStateFlow()

    private var searchDebounceJob: Job? = null

    init {
        observeThemePreference()
        bootstrapSession()
    }

    private fun observeThemePreference() {
        viewModelScope.launch {
            themePreferences.themeModeFlow.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    // --- Session Bootstrap ---

    private fun bootstrapSession() {
        viewModelScope.launch {
            val savedTheme = themePreferences.getThemeMode()
            _uiState.update { it.copy(themeMode = savedTheme) }

            val biometricEnabled = tokenStorage.isBiometricEnabled()
            if (biometricEnabled) {
                _uiState.update {
                    it.copy(
                        sessionRoute = SessionRoute.BiometricLock,
                        biometricEnabled = true,
                        lockState = LockScreenState()
                    )
                }
                return@launch
            }

            val standardToken = tokenStorage.loadStandardSessionToken()
            if (standardToken.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        sessionRoute = SessionRoute.Landing,
                        biometricEnabled = false
                    )
                }
                return@launch
            }

            repository.setActiveToken(standardToken)
            when (val meResult = repository.fetchMe()) {
                is ApiResult.Success -> {
                    enterAuthenticatedSession(meResult.data, biometricOn = false)
                }
                is ApiResult.Unauthorized -> {
                    tokenStorage.clearAll()
                    repository.clearActiveToken()
                    _uiState.update {
                        it.copy(
                            sessionRoute = SessionRoute.Auth(AuthMode.LOGIN, meResult.message),
                            authState = AuthUiState(
                                mode = AuthMode.LOGIN,
                                noticeMessage = meResult.message
                            ),
                            biometricEnabled = false
                        )
                    }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            sessionRoute = SessionRoute.Auth(AuthMode.LOGIN, meResult.message),
                            authState = AuthUiState(
                                mode = AuthMode.LOGIN,
                                noticeMessage = meResult.message
                            ),
                            biometricEnabled = false
                        )
                    }
                }
                is ApiResult.Failure -> {
                    tokenStorage.clearAll()
                    repository.clearActiveToken()
                    _uiState.update {
                        it.copy(
                            sessionRoute = SessionRoute.Landing,
                            biometricEnabled = false
                        )
                    }
                }
            }
        }
    }

    // --- Navigation Helpers ---

    fun openAuth(mode: AuthMode, notice: String? = null) {
        _uiState.update {
            it.copy(
                sessionRoute = SessionRoute.Auth(mode, notice),
                authState = AuthUiState(
                    mode = mode,
                    noticeMessage = notice
                )
            )
        }
    }

    fun switchAuthMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                authState = it.authState.copy(
                    mode = mode,
                    errorMessage = null
                )
            )
        }
    }

    fun returnToLanding() {
        _uiState.update {
            it.copy(
                sessionRoute = SessionRoute.Landing,
                authState = AuthUiState()
            )
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, bannerIsError = false) }
    }

    fun clearBiometricStatus() {
        _uiState.update { it.copy(biometricStatusMessage = null, biometricStatusIsError = false) }
    }

    // --- Authentication ---

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authState = it.authState.copy(
                        isSubmitting = true,
                        errorMessage = null,
                        noticeMessage = null
                    )
                )
            }

            when (val result = repository.login(email, password)) {
                is ApiResult.Success -> {
                    val token = result.data.token
                    repository.setActiveToken(token)
                    tokenStorage.saveStandardSessionToken(token)

                    val profile = result.data.user ?: when (val me = repository.fetchMe()) {
                        is ApiResult.Success -> me.data
                        is ApiResult.Unauthorized -> {
                            handleAuthFailure(me.message)
                            return@launch
                        }
                        is ApiResult.NetworkError -> {
                            handleAuthFailure(me.message)
                            return@launch
                        }
                        is ApiResult.Failure -> {
                            handleAuthFailure(me.message)
                            return@launch
                        }
                    }

                    enterAuthenticatedSession(profile, biometricOn = false)
                }
                is ApiResult.Unauthorized -> handleAuthFailure(result.message)
                is ApiResult.NetworkError -> handleAuthFailure(result.message)
                is ApiResult.Failure -> handleAuthFailure(result.message)
            }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        initialBalance: Double
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authState = it.authState.copy(
                        isSubmitting = true,
                        errorMessage = null,
                        noticeMessage = null
                    )
                )
            }

            when (val result = repository.register(name, email, password, initialBalance)) {
                is ApiResult.Success -> {
                    val token = result.data.token
                    repository.setActiveToken(token)
                    tokenStorage.saveStandardSessionToken(token)

                    val profile = result.data.user ?: when (val me = repository.fetchMe()) {
                        is ApiResult.Success -> me.data
                        is ApiResult.Unauthorized -> {
                            handleAuthFailure(me.message)
                            return@launch
                        }
                        is ApiResult.NetworkError -> {
                            handleAuthFailure(me.message)
                            return@launch
                        }
                        is ApiResult.Failure -> {
                            handleAuthFailure(me.message)
                            return@launch
                        }
                    }

                    enterAuthenticatedSession(profile, biometricOn = false)
                }
                is ApiResult.Unauthorized -> handleAuthFailure(result.message)
                is ApiResult.NetworkError -> handleAuthFailure(result.message)
                is ApiResult.Failure -> handleAuthFailure(result.message)
            }
        }
    }

    private fun handleAuthFailure(message: String) {
        _uiState.update {
            it.copy(
                authState = it.authState.copy(
                    isSubmitting = false,
                    errorMessage = message
                )
            )
        }
    }

    // --- Biometric Lock Screen Flow ---

    fun triggerBiometricUnlock(activity: FragmentActivity) {
        val currentLock = _uiState.value.lockState
        if (currentLock.isAuthenticating || currentLock.isValidatingSession) return

        if (currentLock.hasUnlockedTokenInMemory && !repository.getActiveToken().isNullOrBlank()) {
            validateUnlockedBiometricToken()
            return
        }

        viewModelScope.launch {
            val availability = biometricCrypto.checkBiometricAvailability(activity)
            if (availability is BiometricAvailability.Unavailable) {
                _uiState.update {
                    it.copy(
                        lockState = LockScreenState(
                            statusMessage = availability.reason,
                            isError = true
                        )
                    )
                }
                return@launch
            }

            val blob = tokenStorage.getEncryptedBiometricBlob()
            if (blob.isNullOrBlank()) {
                tokenStorage.clearBiometricOnly()
                openAuth(
                    AuthMode.LOGIN,
                    "Fingerprint session unavailable. Please sign in with your password."
                )
                return@launch
            }

            _uiState.update {
                it.copy(
                    lockState = it.lockState.copy(
                        isAuthenticating = true,
                        statusMessage = null,
                        isError = false,
                        isLockout = false,
                        isNetworkError = false
                    )
                )
            }

            biometricCrypto.decryptWithBiometric(
                activity = activity,
                encryptedBlob = blob,
                title = "Unlock VeloFinance",
                subtitle = "Confirm your fingerprint to access your account",
                negativeButtonText = "Use Password"
            ) { result ->
                when (result) {
                    is BiometricCryptoResult.Success -> {
                        repository.setActiveToken(result.payload)
                        _uiState.update {
                            it.copy(
                                lockState = it.lockState.copy(
                                    isAuthenticating = false,
                                    hasUnlockedTokenInMemory = true
                                )
                            )
                        }
                        validateUnlockedBiometricToken()
                    }
                    is BiometricCryptoResult.Cancelled -> {
                        _uiState.update {
                            it.copy(
                                lockState = LockScreenState(
                                    statusMessage = "Authentication cancelled. Tap below to try again or sign in with your password.",
                                    isError = false
                                )
                            )
                        }
                    }
                    is BiometricCryptoResult.Lockout -> {
                        _uiState.update {
                            it.copy(
                                lockState = LockScreenState(
                                    statusMessage = "Too many failed attempts. Fingerprint login is temporarily locked. Please use your password.",
                                    isError = true,
                                    isLockout = true
                                )
                            )
                        }
                    }
                    is BiometricCryptoResult.KeyInvalidated -> {
                        viewModelScope.launch {
                            tokenStorage.clearBiometricOnly()
                            repository.clearActiveToken()
                            openAuth(
                                AuthMode.LOGIN,
                                "Device biometrics changed. Sign in with your password to re-enable Fingerprint Login."
                            )
                        }
                    }
                    is BiometricCryptoResult.Error -> {
                        _uiState.update {
                            it.copy(
                                lockState = LockScreenState(
                                    statusMessage = result.message,
                                    isError = true
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun validateUnlockedBiometricToken() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    lockState = it.lockState.copy(
                        isValidatingSession = true,
                        statusMessage = "Verifying session…",
                        isError = false,
                        isNetworkError = false
                    )
                )
            }

            when (val meResult = repository.fetchMe()) {
                is ApiResult.Success -> {
                    enterAuthenticatedSession(meResult.data, biometricOn = true)
                }
                is ApiResult.Unauthorized -> {
                    tokenStorage.clearAll()
                    repository.clearActiveToken()
                    openAuth(
                        AuthMode.LOGIN,
                        "Your session has expired. Please sign in with your password."
                    )
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            lockState = it.lockState.copy(
                                isValidatingSession = false,
                                statusMessage = meResult.message,
                                isError = true,
                                isNetworkError = true
                            )
                        )
                    }
                }
                is ApiResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            lockState = it.lockState.copy(
                                isValidatingSession = false,
                                statusMessage = meResult.message,
                                isError = true,
                                isNetworkError = false
                            )
                        )
                    }
                }
            }
        }
    }

    fun usePasswordInsteadFromLock() {
        repository.clearActiveToken()
        _uiState.update {
            it.copy(
                lockState = LockScreenState(),
                sessionRoute = SessionRoute.Auth(AuthMode.LOGIN, null),
                authState = AuthUiState(mode = AuthMode.LOGIN)
            )
        }
    }

    // --- Settings: Toggle Fingerprint Login ---

    fun toggleBiometricLogin(enabled: Boolean, activity: FragmentActivity) {
        if (!enabled) {
            viewModelScope.launch {
                val activeJwt = repository.getActiveToken()
                if (!activeJwt.isNullOrBlank()) {
                    tokenStorage.disableBiometricKeepSession(activeJwt)
                } else {
                    tokenStorage.clearBiometricOnly()
                }
                _uiState.update {
                    it.copy(
                        biometricEnabled = false,
                        biometricStatusMessage = "Fingerprint login disabled. Your current session remains active.",
                        biometricStatusIsError = false
                    )
                }
            }
            return
        }

        val availability = biometricCrypto.checkBiometricAvailability(activity)
        if (availability is BiometricAvailability.Unavailable) {
            _uiState.update {
                it.copy(
                    biometricEnabled = false,
                    biometricStatusMessage = availability.reason,
                    biometricStatusIsError = true
                )
            }
            return
        }

        val activeJwt = repository.getActiveToken()
        if (activeJwt.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    biometricEnabled = false,
                    biometricStatusMessage = "Active session not found. Please sign in again.",
                    biometricStatusIsError = true
                )
            }
            return
        }

        biometricCrypto.encryptWithBiometric(
            activity = activity,
            plainToken = activeJwt,
            title = "Enable Fingerprint Login",
            subtitle = "Confirm your fingerprint to protect your VeloFinance session",
            negativeButtonText = "Cancel"
        ) { result ->
            viewModelScope.launch {
                when (result) {
                    is BiometricCryptoResult.Success -> {
                        tokenStorage.saveBiometricSealedToken(result.payload)
                        _uiState.update {
                            it.copy(
                                biometricEnabled = true,
                                biometricStatusMessage = "Fingerprint login is now enabled for this device.",
                                biometricStatusIsError = false
                            )
                        }
                    }
                    is BiometricCryptoResult.Cancelled -> {
                        _uiState.update {
                            it.copy(
                                biometricEnabled = false,
                                biometricStatusMessage = "Fingerprint setup was cancelled.",
                                biometricStatusIsError = false
                            )
                        }
                    }
                    is BiometricCryptoResult.Lockout -> {
                        _uiState.update {
                            it.copy(
                                biometricEnabled = false,
                                biometricStatusMessage = "Biometric sensor is temporarily locked. Try again shortly.",
                                biometricStatusIsError = true
                            )
                        }
                    }
                    is BiometricCryptoResult.KeyInvalidated -> {
                        _uiState.update {
                            it.copy(
                                biometricEnabled = false,
                                biometricStatusMessage = "Biometric key could not be initialized. Check your fingerprint settings.",
                                biometricStatusIsError = true
                            )
                        }
                    }
                    is BiometricCryptoResult.Error -> {
                        _uiState.update {
                            it.copy(
                                biometricEnabled = false,
                                biometricStatusMessage = result.message,
                                biometricStatusIsError = true
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Logout ---

    fun logout() {
        viewModelScope.launch {
            searchDebounceJob?.cancel()
            tokenStorage.clearAll()
            repository.clearActiveToken()
            val preservedTheme = _uiState.value.themeMode
            _uiState.value = VeloFinanceUiState(
                themeMode = preservedTheme,
                sessionRoute = SessionRoute.Auth(AuthMode.LOGIN, null),
                authState = AuthUiState(mode = AuthMode.LOGIN),
                biometricEnabled = false
            )
        }
    }

    // --- Authenticated Data Loading ---

    private fun enterAuthenticatedSession(profile: UserProfile, biometricOn: Boolean) {
        _uiState.update {
            it.copy(
                sessionRoute = SessionRoute.Main,
                authState = AuthUiState(),
                lockState = LockScreenState(),
                user = profile,
                biometricEnabled = biometricOn,
                isDashboardLoading = true,
                isTransactionsLoading = true,
                dashboardError = null,
                transactionsError = null
            )
        }
        refreshAllData(isPullRefresh = false)
    }

    fun refreshAllData(isPullRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRefreshing = isPullRefresh,
                    isDashboardLoading = !isPullRefresh && it.allTransactions.isEmpty(),
                    isTransactionsLoading = !isPullRefresh && it.filteredTransactions.isEmpty(),
                    dashboardError = null,
                    transactionsError = null
                )
            }

            val filter = _uiState.value.filterState
            val hasActiveFilters = filter.searchQuery.isNotBlank() ||
                filter.typeFilter != null ||
                !filter.categoryFilter.isNullOrBlank() ||
                filter.sort != TransactionSort.DATE_DESC

            val allTxDeferred = async { repository.fetchTransactions(sort = TransactionSort.DATE_DESC) }
            val filteredTxDeferred = if (hasActiveFilters) {
                async {
                    repository.fetchTransactions(
                        search = filter.searchQuery,
                        type = filter.typeFilter,
                        category = filter.categoryFilter,
                        sort = filter.sort
                    )
                }
            } else null
            val budgetDeferred = async { repository.fetchCurrentBudget() }

            val allTxRes = allTxDeferred.await()
            val filteredTxRes = filteredTxDeferred?.await()
            val budgetRes = budgetDeferred.await()

            if (allTxRes is ApiResult.Unauthorized ||
                filteredTxRes is ApiResult.Unauthorized ||
                budgetRes is ApiResult.Unauthorized
            ) {
                handleExpiredSession()
                return@launch
            }

            val currentUser = _uiState.value.user
            val allTransactions = when (allTxRes) {
                is ApiResult.Success -> allTxRes.data.sortedByDescending { it.epochMillis }
                else -> _uiState.value.allTransactions
            }

            val filteredList = when {
                filteredTxRes is ApiResult.Success -> FinancialCalculator.filterAndSort(
                    filteredTxRes.data,
                    filter.searchQuery,
                    filter.typeFilter,
                    filter.categoryFilter,
                    filter.sort
                )
                allTxRes is ApiResult.Success -> FinancialCalculator.filterAndSort(
                    allTransactions,
                    filter.searchQuery,
                    filter.typeFilter,
                    filter.categoryFilter,
                    filter.sort
                )
                else -> _uiState.value.filteredTransactions
            }

            val budget = when (budgetRes) {
                is ApiResult.Success -> budgetRes.data
                else -> _uiState.value.currentBudget
            }

            val errorMsg = when {
                allTxRes is ApiResult.NetworkError -> allTxRes.message
                allTxRes is ApiResult.Failure -> allTxRes.message
                budgetRes is ApiResult.NetworkError -> budgetRes.message
                budgetRes is ApiResult.Failure -> budgetRes.message
                else -> null
            }

            val derived = computeDerivedMetrics(currentUser, allTransactions, budget)

            _uiState.update {
                it.copy(
                    allTransactions = allTransactions,
                    filteredTransactions = filteredList,
                    currentBudget = budget,
                    summary = derived.summary,
                    budgetStatus = derived.budgetStatus,
                    categoryBreakdown = derived.breakdown,
                    monthlyTimeline = derived.timeline,
                    isDashboardLoading = false,
                    isTransactionsLoading = false,
                    isRefreshing = false,
                    dashboardError = errorMsg,
                    transactionsError = errorMsg
                )
            }
        }
    }

    // --- Transactions Search, Filter, Sort ---

    fun updateSearchQuery(query: String) {
        _uiState.update {
            it.copy(filterState = it.filterState.copy(searchQuery = query))
        }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(280)
            fetchFilteredTransactions()
        }
    }

    fun updateTypeFilter(type: TransactionType?) {
        _uiState.update {
            it.copy(filterState = it.filterState.copy(typeFilter = type))
        }
        fetchFilteredTransactions()
    }

    fun updateCategoryFilter(category: String?) {
        _uiState.update {
            it.copy(filterState = it.filterState.copy(categoryFilter = category))
        }
        fetchFilteredTransactions()
    }

    fun updateSortOption(sort: TransactionSort) {
        _uiState.update {
            it.copy(filterState = it.filterState.copy(sort = sort))
        }
        fetchFilteredTransactions()
    }

    fun clearTransactionFilters() {
        _uiState.update {
            it.copy(filterState = TransactionsFilterState())
        }
        fetchFilteredTransactions()
    }

    private fun fetchFilteredTransactions() {
        viewModelScope.launch {
            val filter = _uiState.value.filterState
            _uiState.update { it.copy(isTransactionsLoading = true, transactionsError = null) }

            when (val res = repository.fetchTransactions(
                search = filter.searchQuery,
                type = filter.typeFilter,
                category = filter.categoryFilter,
                sort = filter.sort
            )) {
                is ApiResult.Success -> {
                    val normalized = FinancialCalculator.filterAndSort(
                        res.data,
                        filter.searchQuery,
                        filter.typeFilter,
                        filter.categoryFilter,
                        filter.sort
                    )
                    _uiState.update {
                        it.copy(
                            filteredTransactions = normalized,
                            isTransactionsLoading = false,
                            transactionsError = null
                        )
                    }
                }
                is ApiResult.Unauthorized -> handleExpiredSession()
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isTransactionsLoading = false,
                            transactionsError = res.message
                        )
                    }
                }
                is ApiResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isTransactionsLoading = false,
                            transactionsError = res.message
                        )
                    }
                }
            }
        }
    }

    // --- Transactions CRUD ---

    fun saveTransaction(
        existingId: String?,
        type: TransactionType,
        amount: Double,
        category: String,
        note: String,
        epochMillis: Long,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingTransaction = true) }

            val result = if (existingId.isNullOrBlank()) {
                repository.createTransaction(type, amount, category, note, epochMillis)
            } else {
                repository.updateTransaction(existingId, type, amount, category, note, epochMillis)
            }

            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingTransaction = false,
                            bannerMessage = if (existingId == null) "Transaction added." else "Transaction updated.",
                            bannerIsError = false
                        )
                    }
                    onSuccess()
                    refreshAllData(isPullRefresh = false)
                }
                is ApiResult.Unauthorized -> {
                    _uiState.update { it.copy(isMutatingTransaction = false) }
                    handleExpiredSession()
                }
                is ApiResult.NetworkError -> {
                    _uiState.update { it.copy(isMutatingTransaction = false) }
                    onError(result.message)
                }
                is ApiResult.Failure -> {
                    _uiState.update { it.copy(isMutatingTransaction = false) }
                    onError(result.message)
                }
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingTransaction = true) }

            when (val res = repository.deleteTransaction(id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutatingTransaction = false,
                            bannerMessage = "Transaction deleted.",
                            bannerIsError = false
                        )
                    }
                    refreshAllData(isPullRefresh = false)
                }
                is ApiResult.Unauthorized -> {
                    _uiState.update { it.copy(isMutatingTransaction = false) }
                    handleExpiredSession()
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isMutatingTransaction = false,
                            bannerMessage = res.message,
                            bannerIsError = true
                        )
                    }
                }
                is ApiResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isMutatingTransaction = false,
                            bannerMessage = res.message,
                            bannerIsError = true
                        )
                    }
                }
            }
        }
    }

    // --- Profile & Budget Updates ---

    fun updateProfile(
        name: String,
        initialBalance: Double
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true, bannerMessage = null) }

            when (val res = repository.updateProfile(name, initialBalance)) {
                is ApiResult.Success -> {
                    val updatedUser = res.data
                    val derived = computeDerivedMetrics(
                        updatedUser,
                        _uiState.value.allTransactions,
                        _uiState.value.currentBudget
                    )
                    _uiState.update {
                        it.copy(
                            user = updatedUser,
                            summary = derived.summary,
                            budgetStatus = derived.budgetStatus,
                            categoryBreakdown = derived.breakdown,
                            monthlyTimeline = derived.timeline,
                            isSavingProfile = false,
                            bannerMessage = "Profile updated.",
                            bannerIsError = false
                        )
                    }
                }
                is ApiResult.Unauthorized -> {
                    _uiState.update { it.copy(isSavingProfile = false) }
                    handleExpiredSession()
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            bannerMessage = res.message,
                            bannerIsError = true
                        )
                    }
                }
                is ApiResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            bannerMessage = res.message,
                            bannerIsError = true
                        )
                    }
                }
            }
        }
    }

    fun updateMonthlyBudget(limit: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingBudget = true, bannerMessage = null) }

            val month = DateUtils.currentMonthZeroIndexed()
            val year = DateUtils.currentYear()

            when (val res = repository.upsertBudget(limit, month, year)) {
                is ApiResult.Success -> {
                    val newBudget = res.data
                    val derived = computeDerivedMetrics(
                        _uiState.value.user,
                        _uiState.value.allTransactions,
                        newBudget
                    )
                    _uiState.update {
                        it.copy(
                            currentBudget = newBudget,
                            budgetStatus = derived.budgetStatus,
                            isSavingBudget = false,
                            bannerMessage = "Monthly spending limit saved.",
                            bannerIsError = false
                        )
                    }
                }
                is ApiResult.Unauthorized -> {
                    _uiState.update { it.copy(isSavingBudget = false) }
                    handleExpiredSession()
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isSavingBudget = false,
                            bannerMessage = res.message,
                            bannerIsError = true
                        )
                    }
                }
                is ApiResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSavingBudget = false,
                            bannerMessage = res.message,
                            bannerIsError = true
                        )
                    }
                }
            }
        }
    }

    private suspend fun handleExpiredSession() {
        tokenStorage.clearAll()
        repository.clearActiveToken()
        val preservedTheme = _uiState.value.themeMode
        _uiState.value = VeloFinanceUiState(
            themeMode = preservedTheme,
            sessionRoute = SessionRoute.Auth(
                AuthMode.LOGIN,
                "Your session has expired. Please sign in again."
            ),
            authState = AuthUiState(
                mode = AuthMode.LOGIN,
                noticeMessage = "Your session has expired. Please sign in again."
            ),
            biometricEnabled = false
        )
    }

    private data class DerivedMetrics(
        val summary: com.example.domain.FinancialSummary,
        val budgetStatus: com.example.domain.MonthlyBudgetStatus,
        val breakdown: List<com.example.domain.CategoryBreakdownItem>,
        val timeline: List<com.example.domain.MonthlyCashFlowPoint>
    )

    private fun computeDerivedMetrics(
        user: UserProfile?,
        allTransactions: List<Transaction>,
        budget: Budget?
    ): DerivedMetrics {
        val initial = user?.initialBalance ?: 0.0
        val summary = FinancialCalculator.calculateSummary(initial, allTransactions)
        val budgetStatus = FinancialCalculator.calculateMonthlyBudgetStatus(allTransactions, budget)
        val breakdown = FinancialCalculator.calculateExpenseBreakdown(allTransactions)
        val timeline = FinancialCalculator.calculateMonthlyTimeline(allTransactions)
        return DerivedMetrics(summary, budgetStatus, breakdown, timeline)
    }
}
