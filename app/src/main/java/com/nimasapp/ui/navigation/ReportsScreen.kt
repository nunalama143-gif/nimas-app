package com.nimasapp.ui.navigation

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.io.File
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ReportBronzeDark = Color(0xFF2B1810)
private val ReportBronzeGold = Color(0xFFF0C06A)
private val ReportBronzeButton = Color(0xFF5D351F)

private val CsvDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

private data class YearlyMonthBreakdown(
    val monthLabel: String,
    val profit: Double,
    val expenses: Double,
    val income: Double
)

private data class DailyEntry(
    val date: java.time.LocalDate,
    val income: Double,
    val expenses: Double
) {
    val net: Double get() = income - expenses
}

private data class ReportMetrics(
    val todayIncome: Double,
    val todayExpenses: Double,
    val monthIncome: Double,
    val monthExpenses: Double,
    val topExpenseCategories: List<Pair<String, Double>>,
    val yearlyCashIncome: Double,
    val yearlyCardIncome: Double,
    val yearlyUnknownIncome: Double,
    val yearlyExpenses: Double,
    val yearlyPayouts: Double,
    val yearlyMonthBreakdown: List<YearlyMonthBreakdown>,
    val monthDailyBreakdown: List<DailyEntry>
) {
    val yearlyIncome: Double
        get() = yearlyCashIncome + yearlyCardIncome + yearlyUnknownIncome
    val yearlyNetProfit: Double
        get() = yearlyIncome - yearlyExpenses - yearlyPayouts
}

