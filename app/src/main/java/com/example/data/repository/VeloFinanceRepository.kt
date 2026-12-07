package com.example.data.repository

import com.example.data.model.AuthResponseDto
import com.example.data.model.Budget
import com.example.data.model.BudgetDto
import com.example.data.model.BudgetUpsertRequest
import com.example.data.model.BudgetWrapperDto
import com.example.data.model.ErrorResponseDto
import com.example.data.model.LoginRequest
import com.example.data.model.ProfileUpdateRequest
import com.example.data.model.RegisterRequest
import com.example.data.model.Transaction
import com.example.data.model.TransactionDto
import com.example.data.model.TransactionRequest
import com.example.data.model.TransactionSort
import com.example.data.model.TransactionType
import com.example.data.model.UserDto
import com.example.data.model.UserProfile
import com.example.data.model.UserWrapperDto
import com.example.data.model.VeloCurrency
import com.example.data.remote.ApiClient
import com.example.data.remote.AuthTokenHolder
import com.example.data.remote.VeloFinanceApi
import com.example.domain.DateUtils
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Unauthorized(val message: String = "Your session has expired. Please sign in again.") : ApiResult<Nothing>
    data class NetworkError(val message: String = "Unable to reach the VeloFinance server. Check your connection and try again.") : ApiResult<Nothing>
    data class Failure(val message: String, val httpCode: Int? = null) : ApiResult<Nothing>
}

data class AuthSessionResult(
    val token: String,
    val user: UserProfile?
)

