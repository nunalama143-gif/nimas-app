package com.nimasapp.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val RecordBronzeDark = Color(0xFF2B1810)
private val RecordBronzeGold = Color(0xFFF0C06A)
private val RecordBronzeButton = Color(0xFF5D351F)

private val RecordTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a")
private val RecordKindFilters = listOf<RecordKind?>(null, RecordKind.Sale, RecordKind.Expense, RecordKind.Payout, RecordKind.OtherIncome)

private data class RecordDraft(
    val id: Long = 0L,
    val amount: String = "",
    val title: String = "",
    val category: String = "",
    val kind: RecordKind = RecordKind.Sale,
    val paymentMethod: PaymentMethod = PaymentMethod.Cash
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    records: List<FinanceRecord>,
    onBack: () -> Unit,
    onSaveRecord: (FinanceRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf<RecordKind?>(null) }
    var editingRecord by remember { mutableStateOf<RecordDraft?>(null) }
    var deleteCandidate by remember { mutableStateOf<FinanceRecord?>(null) }
    var detailRecord by remember { mutableStateOf<FinanceRecord?>(null) }

    val filteredRecords = records.filter { record ->
        val queryMatches = searchQuery.isBlank() || listOf(
            record.title,
            record.category,
            record.kind.name,
            record.paymentMethod?.name.orEmpty(),
            record.amount
        ).any { it.contains(searchQuery.trim(), ignoreCase = true) }
        val kindMatches = selectedKind == null || record.kind == selectedKind
        queryMatches && kindMatches
    }

    val salesTotal = filteredRecords.filter { it.kind == RecordKind.Sale }.sumOf { it.numericAmount() }
    val expensesTotal = filteredRecords.filter { it.kind == RecordKind.Expense }.sumOf { it.numericAmount() }
    val payoutsTotal = filteredRecords.filter { it.kind == RecordKind.Payout }.sumOf { it.numericAmount() }
    val otherIncomeTotal = filteredRecords.filter { it.kind == RecordKind.OtherIncome }.sumOf { it.numericAmount() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Records", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RecordBronzeButton,
                            contentColor = RecordBronzeGold
                        )
                    ) {
                        Text("Back", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    Button(
                        onClick = { editingRecord = RecordDraft() },
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RecordBronzeButton,
                            contentColor = RecordBronzeGold
                        )
                    ) {
                        Text("Add Record", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RecordBronzeDark,
                    titleContentColor = RecordBronzeGold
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
                HeaderCard(
                    title = "Record Ledger",
                    body = "Search, filter, edit, and remove saved entries with tablet-friendly controls."
                )
            }
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search title, category, amount, or payment") }
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RecordKindFilters) { kind ->
                        SelectionPill(
                            label = kind?.name ?: "All",
                            selected = selectedKind == kind,
                            onClick = { selectedKind = kind }
                        )
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TotalsCard("Sales", salesTotal.asCurrency(), Modifier.weight(1f))
                    TotalsCard("Expenses", expensesTotal.asCurrency(), Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TotalsCard("Payouts", payoutsTotal.asCurrency(), Modifier.weight(1f))
                    TotalsCard("Other Income", otherIncomeTotal.asCurrency(), Modifier.weight(1f))
                }
            }
            if (filteredRecords.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No matching records",
                        body = "Adjust your filters or add a new transaction to begin tracking restaurant activity.",
                        buttonLabel = "Add Record",
                        onClick = { editingRecord = RecordDraft() }
                    )
                }
            } else {
                items(filteredRecords, key = { it.id }) { record ->
                    RecordCard(
                        record = record,
                        onClick = { detailRecord = record },
                        onEdit = {
                            editingRecord = RecordDraft(
                                id = record.id,
                                amount = record.numericAmount().toString(),
                                title = record.title,
                                category = record.category,
                                kind = record.kind,
                                paymentMethod = record.paymentMethod ?: PaymentMethod.Cash
                            )
                        },
                        onDelete = { deleteCandidate = record }
                    )
                }
            }
        }
    }

    editingRecord?.let { draft ->
        RecordEditorDialog(
            draft = draft,
            onDismiss = { editingRecord = null },
            onSave = { updated ->
                val amountText = updated.amount.trim()
                if (amountText.isNotBlank()) {
                    val existing = records.firstOrNull { it.id == updated.id }
                    onSaveRecord(
                        FinanceRecord(
                            id = updated.id,
                            kind = updated.kind,
                            paymentMethod = updated.paymentMethod,
                            amount = if (amountText.startsWith("$")) amountText else "$${amountText}",
                            title = updated.title.ifBlank { updated.kind.name },
                            category = updated.category.ifBlank { defaultCategoryFor(updated.kind) },
                            createdAt = existing?.createdAt ?: LocalDateTime.now(),
                            receiptPhotoPath = existing?.receiptPhotoPath
                        )
                    )
                    editingRecord = null
                }
            }
        )
    }

    detailRecord?.let { record ->
        RecordDetailDialog(
            record = record,
            onDismiss = { detailRecord = null },
            onEdit = {
                detailRecord = null
                editingRecord = RecordDraft(
                    id = record.id,
                    amount = record.numericAmount().toString(),
                    title = record.title,
                    category = record.category,
                    kind = record.kind,
                    paymentMethod = record.paymentMethod ?: PaymentMethod.Cash
                )
            },
            onDelete = {
                detailRecord = null
                deleteCandidate = record
            }
        )
    }

    detailRecord?.let { record ->
        RecordDetailDialog(
            record = record,
            onDismiss = { detailRecord = null },
            onEdit = {
                detailRecord = null
                editingRecord = RecordDraft(
                    id = record.id,
                    amount = record.numericAmount().toString(),
                    title = record.title,
                    category = record.category,
                    kind = record.kind,
                    paymentMethod = record.paymentMethod ?: PaymentMethod.Cash
                )
            },
            onDelete = {
                detailRecord = null
                deleteCandidate = record
            }
        )
    }

    deleteCandidate?.let { record ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Record") },
            text = { Text("Remove ${record.title} from the ledger? This cannot be undone.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteRecord(record.id)
                    deleteCandidate = null
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RecordCard(record: FinanceRecord, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(record.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "${record.kind.name} • ${record.paymentMethod?.name ?: "Manual"} • ${record.category}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = record.createdAt.format(RecordTimeFormatter),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = record.amount,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onEdit) { Text("Edit") }
                    TextButton(onClick = onDelete) { Text("Delete") }
                }
            }
        }
    }
}

