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
    val userId: Int = 1,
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
    val monthCashIncome: Double,
    val monthCardIncome: Double,
    val cashSales: Double,
    val cardSales: Double,
    val otherIncome: Double,
    val cashExpenses: Double,
    val cardExpenses: Double,
    val cashPayouts: Double,
    val cardPayouts: Double,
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
    val today = LocalDate.now()
    var todaySales = 0.0
    var todayExpenses = 0.0
    var monthCashIncome = 0.0
    var monthCardIncome = 0.0
    var cashSales = 0.0
    var cardSales = 0.0
    var otherIncome = 0.0
    var cashExpenses = 0.0
    var cardExpenses = 0.0
    var cashPayouts = 0.0
    var cardPayouts = 0.0
    var totalPayouts = 0.0
    var monthRecordCount = 0

    records.forEach { record ->
        val amount = record.numericAmount()
        val recordDate = record.createdAt.toLocalDate()

        if (recordDate == today) {
            when (record.kind) {
                RecordKind.Sale -> todaySales += amount
                RecordKind.Expense -> todayExpenses += amount
                else -> Unit
            }
        }

        if (YearMonth.from(record.createdAt) != month) return@forEach
        monthRecordCount += 1

        when (record.kind) {
            RecordKind.Sale -> {
                when (record.paymentMethod) {
                    PaymentMethod.Cash -> {
                        cashSales += amount
                        monthCashIncome += amount
                    }
                    PaymentMethod.Card -> {
                        cardSales += amount
                        monthCardIncome += amount
                    }
                    null -> {
                        cashSales += amount
                        monthCashIncome += amount
                    }
                }
            }
            RecordKind.Expense -> {
                when (record.paymentMethod) {
                    PaymentMethod.Cash -> cashExpenses += amount
                    PaymentMethod.Card -> cardExpenses += amount
                    null -> cashExpenses += amount
                }
            }
            RecordKind.OtherIncome -> {
                otherIncome += amount
                when (record.paymentMethod) {
                    PaymentMethod.Cash, null -> monthCashIncome += amount
                    PaymentMethod.Card -> monthCardIncome += amount
                }
            }
            RecordKind.Payout -> {
                totalPayouts += amount
                when (record.paymentMethod) {
                    PaymentMethod.Cash, null -> cashPayouts += amount
                    PaymentMethod.Card -> cardPayouts += amount
                }
            }
        }
    }

    val totalSales = cashSales + cardSales
    val totalExpenses = cashExpenses + cardExpenses
    val monthIncome = monthCashIncome + monthCardIncome
    // Net remaining profit split by payment method (income minus same-method expenses and payouts)
    val remainingCash = monthCashIncome - cashExpenses - cashPayouts
    val remainingCard = monthCardIncome - cardExpenses - cardPayouts
    val monthProfit = monthIncome - totalExpenses - totalPayouts

    return FinanceSummary(
        todaySales = todaySales,
        todayExpenses = todayExpenses,
        monthCashIncome = monthCashIncome,
        monthCardIncome = monthCardIncome,
        cashSales = cashSales,
        cardSales = cardSales,
        otherIncome = otherIncome,
        cashExpenses = cashExpenses,
        cardExpenses = cardExpenses,
        cashPayouts = cashPayouts,
        cardPayouts = cardPayouts,
        remainingCash = remainingCash,
        remainingCard = remainingCard,
        totalSales = totalSales,
        totalExpenses = totalExpenses,
        totalPayouts = totalPayouts,
        monthIncome = monthIncome,
        monthRecordCount = monthRecordCount,
        monthProfit = monthProfit
    )
}