private fun buildReportMetrics(
    records: List<FinanceRecord>,
    today: LocalDate,
    currentMonth: YearMonth,
    currentYear: Int
): ReportMetrics {
    var todayIncome = 0.0
    var todayExpenses = 0.0
    var monthIncome = 0.0
    var monthExpenses = 0.0

    val monthCategoryTotals = mutableMapOf<String, Double>()

    var yearlyCashIncome = 0.0
    var yearlyCardIncome = 0.0
    var yearlyUnknownIncome = 0.0
    var yearlyExpenses = 0.0
    var yearlyPayouts = 0.0

    val yearIncomeByMonth = DoubleArray(12)
    val yearExpensesByMonth = DoubleArray(12)
    val yearPayoutsByMonth = DoubleArray(12)

    // Per-day maps for current month's daily breakdown
    val dailyIncomeMap = mutableMapOf<java.time.LocalDate, Double>()
    val dailyExpenseMap = mutableMapOf<java.time.LocalDate, Double>()

    records.forEach { record ->
        val amount = record.numericAmount()
        val date = record.createdAt.toLocalDate()
        val ym = YearMonth.from(record.createdAt)

        if (date == today) {
            when (record.kind) {
                RecordKind.Sale, RecordKind.OtherIncome -> todayIncome += amount
                RecordKind.Expense -> todayExpenses += amount
                RecordKind.Payout -> Unit
            }
        }

        if (ym == currentMonth) {
            when (record.kind) {
                RecordKind.Sale, RecordKind.OtherIncome -> {
                    monthIncome += amount
                    dailyIncomeMap[date] = (dailyIncomeMap[date] ?: 0.0) + amount
                }
                RecordKind.Expense -> {
                    monthExpenses += amount
                    val key = record.category.ifBlank { "Uncategorized" }
                    monthCategoryTotals[key] = (monthCategoryTotals[key] ?: 0.0) + amount
                    dailyExpenseMap[date] = (dailyExpenseMap[date] ?: 0.0) + amount
                }
                RecordKind.Payout -> Unit
            }
        }

        if (record.createdAt.year == currentYear) {
            val monthIndex = record.createdAt.monthValue - 1
            when (record.kind) {
                RecordKind.Sale, RecordKind.OtherIncome -> {
                    when (record.paymentMethod) {
                        PaymentMethod.Cash -> yearlyCashIncome += amount
                        PaymentMethod.Card -> yearlyCardIncome += amount
                        null -> yearlyUnknownIncome += amount
                    }
                    yearIncomeByMonth[monthIndex] += amount
                }
                RecordKind.Expense -> {
                    yearlyExpenses += amount
                    yearExpensesByMonth[monthIndex] += amount
                }
                RecordKind.Payout -> {
                    yearlyPayouts += amount
                    yearPayoutsByMonth[monthIndex] += amount
                }
            }
        }
    }

    val topExpenseCategories = monthCategoryTotals
        .toList()
        .sortedByDescending { it.second }
        .take(3)

    val yearlyMonthBreakdown = Month.entries.map { month ->
        val i = month.value - 1
        YearlyMonthBreakdown(
            monthLabel = month.getDisplayName(TextStyle.FULL, Locale.getDefault()),
            profit = yearIncomeByMonth[i] - yearExpensesByMonth[i] - yearPayoutsByMonth[i],
            expenses = yearExpensesByMonth[i],
            income = yearIncomeByMonth[i]
        )
    }

    // Build per-day list sorted descending for current month
    val allDays = (dailyIncomeMap.keys + dailyExpenseMap.keys).toSortedSet(compareByDescending { it })
    val monthDailyBreakdown = allDays.map { day ->
        DailyEntry(
            date = day,
            income = dailyIncomeMap[day] ?: 0.0,
            expenses = dailyExpenseMap[day] ?: 0.0
        )
    }

    return ReportMetrics(
        todayIncome = todayIncome,
        todayExpenses = todayExpenses,
        monthIncome = monthIncome,
        monthExpenses = monthExpenses,
        topExpenseCategories = topExpenseCategories,
        yearlyCashIncome = yearlyCashIncome,
        yearlyCardIncome = yearlyCardIncome,
        yearlyUnknownIncome = yearlyUnknownIncome,
        yearlyExpenses = yearlyExpenses,
        yearlyPayouts = yearlyPayouts,
        yearlyMonthBreakdown = yearlyMonthBreakdown,
        monthDailyBreakdown = monthDailyBreakdown
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    summary: FinanceSummary,
    records: List<FinanceRecord>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var showYearlyReport by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val currentMonth = YearMonth.now()
    val currentYear = today.year
    val metrics = remember(records, today, currentMonth, currentYear) {
        buildReportMetrics(
            records = records,
            today = today,
            currentMonth = currentMonth,
            currentYear = currentYear
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Reports", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ReportBronzeButton,
                            contentColor = ReportBronzeGold
                        )
                    ) {
                        Text("Back", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ReportBronzeDark,
                    titleContentColor = ReportBronzeGold
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                )
                .padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ReportHeroCard(
                    title = "Performance Summary",
                    subtitle = "Premium offline reporting powered by saved Room data."
                )
            }
            item {
                YearlyReportEntryCard(
                    year = currentYear,
                    onOpenYearlyReport = { showYearlyReport = true }
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportMetricCard("Today Income", metrics.todayIncome.asCurrency(), Modifier.weight(1f))
                    ReportMetricCard("Today Expenses", metrics.todayExpenses.asCurrency(), Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportMetricCard("Month Income", metrics.monthIncome.asCurrency(), Modifier.weight(1f))
                    ReportMetricCard("Month Expenses", metrics.monthExpenses.asCurrency(), Modifier.weight(1f))
                }
            }
            item {
                ReportCard(
                    "Net Profit",
                    listOf(
                        "Today Net" to (metrics.todayIncome - metrics.todayExpenses).asCurrency(),
                        "Month Net" to summary.monthProfit.asCurrency(),
                        "Month Records" to summary.monthRecordCount.toString()
                    )
                )
            }
            item {
                ReportCard(
                    "Cash vs Card",
                    listOf(
                        "Cash Sales" to summary.cashSales.asCurrency(),
                        "Card Sales" to summary.cardSales.asCurrency(),
                        "Cash Expenses" to summary.cashExpenses.asCurrency(),
                        "Card Expenses" to summary.cardExpenses.asCurrency(),
                        "Cash Net" to summary.remainingCash.asCurrency(),
                        "Card Net" to summary.remainingCard.asCurrency()
                    )
                )
            }
            item {
                ReportCard(
                    "Top Expense Categories",
                    if (metrics.topExpenseCategories.isEmpty()) {
                        listOf("No expense data" to "Add expenses to unlock category insights")
                    } else {
                        metrics.topExpenseCategories.map { (category, total) -> category to total.asCurrency() }
                    }
                )
            }
            if (metrics.monthDailyBreakdown.isNotEmpty()) {
                item {
                    MonthDailyBreakdownCard(
                        month = currentMonth,
                        entries = metrics.monthDailyBreakdown
                    )
                }
            }
            item {
                ReportCard(
                    "Summary Cards",
                    listOf(
                        "Sales Only" to summary.totalSales.asCurrency(),
                        "Other Income" to summary.otherIncome.asCurrency(),
                        "Payouts" to summary.totalPayouts.asCurrency(),
                        "Month Income" to summary.monthIncome.asCurrency()
                    )
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val path = exportRecordsCsv(context.filesDir, records)
                            exportMessage = "CSV exported to: $path"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Export CSV")
                    }
                    Button(
                        onClick = {
                            val path = exportSummaryPdf(
                                context.filesDir,
                                summary,
                                metrics.todayIncome,
                                metrics.todayExpenses,
                                metrics.monthIncome,
                                metrics.monthExpenses,
                                metrics.topExpenseCategories
                            )
                            exportMessage = "PDF exported to: $path"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Export PDF")
                    }
                }
            }
        }
    }

    exportMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { exportMessage = null },
            title = { Text("Export Complete") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { exportMessage = null }) {
                    Text("OK")
                }
            }
        )
    }

    if (showYearlyReport) {
        YearlyReportDialog(
            year = currentYear,
            yearlyIncome = metrics.yearlyIncome,
            yearlyExpenses = metrics.yearlyExpenses,
            yearlyPayouts = metrics.yearlyPayouts,
            yearlyNetProfit = metrics.yearlyNetProfit,
            monthlyBreakdown = metrics.yearlyMonthBreakdown,
            onDismiss = { showYearlyReport = false }
        )
    }
}

