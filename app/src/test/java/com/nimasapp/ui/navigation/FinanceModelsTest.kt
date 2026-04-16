package com.nimasapp.ui.navigation

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceModelsTest {

    @Test
    fun monthProfit_uses_income_minus_expense_minus_payout() {
        val now = LocalDateTime.now()
        val records = listOf(
            FinanceRecord(
                id = 1,
                kind = RecordKind.Sale,
                paymentMethod = PaymentMethod.Cash,
                amount = "$1000",
                title = "Cash Sale",
                category = "Cash Sale",
                createdAt = now
            ),
            FinanceRecord(
                id = 2,
                kind = RecordKind.Sale,
                paymentMethod = PaymentMethod.Card,
                amount = "$1000",
                title = "Card Sale",
                category = "Card Sale",
                createdAt = now
            ),
            FinanceRecord(
                id = 3,
                kind = RecordKind.Expense,
                paymentMethod = PaymentMethod.Cash,
                amount = "$500",
                title = "Expense 1",
                category = "Expense",
                createdAt = now
            ),
            FinanceRecord(
                id = 4,
                kind = RecordKind.Expense,
                paymentMethod = PaymentMethod.Cash,
                amount = "$200",
                title = "Expense 2",
                category = "Expense",
                createdAt = now
            ),
            FinanceRecord(
                id = 5,
                kind = RecordKind.Payout,
                paymentMethod = PaymentMethod.Cash,
                amount = "$100",
                title = "Payout",
                category = "Payout",
                createdAt = now
            )
        )

        val summary = calculateFinanceSummary(records)

        assertEquals(2000.0, summary.totalSales, 0.0001)
        assertEquals(700.0, summary.totalExpenses, 0.0001)
        assertEquals(100.0, summary.totalPayouts, 0.0001)
        assertEquals(1200.0, summary.monthProfit, 0.0001)
    }
}
