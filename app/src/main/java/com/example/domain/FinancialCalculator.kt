package com.example.domain

import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.TransactionSort
import com.example.data.model.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar

data class FinancialSummary(
    val availableBalance: Double,
    val totalIncome: Double,
    val totalExpense: Double
)

enum class BudgetHealthState {
    NOT_SET,
    NORMAL,
    APPROACHING,
    LIMIT_REACHED,
    EXCEEDED
}

data class MonthlyBudgetStatus(
    val month: Int,
    val year: Int,
    val limit: Double,
    val spent: Double,
    val remaining: Double,
    val utilizationPercent: Double,
    val state: BudgetHealthState
)

data class CategoryBreakdownItem(
    val category: String,
    val amount: Double,
    val percentage: Double,
    val count: Int
)

data class MonthlyCashFlowPoint(
    val month: Int,
    val year: Int,
    val label: String,
    val income: Double,
    val expense: Double
)

object FinancialCalculator {

    private fun Double.safeFinite(): Double = if (this.isFinite()) this else 0.0

    private fun roundCurrency(value: Double): Double {
        return BigDecimal.valueOf(value.safeFinite())
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()
    }

    fun calculateSummary(
        initialBalance: Double,
        transactions: List<Transaction>
    ): FinancialSummary {
        var income = BigDecimal.ZERO
        var expense = BigDecimal.ZERO

        for (tx in transactions) {
            val amount = BigDecimal.valueOf(tx.amount.safeFinite().coerceAtLeast(0.0))
            when (tx.type) {
                TransactionType.INCOME -> income = income.add(amount)
                TransactionType.EXPENSE -> expense = expense.add(amount)
            }
        }

        val initial = BigDecimal.valueOf(initialBalance.safeFinite())
        val balance = initial.add(income).subtract(expense)

        return FinancialSummary(
            availableBalance = balance.setScale(2, RoundingMode.HALF_UP).toDouble(),
            totalIncome = income.setScale(2, RoundingMode.HALF_UP).toDouble(),
            totalExpense = expense.setScale(2, RoundingMode.HALF_UP).toDouble()
        )
    }

