package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

object VeloCurrency {
    const val CODE = "INR"
    const val SYMBOL = "₹"
    const val DISPLAY_NAME = "Indian Rupee"
}

enum class TransactionType(val apiValue: String, val label: String) {
    INCOME("income", "Income"),
    EXPENSE("expense", "Expense");

    companion object {
        fun fromApi(value: String?): TransactionType {
            return if (value.equals("income", ignoreCase = true)) INCOME else EXPENSE
        }
    }
}

enum class TransactionSort(val apiValue: String, val label: String) {
    DATE_DESC("date_desc", "Newest First"),
    DATE_ASC("date_asc", "Oldest First"),
    AMOUNT_DESC("amount_desc", "Highest Amount"),
    AMOUNT_ASC("amount_asc", "Lowest Amount")
}

object TransactionCategories {
    val expenseCategories = listOf(
        "Food & Dining",
        "Transport",
        "Housing & Rent",
        "Utilities",
        "Education",
        "Shopping",
        "Entertainment",
        "Health",
        "Subscriptions",
        "Other"
    )

    val incomeCategories = listOf(
        "Pocket Money",
        "Salary",
        "Freelance",
        "Scholarship",
        "Investments",
        "Gift",
        "Refund",
        "Other"
    )

    val allCategories: List<String> = (expenseCategories + incomeCategories).distinct()

    fun forType(type: TransactionType): List<String> {
        return when (type) {
            TransactionType.INCOME -> incomeCategories
            TransactionType.EXPENSE -> expenseCategories
        }
    }
}

data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val currency: String = VeloCurrency.CODE,
    val initialBalance: Double
)

data class Transaction(
    val id: String,
    val type: TransactionType,
    val amount: Double,
    val category: String,
    val note: String,
    val dateIso: String,
    val epochMillis: Long
)

data class Budget(
    val id: String,
    val limit: Double,
    val month: Int, // 0-11 matching backend JS Date.getMonth()
    val year: Int
)

// --- Network DTOs ---

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val currency: String = VeloCurrency.CODE,
    val initialBalance: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class ProfileUpdateRequest(
    val name: String,
    val currency: String = VeloCurrency.CODE,
    val initialBalance: Double
)

@JsonClass(generateAdapter = true)
data class TransactionRequest(
    val type: String,
    val amount: Double,
    val category: String,
    val note: String = "",
    val date: String
)

@JsonClass(generateAdapter = true)
data class BudgetUpsertRequest(
    val limit: Double,
    val month: Int,
    val year: Int
)

@JsonClass(generateAdapter = true)
data class UserDto(
    @Json(name = "_id") val mongoId: String? = null,
    val id: String? = null,
    val name: String? = null,
    val email: String? = null,
    val currency: String? = null,
    val initialBalance: Double? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    val token: String? = null,
    val user: UserDto? = null,
    @Json(name = "_id") val mongoId: String? = null,
    val id: String? = null,
    val name: String? = null,
    val email: String? = null,
    val currency: String? = null,
    val initialBalance: Double? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class UserWrapperDto(
    val user: UserDto? = null,
    @Json(name = "_id") val mongoId: String? = null,
    val id: String? = null,
    val name: String? = null,
    val email: String? = null,
    val currency: String? = null,
    val initialBalance: Double? = null
)

@JsonClass(generateAdapter = true)
data class TransactionDto(
    @Json(name = "_id") val mongoId: String? = null,
    val id: String? = null,
    val type: String? = null,
    val amount: Double? = null,
    val category: String? = null,
    val note: String? = null,
    val date: String? = null
)

@JsonClass(generateAdapter = true)
data class BudgetDto(
    @Json(name = "_id") val mongoId: String? = null,
    val id: String? = null,
    val limit: Double? = null,
    val month: Int? = null,
    val year: Int? = null
)

@JsonClass(generateAdapter = true)
data class BudgetWrapperDto(
    val budget: BudgetDto? = null,
    @Json(name = "_id") val mongoId: String? = null,
    val id: String? = null,
    val limit: Double? = null,
    val month: Int? = null,
    val year: Int? = null
)

@JsonClass(generateAdapter = true)
data class ErrorResponseDto(
    val success: Boolean? = null,
    val message: String? = null,
    val error: String? = null,
    val errors: Map<String, String>? = null
)