private fun exportRecordsCsv(baseDir: File, records: List<FinanceRecord>): String {
    val exportDir = File(baseDir, "exports")
    if (!exportDir.exists()) {
        exportDir.mkdirs()
    }

    val file = File(exportDir, "nimas_report_${System.currentTimeMillis()}.csv")
    val header = "id,kind,paymentMethod,amount,title,category,createdAt,receiptPhotoPath"
    val rows = records.joinToString("\n") { record ->
        listOf(
            record.id.toString(),
            record.kind.name,
            record.paymentMethod?.name.orEmpty(),
            record.amount,
            escapeCsv(record.title),
            escapeCsv(record.category),
            record.createdAt.format(CsvDateFormatter),
            record.receiptPhotoPath.orEmpty()
        ).joinToString(",")
    }

    file.writeText("$header\n$rows")
    return file.absolutePath
}

private fun exportSummaryPdf(
    baseDir: File,
    summary: FinanceSummary,
    todayIncome: Double,
    todayExpenses: Double,
    monthIncome: Double,
    monthExpenses: Double,
    topExpenseCategories: List<Pair<String, Double>>
): String {
    val exportDir = File(baseDir, "exports")
    if (!exportDir.exists()) {
        exportDir.mkdirs()
    }

    val file = File(exportDir, "nimas_summary_${System.currentTimeMillis()}.pdf")
    val pdf = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(1240, 1754, 1).create()
    val page = pdf.startPage(pageInfo)
    val canvas = page.canvas
    val titlePaint = Paint().apply {
        textSize = 42f
        isFakeBoldText = true
    }
    val bodyPaint = Paint().apply {
        textSize = 26f
    }

    var y = 90f
    canvas.drawText("Nima's App Financial Summary", 72f, y, titlePaint)
    y += 70f
    listOf(
        "Today Income: ${todayIncome.asCurrency()}",
        "Today Expenses: ${todayExpenses.asCurrency()}",
        "Month Income: ${monthIncome.asCurrency()}",
        "Month Expenses: ${monthExpenses.asCurrency()}",
        "Month Profit: ${summary.monthProfit.asCurrency()}",
        "Cash Net: ${summary.remainingCash.asCurrency()}",
        "Card Net: ${summary.remainingCard.asCurrency()}"
    ).forEach { line ->
        canvas.drawText(line, 72f, y, bodyPaint)
        y += 42f
    }

    y += 24f
    canvas.drawText("Top Expense Categories", 72f, y, titlePaint)
    y += 58f
    if (topExpenseCategories.isEmpty()) {
        canvas.drawText("No expense categories recorded this month.", 72f, y, bodyPaint)
    } else {
        topExpenseCategories.forEach { (category, total) ->
            canvas.drawText("$category: ${total.asCurrency()}", 72f, y, bodyPaint)
            y += 40f
        }
    }

    pdf.finishPage(page)
    file.outputStream().use { output ->
        pdf.writeTo(output)
    }
    pdf.close()
    return file.absolutePath
}

private fun escapeCsv(value: String): String {
    val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
    return if (needsQuotes) {
        "\"${value.replace("\"", "\"\"")}\""
    } else {
        value
    }
}

@Composable
private fun ReportHeroCard(title: String, subtitle: String) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun YearlyReportEntryCard(year: Int, onOpenYearlyReport: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Yearly Report",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Current year only ($year). Includes income, expenses, payouts, and monthly breakdown.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = onOpenYearlyReport,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Open Yearly Report")
            }
        }
    }
}

@Composable
private fun YearlyReportDialog(
    year: Int,
    yearlyIncome: Double,
    yearlyExpenses: Double,
    yearlyPayouts: Double,
    yearlyNetProfit: Double,
    monthlyBreakdown: List<YearlyMonthBreakdown>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Yearly Report • $year",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )

                ReportCard(
                    title = "Year Totals",
                    values = listOf(
                        "Yearly Income" to yearlyIncome.asCurrency(),
                        "Yearly Expenses" to yearlyExpenses.asCurrency(),
                        "Yearly Payouts" to yearlyPayouts.asCurrency(),
                        "Yearly Net Profit" to yearlyNetProfit.asCurrency()
                    )
                )

                Text(
                    "Month-by-Month Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(monthlyBreakdown) { month ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(month.monthLabel, fontWeight = FontWeight.SemiBold)
                                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                        Text("Income: ${month.income.asCurrency()}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                        Text("Expenses: ${month.expenses.asCurrency()}")
                                        Text(
                                            "Net: ${month.profit.asCurrency()}",
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (month.profit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun ReportMetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ReportCard(title: String, values: List<Pair<String, String>>) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            values.forEach { (label, value) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.bodyLarge)
                    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MonthDailyBreakdownCard(
    month: YearMonth,
    entries: List<DailyEntry>
) {
    val DayFormatter = java.time.format.DateTimeFormatter.ofPattern("EEE d")
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "This Month  \u2022  Day by Day",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            // header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Date", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Income", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Expenses", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Net", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            entries.forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = entry.date.format(DayFormatter),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = entry.income.asCurrency(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = entry.expenses.asCurrency(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = entry.net.asCurrency(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (entry.net >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
