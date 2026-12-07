package com.example

import com.example.data.model.Budget
import com.example.data.model.ProfileUpdateRequest
import com.example.data.model.RegisterRequest
import com.example.data.model.Transaction
import com.example.data.model.TransactionSort
import com.example.data.model.TransactionType
import com.example.data.model.VeloCurrency
import com.example.data.remote.ApiClient
import com.example.data.remote.AuthTokenHolder
import com.example.data.repository.VeloFinanceRepository
import com.example.domain.BudgetHealthState
import com.example.domain.CurrencyFormatter
import com.example.domain.DateUtils
import com.example.domain.FinancialCalculator
import com.example.domain.Validators
import com.example.ui.theme.DarkVeloColors
import com.example.ui.theme.LightVeloColors
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class VeloFinanceDomainTest {

    private fun tx(
        id: String,
        type: TransactionType,
        amount: Double,
        category: String = "Food & Dining",
        note: String = "",
        year: Int = 2026,
        monthZero: Int = 11,
        day: Int = 7
    ): Transaction {
        val cal = Calendar.getInstance().apply {
            set(year, monthZero, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return Transaction(
            id = id,
            type = type,
            amount = amount,
            category = category,
            note = note,
            dateIso = DateUtils.formatMillisToIso(cal.timeInMillis),
            epochMillis = cal.timeInMillis
        )
    }

    @Test
    fun `available balance computes initialBalance plus income minus expenses accurately`() {
        val list = listOf(
            tx("1", TransactionType.INCOME, 5000.50, "Pocket Money"),
            tx("2", TransactionType.EXPENSE, 1250.20, "Food & Dining"),
            tx("3", TransactionType.EXPENSE, 300.10, "Transport")
        )
        val summary = FinancialCalculator.calculateSummary(1000.0, list)

        assertEquals(5000.50, summary.totalIncome, 0.001)
        assertEquals(1550.30, summary.totalExpense, 0.001)
        assertEquals(4450.20, summary.availableBalance, 0.001)
    }

    @Test
    fun `budget status detects normal, approaching, limit reached, exceeded, and unset states`() {
        val nov = 10
        val dec = 11
        val list = listOf(
            tx("1", TransactionType.EXPENSE, 400.0, monthZero = dec),
            tx("2", TransactionType.EXPENSE, 999.0, monthZero = nov)
        )

        val unset = FinancialCalculator.calculateMonthlyBudgetStatus(list, null, dec, 2026)
        assertEquals(BudgetHealthState.NOT_SET, unset.state)
        assertEquals(400.0, unset.spent, 0.001)

        val normal = FinancialCalculator.calculateMonthlyBudgetStatus(
            list, Budget("b1", 1000.0, dec, 2026), dec, 2026
        )
        assertEquals(BudgetHealthState.NORMAL, normal.state)
        assertEquals(600.0, normal.remaining, 0.001)
        assertEquals(40.0, normal.utilizationPercent, 0.01)

        val approaching = FinancialCalculator.calculateMonthlyBudgetStatus(
            list, Budget("b1", 500.0, dec, 2026), dec, 2026
        )
        assertEquals(BudgetHealthState.APPROACHING, approaching.state)
        assertEquals(80.0, approaching.utilizationPercent, 0.01)

        val reached = FinancialCalculator.calculateMonthlyBudgetStatus(
            list, Budget("b1", 400.0, dec, 2026), dec, 2026
        )
        assertEquals(BudgetHealthState.LIMIT_REACHED, reached.state)
        assertEquals(0.0, reached.remaining, 0.001)

        val exceeded = FinancialCalculator.calculateMonthlyBudgetStatus(
            list, Budget("b1", 300.0, dec, 2026), dec, 2026
        )
        assertEquals(BudgetHealthState.EXCEEDED, exceeded.state)
        assertEquals(-100.0, exceeded.remaining, 0.001)
    }

    @Test
    fun `expense breakdown groups expenses only and sorts descending`() {
        val list = listOf(
            tx("1", TransactionType.INCOME, 9000.0, "Salary"),
            tx("2", TransactionType.EXPENSE, 300.0, "Food & Dining"),
            tx("3", TransactionType.EXPENSE, 700.0, "Housing & Rent"),
            tx("4", TransactionType.EXPENSE, 200.0, "Food & Dining")
        )
        val breakdown = FinancialCalculator.calculateExpenseBreakdown(list)
        assertEquals(2, breakdown.size)
        assertEquals("Housing & Rent", breakdown[0].category)
        assertEquals(700.0, breakdown[0].amount, 0.001)
        assertEquals("Food & Dining", breakdown[1].category)
        assertEquals(500.0, breakdown[1].amount, 0.001)
        assertEquals(100.0, breakdown.sumOf { it.percentage }, 0.2)
    }

    @Test
    fun `filter and sort respects search, type, category, and amount ordering`() {
        val list = listOf(
            tx("1", TransactionType.EXPENSE, 120.0, "Food & Dining", "Campus chai", day = 1),
            tx("2", TransactionType.EXPENSE, 850.0, "Food & Dining", "Dinner", day = 3),
            tx("3", TransactionType.INCOME, 2500.0, "Pocket Money", "Monthly", day = 2)
        )
        val filtered = FinancialCalculator.filterAndSort(
            transactions = list,
            search = "chai",
            typeFilter = TransactionType.EXPENSE,
            categoryFilter = "Food & Dining",
            sort = TransactionSort.AMOUNT_DESC
        )
        assertEquals(1, filtered.size)
        assertEquals("1", filtered.first().id)

        val sortedByAmount = FinancialCalculator.filterAndSort(
            transactions = list,
            search = "",
            typeFilter = null,
            categoryFilter = null,
            sort = TransactionSort.AMOUNT_DESC
        )
        assertEquals(listOf("3", "2", "1"), sortedByAmount.map { it.id })
    }

    @Test
    fun `validators enforce required fields, positive rupee amounts, and 2 decimal paise precision`() {
        assertNotNull(Validators.validateEmail("bad-email"))
        assertNull(Validators.validateEmail("aarav@velofinance.app"))
        assertNotNull(Validators.validatePassword("12345"))
        assertNull(Validators.validatePassword("secret123"))

        assertNotNull(Validators.validateTransactionAmount("0").second)
        assertNotNull(Validators.validateTransactionAmount("-50").second)
        assertNotNull(Validators.validateTransactionAmount("10.123").second)
        assertEquals(42.5, Validators.validateTransactionAmount("42.5").first!!, 0.001)

        assertNotNull(Validators.validateBudgetLimit("0").second)
        assertEquals(15000.0, Validators.validateBudgetLimit("15000").first!!, 0.001)

        assertNotNull(Validators.validateInitialBalance("-10").second)
        assertEquals(0.0, Validators.validateInitialBalance("").first!!, 0.001)
    }

    @Test
    fun `currency formatter uses INR and Indian number grouping exclusively`() {
        assertEquals("₹100.00", CurrencyFormatter.formatINR(100.0))
        assertEquals("₹1,250.00", CurrencyFormatter.formatINR(1250.0))
        assertEquals("₹1,25,000.00", CurrencyFormatter.formatINR(125000.0))
        assertEquals("₹12,50,000.00", CurrencyFormatter.formatINR(1250000.0))
        assertEquals("-₹45.25", CurrencyFormatter.formatINR(-45.25))
        assertEquals("+₹500.00", CurrencyFormatter.formatINR(500.0, showExplicitPositiveSign = true))

        assertEquals("₹1.5L", CurrencyFormatter.formatCompactINR(150000.0))
        assertEquals("₹1.2Cr", CurrencyFormatter.formatCompactINR(12000000.0))
    }

    @Test
    fun `requests enforce INR currency by default`() {
        val reg = RegisterRequest("Aarav", "aarav@example.com", "secret123")
        val prof = ProfileUpdateRequest("Aarav", initialBalance = 5000.0)
        assertEquals(VeloCurrency.CODE, reg.currency)
        assertEquals(VeloCurrency.CODE, prof.currency)
    }

    @Test
    fun `structured backend validation errors are extracted cleanly`() {
        val holder = AuthTokenHolder()
        val repo = VeloFinanceRepository(ApiClient.create(holder), holder)
        val payload = """
            {
              "success": false,
              "message": "Invalid currency",
              "errors": {
                "currency": "Only INR is supported"
              }
            }
        """.trimIndent()
        val message = repo.parseErrorPayload(payload, "Fallback error")
        assertTrue(message.contains("Invalid currency"))
        assertTrue(message.contains("Only INR is supported"))
    }

    @Test
    fun `theme mode storage mapping and dual theme token flags are consistent`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("unknown"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("DARK"))

        assertTrue(DarkVeloColors.isDark)
        assertFalse(LightVeloColors.isDark)
        assertEquals(DarkVeloColors.chartPalette.size, LightVeloColors.chartPalette.size)
    }

    @Test
    fun `api base url normalization prevents duplicate api path segments`() {
        assertEquals("http://10.0.2.2:5000/api/", ApiClient.normalizeBaseUrl("http://10.0.2.2:5000/api"))
        assertEquals("http://10.0.2.2:5000/api/", ApiClient.normalizeBaseUrl("http://10.0.2.2:5000/api/"))
        assertEquals("https://api.velofinance.com/api/", ApiClient.normalizeBaseUrl("https://api.velofinance.com"))
    }
}
