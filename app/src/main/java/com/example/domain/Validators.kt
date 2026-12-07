package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode

object Validators {

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    private fun parseRupeeAmount(trimmed: String): Double? {
        if (trimmed.isEmpty()) return null
        val dotIndex = trimmed.indexOf('.')
        if (dotIndex >= 0 && trimmed.length - dotIndex - 1 > 2) {
            return Double.NaN
        }
        val parsed = trimmed.toDoubleOrNull() ?: return null
        if (!parsed.isFinite()) return null
        return BigDecimal.valueOf(parsed).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Full name is required."
            trimmed.length < 2 -> "Name must be at least 2 characters."
            trimmed.length > 80 -> "Name must be 80 characters or fewer."
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Email address is required."
            !EMAIL_REGEX.matches(trimmed) -> "Enter a valid email address."
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isEmpty() -> "Password is required."
            password.length < 6 -> "Password must be at least 6 characters."
            password.length > 128 -> "Password is too long."
            else -> null
        }
    }

    fun validateInitialBalance(raw: String): Pair<Double?, String?> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0.0 to null
        val parsed = parseRupeeAmount(trimmed)
        return when {
            parsed == null -> null to "Enter a valid rupee amount."
            parsed.isNaN() -> null to "Use up to 2 decimal places for paise."
            parsed < 0.0 -> null to "Starting balance cannot be negative."
            parsed > 1_000_000_000_000.0 -> null to "Starting balance is too large."
            else -> parsed to null
        }
    }

    fun validateTransactionAmount(raw: String): Pair<Double?, String?> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null to "Amount in ₹ is required."
        val parsed = parseRupeeAmount(trimmed)
        return when {
            parsed == null -> null to "Enter a valid rupee amount."
            parsed.isNaN() -> null to "Use up to 2 decimal places for paise."
            parsed <= 0.0 -> null to "Amount must be greater than ₹0."
            parsed > 1_000_000_000_000.0 -> null to "Amount exceeds maximum supported value."
            else -> parsed to null
        }
    }

    fun validateBudgetLimit(raw: String): Pair<Double?, String?> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null to "Monthly budget limit in ₹ is required."
        val parsed = parseRupeeAmount(trimmed)
        return when {
            parsed == null -> null to "Enter a valid rupee limit."
            parsed.isNaN() -> null to "Use up to 2 decimal places for paise."
            parsed <= 0.0 -> null to "Budget limit must be greater than ₹0."
            parsed > 1_000_000_000_000.0 -> null to "Budget limit is too large."
            else -> parsed to null
        }
    }

    fun validateCategory(category: String): String? {
        val trimmed = category.trim()
        return when {
            trimmed.isEmpty() -> "Select a category."
            trimmed.length > 60 -> "Category name is too long."
            else -> null
        }
    }

    fun validateNote(note: String): String? {
        return if (note.length > 240) "Note must be 240 characters or fewer." else null
    }
}