class VeloFinanceRepository(
    private val api: VeloFinanceApi,
    private val tokenHolder: AuthTokenHolder
) {

    private val moshi = ApiClient.moshi
    private val errorAdapter = moshi.adapter(ErrorResponseDto::class.java)
    private val txAdapter = moshi.adapter(TransactionDto::class.java)
    private val txListType = Types.newParameterizedType(List::class.java, TransactionDto::class.java)
    private val txListAdapter = moshi.adapter<List<TransactionDto>>(txListType)

    fun setActiveToken(token: String?) {
        tokenHolder.setToken(token)
    }

    fun getActiveToken(): String? = tokenHolder.getToken()

    fun clearActiveToken() {
        tokenHolder.clear()
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        initialBalance: Double
    ): ApiResult<AuthSessionResult> = executeSafe {
        val response = api.register(
            RegisterRequest(
                name = name.trim(),
                email = email.trim().lowercase(),
                password = password,
                currency = VeloCurrency.CODE,
                initialBalance = initialBalance
            )
        )
        handleAuthResponse(response)
    }

    suspend fun login(
        email: String,
        password: String
    ): ApiResult<AuthSessionResult> = executeSafe {
        val response = api.login(
            LoginRequest(
                email = email.trim().lowercase(),
                password = password
            )
        )
        handleAuthResponse(response)
    }

    suspend fun fetchMe(): ApiResult<UserProfile> = executeSafe {
        val response = api.getMe()
        handleUserResponse(response)
    }

    suspend fun updateProfile(
        name: String,
        initialBalance: Double
    ): ApiResult<UserProfile> = executeSafe {
        val response = api.updateProfile(
            ProfileUpdateRequest(
                name = name.trim(),
                currency = VeloCurrency.CODE,
                initialBalance = initialBalance
            )
        )
        handleUserResponse(response)
    }

    suspend fun fetchTransactions(
        search: String? = null,
        type: TransactionType? = null,
        category: String? = null,
        sort: TransactionSort? = null
    ): ApiResult<List<Transaction>> = executeSafe {
        val response = api.getTransactions(
            search = search?.trim()?.takeIf { it.isNotEmpty() },
            type = type?.apiValue,
            category = category?.trim()?.takeIf { it.isNotEmpty() },
            sort = sort?.apiValue
        )
        when {
            response.code() == 401 -> ApiResult.Unauthorized(extractErrorMessage(response, "Session expired. Please sign in again."))
            !response.isSuccessful -> ApiResult.Failure(
                extractErrorMessage(response, "Could not load transactions."),
                response.code()
            )
            else -> {
                val raw = response.body()?.string().orEmpty().trim()
                ApiResult.Success(parseTransactionList(raw))
            }
        }
    }

    suspend fun createTransaction(
        type: TransactionType,
        amount: Double,
        category: String,
        note: String,
        epochMillis: Long
    ): ApiResult<Transaction> = executeSafe {
        val response = api.createTransaction(
            TransactionRequest(
                type = type.apiValue,
                amount = amount,
                category = category.trim(),
                note = note.trim(),
                date = DateUtils.formatMillisToIso(epochMillis)
            )
        )
        handleSingleTransactionResponse(response, "Could not save transaction.")
    }

    suspend fun updateTransaction(
        id: String,
        type: TransactionType,
        amount: Double,
        category: String,
        note: String,
        epochMillis: Long
    ): ApiResult<Transaction> = executeSafe {
        val response = api.updateTransaction(
            id = id,
            request = TransactionRequest(
                type = type.apiValue,
                amount = amount,
                category = category.trim(),
                note = note.trim(),
                date = DateUtils.formatMillisToIso(epochMillis)
            )
        )
        handleSingleTransactionResponse(response, "Could not update transaction.")
    }

    suspend fun deleteTransaction(id: String): ApiResult<Unit> = executeSafe {
        val response = api.deleteTransaction(id)
        when {
            response.code() == 401 -> ApiResult.Unauthorized()
            !response.isSuccessful -> ApiResult.Failure(
                extractErrorMessage(response, "Could not delete transaction."),
                response.code()
            )
            else -> ApiResult.Success(Unit)
        }
    }

    suspend fun fetchCurrentBudget(): ApiResult<Budget?> = executeSafe {
        val response = api.getCurrentBudget()
        when {
            response.code() == 401 -> ApiResult.Unauthorized()
            response.code() == 404 -> ApiResult.Success(null)
            !response.isSuccessful -> ApiResult.Failure(
                extractErrorMessage(response, "Could not load monthly budget."),
                response.code()
            )
            else -> {
                val body = response.body()
                ApiResult.Success(body?.toDomainOrNull())
            }
        }
    }

    suspend fun upsertBudget(
        limit: Double,
        monthZeroIndexed: Int = DateUtils.currentMonthZeroIndexed(),
        year: Int = DateUtils.currentYear()
    ): ApiResult<Budget> = executeSafe {
        val response = api.upsertBudget(
            BudgetUpsertRequest(
                limit = limit,
                month = monthZeroIndexed,
                year = year
            )
        )
        when {
            response.code() == 401 -> ApiResult.Unauthorized()
            !response.isSuccessful -> ApiResult.Failure(
                extractErrorMessage(response, "Could not update monthly budget."),
                response.code()
            )
            else -> {
                val parsed = response.body()?.toDomainOrNull()
                    ?: Budget(id = "", limit = limit, month = monthZeroIndexed, year = year)
                ApiResult.Success(parsed)
            }
        }
    }

    // --- Helpers ---

    private suspend fun <T> executeSafe(block: suspend () -> ApiResult<T>): ApiResult<T> {
        return withContext(Dispatchers.IO) {
            try {
                block()
            } catch (_: SocketTimeoutException) {
                ApiResult.NetworkError("Request timed out. Verify your server is reachable and try again.")
            } catch (_: IOException) {
                ApiResult.NetworkError("Cannot connect to the VeloFinance backend. Check your network or server URL.")
            } catch (_: Exception) {
                ApiResult.Failure("Something went wrong while communicating with the server.")
            }
        }
    }

    private fun handleAuthResponse(response: Response<AuthResponseDto>): ApiResult<AuthSessionResult> {
        if (response.code() == 401) {
            return ApiResult.Failure(
                extractErrorMessage(response, "Invalid email or password."),
                401
            )
        }
        if (!response.isSuccessful) {
            return ApiResult.Failure(
                extractErrorMessage(response, "Authentication failed. Please check your details."),
                response.code()
            )
        }
        val body = response.body()
        val token = body?.token?.takeIf { it.isNotBlank() }
            ?: return ApiResult.Failure("Server did not return a valid session token.")
        val user = body.extractUserProfileOrNull()
        return ApiResult.Success(AuthSessionResult(token = token, user = user))
    }

    private fun handleUserResponse(response: Response<UserWrapperDto>): ApiResult<UserProfile> {
        if (response.code() == 401) {
            return ApiResult.Unauthorized(
                extractErrorMessage(response, "Your session has expired. Please sign in again.")
            )
        }
        if (!response.isSuccessful) {
            return ApiResult.Failure(
                extractErrorMessage(response, "Could not load account profile."),
                response.code()
            )
        }
        val profile = response.body()?.toDomainOrNull()
            ?: return ApiResult.Failure("Received an invalid user profile from server.")
        return ApiResult.Success(profile)
    }

    private fun handleSingleTransactionResponse(
        response: Response<okhttp3.ResponseBody>,
        fallbackError: String
    ): ApiResult<Transaction> {
        if (response.code() == 401) return ApiResult.Unauthorized()
        if (!response.isSuccessful) {
            return ApiResult.Failure(extractErrorMessage(response, fallbackError), response.code())
        }
        val raw = response.body()?.string().orEmpty().trim()
        val parsed = parseSingleTransaction(raw)
            ?: return ApiResult.Failure("Unexpected transaction response from server.")
        return ApiResult.Success(parsed)
    }

    private fun parseTransactionList(rawJson: String): List<Transaction> {
        if (rawJson.isBlank()) return emptyList()
        return try {
            if (rawJson.startsWith("[")) {
                txListAdapter.fromJson(rawJson).orEmpty().mapNotNull { it.toDomainOrNull() }
            } else {
                val obj = JSONObject(rawJson)
                val array: JSONArray? = obj.optJSONArray("transactions")
                    ?: obj.optJSONArray("data")
                if (array != null) {
                    txListAdapter.fromJson(array.toString()).orEmpty().mapNotNull { it.toDomainOrNull() }
                } else {
                    emptyList()
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseSingleTransaction(rawJson: String): Transaction? {
        if (rawJson.isBlank()) return null
        return try {
            val obj = JSONObject(rawJson)
            val inner = obj.optJSONObject("transaction") ?: obj.optJSONObject("data") ?: obj
            txAdapter.fromJson(inner.toString())?.toDomainOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private fun extractErrorMessage(response: Response<*>, fallback: String): String {
        val raw = try {
            response.errorBody()?.string()?.trim().orEmpty()
        } catch (_: Exception) {
            ""
        }
        return parseErrorPayload(raw, fallback)
    }

    internal fun parseErrorPayload(rawJson: String, fallback: String): String {
        if (rawJson.isBlank()) return fallback
        return try {
            val parsed = errorAdapter.fromJson(rawJson)
            val fieldDetail = parsed?.errors?.values?.firstOrNull { it.isNotBlank() }
            val topMessage = parsed?.message?.takeIf { it.isNotBlank() }
                ?: parsed?.error?.takeIf { it.isNotBlank() }
            when {
                topMessage != null && fieldDetail != null && !topMessage.contains(fieldDetail) ->
                    "$topMessage: $fieldDetail"
                topMessage != null -> topMessage
                fieldDetail != null -> fieldDetail
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    private fun AuthResponseDto.extractUserProfileOrNull(): UserProfile? {
        user?.toDomainOrNull()?.let { return it }
        val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: return null
        return UserProfile(
            id = mongoId ?: id ?: "",
            name = name.orEmpty().ifBlank { resolvedEmail.substringBefore("@") },
            email = resolvedEmail,
            currency = VeloCurrency.CODE,
            initialBalance = initialBalance ?: 0.0
        )
    }

    private fun UserWrapperDto.toDomainOrNull(): UserProfile? {
        user?.toDomainOrNull()?.let { return it }
        val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: return null
        return UserProfile(
            id = mongoId ?: id ?: "",
            name = name.orEmpty().ifBlank { resolvedEmail.substringBefore("@") },
            email = resolvedEmail,
            currency = VeloCurrency.CODE,
            initialBalance = initialBalance ?: 0.0
        )
    }

    private fun UserDto.toDomainOrNull(): UserProfile? {
        val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: return null
        return UserProfile(
            id = mongoId ?: id ?: "",
            name = name.orEmpty().ifBlank { resolvedEmail.substringBefore("@") },
            email = resolvedEmail,
            currency = VeloCurrency.CODE,
            initialBalance = initialBalance ?: 0.0
        )
    }

    private fun TransactionDto.toDomainOrNull(): Transaction? {
        val resolvedId = mongoId ?: id ?: return null
        val resolvedAmount = amount ?: return null
        val iso = date ?: DateUtils.formatMillisToIso(System.currentTimeMillis())
        return Transaction(
            id = resolvedId,
            type = TransactionType.fromApi(type),
            amount = resolvedAmount,
            category = category.orEmpty().ifBlank { "Other" },
            note = note.orEmpty(),
            dateIso = iso,
            epochMillis = DateUtils.parseIsoToMillis(iso)
        )
    }

    private fun BudgetWrapperDto.toDomainOrNull(): Budget? {
        budget?.toDomainOrNull()?.let { return it }
        val resolvedLimit = limit ?: return null
        if (resolvedLimit <= 0.0) return null
        return Budget(
            id = mongoId ?: id ?: "",
            limit = resolvedLimit,
            month = month ?: DateUtils.currentMonthZeroIndexed(),
            year = year ?: DateUtils.currentYear()
        )
    }

    private fun BudgetDto.toDomainOrNull(): Budget? {
        val resolvedLimit = limit ?: return null
        if (resolvedLimit <= 0.0) return null
        return Budget(
            id = mongoId ?: id ?: "",
            limit = resolvedLimit,
            month = month ?: DateUtils.currentMonthZeroIndexed(),
            year = year ?: DateUtils.currentYear()
        )
    }
}
