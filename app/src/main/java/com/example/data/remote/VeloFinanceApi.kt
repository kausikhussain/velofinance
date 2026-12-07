package com.example.data.remote

import com.example.data.model.AuthResponseDto
import com.example.data.model.BudgetUpsertRequest
import com.example.data.model.BudgetWrapperDto
import com.example.data.model.LoginRequest
import com.example.data.model.ProfileUpdateRequest
import com.example.data.model.RegisterRequest
import com.example.data.model.TransactionDto
import com.example.data.model.TransactionRequest
import com.example.data.model.UserWrapperDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Integrates directly with the existing VeloFinance REST backend without altering routes or schemas.
 * Base URL ends with `/api/` (e.g. `http://10.0.2.2:5000/api/`).
 */
interface VeloFinanceApi {

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponseDto>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponseDto>

    @GET("auth/me")
    suspend fun getMe(): Response<UserWrapperDto>

    @PUT("auth/profile")
    suspend fun updateProfile(@Body request: ProfileUpdateRequest): Response<UserWrapperDto>

    @GET("transactions")
    suspend fun getTransactions(
        @Query("search") search: String? = null,
        @Query("type") type: String? = null,
        @Query("category") category: String? = null,
        @Query("sort") sort: String? = null
    ): Response<ResponseBody>

    @POST("transactions")
    suspend fun createTransaction(@Body request: TransactionRequest): Response<ResponseBody>

    @PUT("transactions/{id}")
    suspend fun updateTransaction(
        @Path("id") id: String,
        @Body request: TransactionRequest
    ): Response<ResponseBody>

    @DELETE("transactions/{id}")
    suspend fun deleteTransaction(@Path("id") id: String): Response<ResponseBody>

    @GET("budgets/current")
    suspend fun getCurrentBudget(): Response<BudgetWrapperDto>

    @POST("budgets")
    suspend fun upsertBudget(@Body request: BudgetUpsertRequest): Response<BudgetWrapperDto>
}
