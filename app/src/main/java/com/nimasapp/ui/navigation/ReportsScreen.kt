package com.nimasapp.ui.navigation

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val CsvDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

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
    val today = LocalDate.now()
    val currentMonth = YearMonth.now()

    val todayIncome = records
        .filter { it.createdAt.toLocalDate() == today && (it.kind == RecordKind.Sale || it.kind == RecordKind.OtherIncome) }
        .sumOf { it.numericAmount() }
    val todayExpenses = records
        .filter { it.createdAt.toLocalDate() == today && it.kind == RecordKind.Expense }
        .sumOf { it.numericAmount() }
    val monthIncome = records
        .filter { YearMonth.from(it.createdAt) == currentMonth && (it.kind == RecordKind.Sale || it.kind == RecordKind.OtherIncome) }
        .sumOf { it.numericAmount() }
    val monthExpenses = records
        .filter { YearMonth.from(it.createdAt) == currentMonth && it.kind == RecordKind.Expense }
        .sumOf { it.numericAmount() }
    val topExpenseCategories = records
        .filter { YearMonth.from(it.createdAt) == currentMonth && it.kind == RecordKind.Expense }
        .groupBy { it.category }
        .mapValues { entry -> entry.value.sumOf { it.numericAmount() } }
        .toList()
        .sortedByDescending { it.second }
        .take(3)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Reports", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportMetricCard("Today Income", todayIncome.asCurrency(), Modifier.weight(1f))
                    ReportMetricCard("Today Expenses", todayExpenses.asCurrency(), Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportMetricCard("Month Income", monthIncome.asCurrency(), Modifier.weight(1f))
                    ReportMetricCard("Month Expenses", monthExpenses.asCurrency(), Modifier.weight(1f))
                }
            }
            item {
                ReportCard(
                    "Net Profit",
                    listOf(
                        "Today Net" to (todayIncome - todayExpenses).asCurrency(),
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
                    if (topExpenseCategories.isEmpty()) {
                        listOf("No expense data" to "Add expenses to unlock category insights")
                    } else {
                        topExpenseCategories.map { (category, total) -> category to total.asCurrency() }
                    }
                )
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
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export CSV")
                    }
                    Button(
                        onClick = {
                            val path = exportSummaryPdf(context.filesDir, summary, todayIncome, todayExpenses, monthIncome, monthExpenses, topExpenseCategories)
                            exportMessage = "PDF exported to: $path"
                        },
                        modifier = Modifier.weight(1f)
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