@Composable
private fun RecordDetailDialog(
    record: FinanceRecord,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = record.amount,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = when (record.kind) {
                        RecordKind.Expense, RecordKind.Payout -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
                Divider()
                DetailRow("Type", record.kind.name)
                DetailRow("Category", record.category.ifBlank { "—" })
                DetailRow("Payment", record.paymentMethod?.name ?: "Manual")
                DetailRow("Date", record.createdAt.format(RecordTimeFormatter))
                DetailRow("Receipt", if (record.receiptPhotoPath != null) "Attached" else "None")
                Divider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Close") }
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f)
                    ) { Text("Edit") }
                    Button(
                        onClick = onDelete,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    ) { Text("Delete") }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RecordEditorDialog(
    draft: RecordDraft,
    onDismiss: () -> Unit,
    onSave: (RecordDraft) -> Unit
) {
    var amount by remember(draft) { mutableStateOf(draft.amount) }
    var title by remember(draft) { mutableStateOf(draft.title) }
    var category by remember(draft) { mutableStateOf(draft.category) }
    var kind by remember(draft) { mutableStateOf(draft.kind) }
    var paymentMethod by remember(draft) { mutableStateOf(draft.paymentMethod) }
    var errorText by remember(draft) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (draft.id == 0L) "Add Record" else "Edit Record", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorText = null
                    },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())

                Text("Type", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RecordKind.values().toList()) { option ->
                        SelectionPill(
                            label = option.name,
                            selected = kind == option,
                            onClick = {
                                kind = option
                                if (category.isBlank()) {
                                    category = defaultCategoryFor(option)
                                }
                            }
                        )
                    }
                }

                Text("Payment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectionPill("Cash", paymentMethod == PaymentMethod.Cash) { paymentMethod = PaymentMethod.Cash }
                    SelectionPill("Card", paymentMethod == PaymentMethod.Card) { paymentMethod = PaymentMethod.Card }
                }

                Text("Suggested Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categorySuggestionsFor(kind)) { suggestion ->
                        SelectionPill(
                            label = suggestion,
                            selected = category.equals(suggestion, ignoreCase = true),
                            onClick = { category = suggestion }
                        )
                    }
                }

                errorText?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (amount.isBlank()) {
                                errorText = "Amount is required."
                            } else {
                                onSave(draft.copy(amount = amount, title = title, category = category, kind = kind, paymentMethod = paymentMethod))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCard(title: String, body: String) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
            Text(body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, body: String, buttonLabel: String, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyLarge)
            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun TotalsCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(96.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SelectionPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun defaultCategoryFor(kind: RecordKind): String = when (kind) {
    RecordKind.Sale -> "Cash Sale"
    RecordKind.Expense -> "Kitchen Supplies"
    RecordKind.Payout -> "Staff Payout"
    RecordKind.OtherIncome -> "Other Income"
}

private fun categorySuggestionsFor(kind: RecordKind): List<String> = when (kind) {
    RecordKind.Sale -> listOf("Cash Sale", "Card Sale", "Delivery", "Catering")
    RecordKind.Expense -> listOf("Kitchen Supplies", "Utilities", "Packaging", "Maintenance")
    RecordKind.Payout -> listOf("Staff Payout", "Advance", "Vendor Refund")
    RecordKind.OtherIncome -> listOf("Delivery Bonus", "Refund", "Promotion", "Other Income")
}
