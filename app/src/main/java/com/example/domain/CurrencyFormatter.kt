package com.example.domain

import com.example.data.model.VeloCurrency
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

/**
 * Centralized Indian Rupee (INR) formatter using deterministic Indian numbering system
 * grouping (en-IN: 3 digits then 2-digit groups, e.g., ₹12,50,000.00).
 * Never performs currency conversion or renders non-INR currency symbols.
 */
object CurrencyFormatter {

    fun formatINR(
        amount: Double,
        showExplicitPositiveSign: Boolean = false
    ): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val normalized = if (abs(safeAmount) < 0.005) 0.0 else safeAmount
        val formattedAbs = "${VeloCurrency.SYMBOL}${formatIndianGrouping(abs(normalized))}"

        return when {
            normalized < 0.0 -> "-$formattedAbs"
            normalized > 0.0 && showExplicitPositiveSign -> "+$formattedAbs"
            else -> formattedAbs
        }
    }

    /**
     * Compact Indian Rupee formatting (K, L for Lakhs, Cr for Crores) for chart axes & tooltips.
     */
    fun formatCompactINR(amount: Double): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val absValue = abs(safeAmount)
        val sign = if (safeAmount < 0) "-" else ""
        return when {
            absValue >= 10_000_000.0 ->
                "$sign${VeloCurrency.SYMBOL}${String.format(Locale.US, "%.1fCr", absValue / 10_000_000.0)}"
            absValue >= 100_000.0 ->
                "$sign${VeloCurrency.SYMBOL}${String.format(Locale.US, "%.1fL", absValue / 100_000.0)}"
            absValue >= 1_000.0 ->
                "$sign${VeloCurrency.SYMBOL}${String.format(Locale.US, "%.1fK", absValue / 1_000.0)}"
            else ->
                "$sign${VeloCurrency.SYMBOL}${String.format(Locale.US, "%.0f", absValue)}"
        }
    }

    private fun formatIndianGrouping(absValue: Double): String {
        val rounded = BigDecimal.valueOf(absValue).setScale(2, RoundingMode.HALF_UP)
        val plain = rounded.toPlainString()
        val parts = plain.split(".")
        val intPart = parts[0]
        val decPart = parts.getOrElse(1) { "00" }.padEnd(2, '0').take(2)

        if (intPart.length <= 3) return "$intPart.$decPart"

        val lastThree = intPart.takeLast(3)
        val remaining = intPart.dropLast(3)
        val groupedRemaining = remaining.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRemaining,$lastThree.$decPart"
    }
}
