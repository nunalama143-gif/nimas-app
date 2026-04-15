package com.nimasapp.ui.navigation

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

enum class RecordKind {
    Sale,
    Expense,
    Payout,
    OtherIncome
}

enum class PaymentMethod {
    Cash,
    Card
}

data class FinanceRecord(
    val id: Long,
    val kind: RecordKind,
    val paymentMethod: PaymentMethod?,
    val amount: String,
    val title: String,
    val category: String,
    val createdAt: LocalDateTime,
    val receiptPhotoPath: String? = null
)

data class RestaurantSettings(
    val userPin: String = "2468",
    val businessName: String = "Nima's App",
    val currency: String = "USD",
    val photoCompressionQuality: String = "80%",
    val lockTimeout: String = "5 minutes",
    val aboutApp: String = "Premium restaurant tracker for sales, expenses, and admin control."
)

fun RestaurantSettings.compressionQualityInt(): Int {
    return photoCompressionQuality
        .replace("%", "")
        .trim()
        .toIntOrNull()
        ?.coerceIn(20, 100)
        ?: 80
}

data class FinanceSummary(
    val todaySales: Double,
    val todayExpenses: Double,
    val cashSales: Double,
    val cardSales: Double,
    val otherIncome: Double,
    val cashExpenses: Double,
    val cardExpenses: Double,
    val remainingCash: Double,
    val remainingCard: Double,
    val totalSales: Double,
    val totalExpenses: Double,
    val totalPayouts: Double,
    val monthIncome: Double,
    val monthRecordCount: Int,
    val monthProfit: Double
)

fun FinanceRecord.numericAmount(): Double = amount
    .replace("$", "")
    .replace(",", "")
    .trim()
    .toDoubleOrNull() ?: 0.0

fun Double.asCurrency(): String = "$" + String.format("%,.2f", this)

fun calculateFinanceSummary(
    records: List<FinanceRecord>,
    month: YearMonth = YearMonth.now()
): FinanceSummary {
    val monthRecords = records.filter { YearMonth.from(it.createdAt) == month }
    val today = LocalDate.now()

    val todaySales = records
        .filter { it.kind == RecordKind.Sale && it.createdAt.toLocalDate() == today }
        .sumOf { it.numericAmount() }

    val todayExpenses = records
        .filter { it.kind == RecordKind.Expense && it.createdAt.toLocalDate() == today }
        .sumOf { it.numericAmount() }

    val cashSales = monthRecords
        .filter { it.kind == RecordKind.Sale && it.paymentMethod == PaymentMethod.Cash }
        .sumOf { it.numericAmount() }

    val cardSales = monthRecords
        .filter { it.kind == RecordKind.Sale && it.paymentMethod == PaymentMethod.Card }
        .sumOf { it.numericAmount() }

    val otherIncome = monthRecords
        .filter { it.kind == RecordKind.OtherIncome }
        .sumOf { it.numericAmount() }

    val cashExpenses = monthRecords
        .filter { it.kind == RecordKind.Expense && it.paymentMethod == PaymentMethod.Cash }
        .sumOf { it.numericAmount() }

    val cardExpenses = monthRecords
        .filter { it.kind == RecordKind.Expense && it.paymentMethod == PaymentMethod.Card }
        .sumOf { it.numericAmount() }

    val totalPayouts = monthRecords
        .filter { it.kind == RecordKind.Payout }
        .sumOf { it.numericAmount() }

    val totalSales = cashSales + cardSales
    val totalExpenses = cashExpenses + cardExpenses
    val monthIncome = totalSales + otherIncome
    val remainingCash = cashSales + otherIncome - cashExpenses
    val remainingCard = cardSales - cardExpenses
    val monthProfit = monthIncome - totalExpenses

    return FinanceSummary(
        todaySales = todaySales,
        todayExpenses = todayExpenses,
        cashSales = cashSales,
        cardSales = cardSales,
        otherIncome = otherIncome,
        cashExpenses = cashExpenses,
        cardExpenses = cardExpenses,
        remainingCash = remainingCash,
        remainingCard = remainingCard,
        totalSales = totalSales,
        totalExpenses = totalExpenses,
        totalPayouts = totalPayouts,
        monthIncome = monthIncome,
        monthRecordCount = monthRecords.size,
        monthProfit = monthProfit
    )
}

fun seedFinanceRecords(): List<FinanceRecord> {
    val now = LocalDateTime.now()
    return listOf(
        FinanceRecord(1L, RecordKind.Sale, PaymentMethod.Cash, "$540", "Lunch Rush", "Cash Sale", now.minusHours(2), null),
        FinanceRecord(2L, RecordKind.Expense, PaymentMethod.Card, "$120", "Produce Supplier", "Kitchen Supplies", now.minusHours(5), null),
        FinanceRecord(3L, RecordKind.Payout, PaymentMethod.Cash, "$90", "Staff Advance", "Payout", now.minusDays(1), null),
        FinanceRecord(4L, RecordKind.OtherIncome, PaymentMethod.Card, "$60", "Delivery Bonus", "Other Income", now.minusDays(1).minusHours(3), null)
    )
}
