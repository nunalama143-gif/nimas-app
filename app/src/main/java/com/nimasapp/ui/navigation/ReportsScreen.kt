package com.nimasapp.ui.navigation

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
import java.time.format.DateTimeFormatter

private val CsvDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    summary: FinanceSummary,
    records: List<FinanceRecord>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var exportMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Reports", fontWeight = FontWeight.Bold) },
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
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ReportCard(
                    "Monthly Totals",
                    listOf(
                        "Sales" to summary.totalSales.asCurrency(),
                        "Expenses" to summary.totalExpenses.asCurrency(),
                        "Profit" to summary.monthProfit.asCurrency()
                    )
                )
            }
            item {
                ReportCard(
                    "Cash vs Card",
                    listOf(
                        "Cash Net" to summary.remainingCash.asCurrency(),
                        "Card Net" to summary.remainingCard.asCurrency(),
                        "Payouts" to summary.totalPayouts.asCurrency()
                    )
                )
            }
            item {
                ReportCard(
                    "Other Income",
                    listOf(
                        "Other Income Total" to summary.otherIncome.asCurrency(),
                        "Month Records" to summary.monthRecordCount.toString()
                    )
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        val path = exportRecordsCsv(context.filesDir, records)
                        exportMessage = "CSV exported to: $path"
                    }, modifier = Modifier.weight(1f)) {
                        Text("Export CSV")
                    }
                    Button(onClick = {
                        exportMessage = "PDF summary export placeholder is ready for next phase."
                    }, modifier = Modifier.weight(1f)) {
                        Text("Export PDF")
                    }
                }
            }
        }
    }

    exportMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { exportMessage = null },
            title = { Text("Export") },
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

private fun escapeCsv(value: String): String {
    val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
    return if (needsQuotes) {
        "\"${value.replace("\"", "\"\"")}\""
    } else {
        value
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