    fun calculateMonthlyExpenses(
        transactions: List<Transaction>,
        monthZeroIndexed: Int,
        year: Int
    ): Double {
        var total = BigDecimal.ZERO
        for (tx in transactions) {
            if (tx.type == TransactionType.EXPENSE &&
                DateUtils.monthZeroIndexedOf(tx.epochMillis) == monthZeroIndexed &&
                DateUtils.yearOf(tx.epochMillis) == year
            ) {
                total = total.add(BigDecimal.valueOf(tx.amount.safeFinite().coerceAtLeast(0.0)))
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun calculateMonthlyIncome(
        transactions: List<Transaction>,
        monthZeroIndexed: Int,
        year: Int
    ): Double {
        var total = BigDecimal.ZERO
        for (tx in transactions) {
            if (tx.type == TransactionType.INCOME &&
                DateUtils.monthZeroIndexedOf(tx.epochMillis) == monthZeroIndexed &&
                DateUtils.yearOf(tx.epochMillis) == year
            ) {
                total = total.add(BigDecimal.valueOf(tx.amount.safeFinite().coerceAtLeast(0.0)))
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun calculateMonthlyBudgetStatus(
        transactions: List<Transaction>,
        budget: Budget?,
        monthZeroIndexed: Int = DateUtils.currentMonthZeroIndexed(),
        year: Int = DateUtils.currentYear()
    ): MonthlyBudgetStatus {
        val spent = calculateMonthlyExpenses(transactions, monthZeroIndexed, year)
        val validLimit = budget?.limit?.safeFinite()?.takeIf { it > 0.0 } ?: 0.0

        if (validLimit <= 0.0) {
            return MonthlyBudgetStatus(
                month = monthZeroIndexed,
                year = year,
                limit = 0.0,
                spent = spent,
                remaining = 0.0,
                utilizationPercent = 0.0,
                state = BudgetHealthState.NOT_SET
            )
        }

        val remaining = roundCurrency(validLimit - spent)
        val utilization = roundCurrency((spent / validLimit) * 100.0)

        val state = when {
            spent > validLimit -> BudgetHealthState.EXCEEDED
            spent == validLimit -> BudgetHealthState.LIMIT_REACHED
            utilization >= 75.0 -> BudgetHealthState.APPROACHING
            else -> BudgetHealthState.NORMAL
        }

        return MonthlyBudgetStatus(
            month = monthZeroIndexed,
            year = year,
            limit = roundCurrency(validLimit),
            spent = spent,
            remaining = remaining,
            utilizationPercent = utilization,
            state = state
        )
    }

    fun calculateExpenseBreakdown(transactions: List<Transaction>): List<CategoryBreakdownItem> {
        val expenses = transactions.filter { it.type == TransactionType.EXPENSE && it.amount.safeFinite() > 0.0 }
        if (expenses.isEmpty()) return emptyList()

        val totalExpense = expenses.sumOf { it.amount.safeFinite() }
        if (totalExpense <= 0.0) return emptyList()

        return expenses
            .groupBy { it.category.trim().ifEmpty { "Other" } }
            .map { (category, list) ->
                val sum = roundCurrency(list.sumOf { it.amount.safeFinite() })
                val pct = roundCurrency((sum / totalExpense) * 100.0)
                CategoryBreakdownItem(
                    category = category,
                    amount = sum,
                    percentage = pct,
                    count = list.size
                )
            }
            .sortedByDescending { it.amount }
    }

    /**
     * Builds up to 6 chronological monthly income vs expense buckets derived strictly
     * from actual transactions. Returns empty list when no transactions exist.
     */
    fun calculateMonthlyTimeline(
        transactions: List<Transaction>,
        monthsCount: Int = 6,
        nowMillis: Long = System.currentTimeMillis()
    ): List<MonthlyCashFlowPoint> {
        if (transactions.isEmpty()) return emptyList()

        // Find unique year-month keys present in transactions, plus build a clean trailing window
        val endCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val buckets = mutableListOf<Pair<Int, Int>>() // (year, month)
        for (offset in (monthsCount - 1) downTo 0) {
            val c = (endCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            buckets.add(c.get(Calendar.YEAR) to c.get(Calendar.MONTH))
        }

        // Check if any transactions fall in the trailing window; if all transactions are older, use actual months
        val windowKeys = buckets.toSet()
        val hasDataInWindow = transactions.any { tx ->
            (DateUtils.yearOf(tx.epochMillis) to DateUtils.monthZeroIndexedOf(tx.epochMillis)) in windowKeys
        }

        val effectiveBuckets = if (hasDataInWindow) {
            buckets
        } else {
            transactions
                .map { DateUtils.yearOf(it.epochMillis) to DateUtils.monthZeroIndexedOf(it.epochMillis) }
                .distinct()
                .sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
                .takeLast(monthsCount)
        }

        return effectiveBuckets.map { (year, month) ->
            MonthlyCashFlowPoint(
                month = month,
                year = year,
                label = DateUtils.formatShortMonth(month, year),
                income = calculateMonthlyIncome(transactions, month, year),
                expense = calculateMonthlyExpenses(transactions, month, year)
            )
        }
    }

    fun filterAndSort(
        transactions: List<Transaction>,
        search: String,
        typeFilter: TransactionType?,
        categoryFilter: String?,
        sort: TransactionSort
    ): List<Transaction> {
        val query = search.trim()
        val filtered = transactions.filter { tx ->
            val matchesType = typeFilter == null || tx.type == typeFilter
            val matchesCategory = categoryFilter.isNullOrBlank() ||
                tx.category.equals(categoryFilter, ignoreCase = true)
            val matchesSearch = query.isEmpty() ||
                tx.category.contains(query, ignoreCase = true) ||
                tx.note.contains(query, ignoreCase = true)
            matchesType && matchesCategory && matchesSearch
        }

        return when (sort) {
            TransactionSort.DATE_DESC -> filtered.sortedByDescending { it.epochMillis }
            TransactionSort.DATE_ASC -> filtered.sortedBy { it.epochMillis }
            TransactionSort.AMOUNT_DESC -> filtered.sortedByDescending { it.amount }
            TransactionSort.AMOUNT_ASC -> filtered.sortedBy { it.amount }
        }
    }
}
