package com.nimasapp.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import java.io.File
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val CleanupBronzeDark = Color(0xFF2B1810)
private val CleanupBronzeGold = Color(0xFFF0C06A)
private val CleanupBronzeButton = Color(0xFF5D351F)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingCleanupScreen(
    records: List<FinanceRecord>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var actionMessage by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var exportStart by remember { mutableStateOf("") }
    var exportEnd by remember { mutableStateOf("") }
    var exportError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Pending Cleanup", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CleanupBronzeButton,
                            contentColor = CleanupBronzeGold
                        )
                    ) {
                        Text("Back", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CleanupBronzeDark,
                    titleContentColor = CleanupBronzeGold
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
                ReminderCard(
                    title = "15-Month Retention Window",
                    body = "Entries older than 15 months should be reviewed for export, backup, or secure deletion."
                )
            }
            item {
                ReminderCard(
                    title = "Recommended Cleanup",
                    body = "Create a monthly archive before deleting old local records. Keep at least one encrypted backup."
                )
            }
            item {
                ActionCard(
                    title = "Export All Records",
                    body = "Choose start and end month/year, then export records for that selected date range.",
                    buttonLabel = "Export All Records",
                    onClick = {
                        showExportDialog = true
                        exportError = null
                    }
                )
            }
            item {
                ActionCard(
                    title = "Backup Archive",
                    body = "Create a local backup to memory card / external local storage.",
                    buttonLabel = "Backup Archive",
                    onClick = { showBackupDialog = true }
                )
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export Date Range") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose start and end period in YYYY-MM format.")
                    OutlinedTextField(
                        value = exportStart,
                        onValueChange = {
                            exportStart = it
                            exportError = null
                        },
                        label = { Text("Start Month/Year") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = exportEnd,
                        onValueChange = {
                            exportEnd = it
                            exportError = null
                        },
                        label = { Text("End Month/Year") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    exportError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val start = parseYearMonth(exportStart)
                    val end = parseYearMonth(exportEnd)
                    when {
                        start == null -> exportError = "Invalid start period. Use YYYY-MM."
                        end == null -> exportError = "Invalid end period. Use YYYY-MM."
                        start > end -> exportError = "Start period must be earlier than or equal to end period."
                        else -> {
                            val exportPath = exportRecordsByRange(context, records, start, end)
                            actionMessage = "Exported ${start} to ${end}: $exportPath"
                            showExportDialog = false
                        }
                    }
                }) {
                    Text("Export")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Backup Archive") },
            text = { Text("Back up now to memory card / local external storage?") },
            confirmButton = {
                Button(onClick = {
                    val backupPath = backupRecordsToExternalStorage(context, records)
                    actionMessage = "Backup saved: $backupPath"
                    showBackupDialog = false
                }) {
                    Text("Yes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text("No")
                }
            }
        )
    }

    actionMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { actionMessage = null },
            title = { Text("Cleanup Action") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { actionMessage = null }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun ReminderCard(title: String, body: String) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private fun parseYearMonth(value: String): YearMonth? {
    return runCatching { YearMonth.parse(value.trim()) }.getOrNull()
}

private fun exportRecordsByRange(
    context: android.content.Context,
    records: List<FinanceRecord>,
    start: YearMonth,
    end: YearMonth
): String {
    val targetDir = File(context.filesDir, "cleanup_exports")
    if (!targetDir.exists()) {
        targetDir.mkdirs()
    }

    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    val filtered = records.filter {
        val ym = YearMonth.from(it.createdAt)
        ym >= start && ym <= end
    }

    val file = File(targetDir, "records_${start}_to_${end}_${System.currentTimeMillis()}.csv")
    val header = "id,kind,paymentMethod,amount,title,category,createdAt,receiptPhotoPath"
    val rows = filtered.joinToString("\n") {
        listOf(
            it.id.toString(),
            it.kind.name,
            it.paymentMethod?.name.orEmpty(),
            it.amount,
            escapeCsv(it.title),
            escapeCsv(it.category),
            it.createdAt.format(formatter),
            it.receiptPhotoPath.orEmpty()
        ).joinToString(",")
    }
    file.writeText(if (rows.isBlank()) header else "$header\n$rows")
    return file.absolutePath
}

private fun backupRecordsToExternalStorage(
    context: android.content.Context,
    records: List<FinanceRecord>
): String {
    val targetBase = context.getExternalFilesDir(null) ?: context.filesDir
    val backupDir = File(targetBase, "backup_archive")
    if (!backupDir.exists()) {
        backupDir.mkdirs()
    }

    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    val file = File(backupDir, "backup_${System.currentTimeMillis()}.csv")
    val header = "id,kind,paymentMethod,amount,title,category,createdAt,receiptPhotoPath"
    val rows = records.joinToString("\n") {
        listOf(
            it.id.toString(),
            it.kind.name,
            it.paymentMethod?.name.orEmpty(),
            it.amount,
            escapeCsv(it.title),
            escapeCsv(it.category),
            it.createdAt.format(formatter),
            it.receiptPhotoPath.orEmpty()
        ).joinToString(",")
    }
    file.writeText(if (rows.isBlank()) header else "$header\n$rows")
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
private fun ActionCard(
    title: String,
    body: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(buttonLabel)
            }
        }
    }
}
