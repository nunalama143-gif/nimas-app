package com.nimasapp.ui.navigation

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ExpenseTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a")
private val ExpenseCategories = listOf("All", "Kitchen Supplies", "Utilities", "Packaging", "Maintenance", "Cleaning", "Transport")
private val ExpenseBronzeDark = Color(0xFF2B1810)
private val ExpenseBronzeGold = Color(0xFFF0C06A)
private val ExpenseBronzeButton = Color(0xFF5D351F)

private data class ExpenseDraft(
    val id: Long = 0L,
    val amount: String = "",
    val title: String = "",
    val category: String = "Kitchen Supplies",
    val paymentMethod: PaymentMethod = PaymentMethod.Cash,
    val receiptPhotoPath: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    records: List<FinanceRecord>,
    onBack: () -> Unit,
    onSaveExpense: (FinanceRecord) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val expenses = records.filter { it.kind == RecordKind.Expense }
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<ExpenseDraft?>(null) }
    var deleteCandidate by remember { mutableStateOf<FinanceRecord?>(null) }
    var showAttachChoiceDialog by remember { mutableStateOf(false) }
    var pendingCameraCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraCapturePath by remember { mutableStateOf<String?>(null) }
    var receiptFlowMessage by remember { mutableStateOf<String?>(null) }
    var isAttachingReceipt by remember { mutableStateOf(false) }

    fun clearPendingCameraCapture() {
        val currentPath = pendingCameraCapturePath
        if (currentPath != null) {
            try {
                File(currentPath).delete()
            } catch (_: Exception) {
                // Ignore temp cleanup failures
            }
        }
        pendingCameraCaptureUri = null
        pendingCameraCapturePath = null
    }

    fun autoAttachReceiptFromUri(sourceUri: Uri, onComplete: (() -> Unit)? = null) {
        val draftIdAtStart = editing?.id ?: run {
            onComplete?.invoke()
            return
        }
        isAttachingReceipt = true
        receiptFlowMessage = "Processing receipt..."
        coroutineScope.launch {
            val savedPath = withContext(Dispatchers.Default) {
                try {
                    // Decode the source image safely
                    val bitmap = decodeReceiptBitmapFromUri(context, sourceUri)
                    if (bitmap == null) {
                        return@withContext null
                    }

                    // Try to crop; if crop fails, use original bitmap
                    val processedBitmap = suggestReceiptCrop(bitmap) ?: bitmap
                    
                    // Compress and save
                    saveCompressedReceiptBitmap(
                        context = context,
                        bitmap = processedBitmap,
                        quality = 82
                    )
                } catch (e: Exception) {
                    // Catch any unexpected errors (OOM, IO, etc) without crashing
                    null
                }
            }

            if (savedPath != null) {
                // Attach to current draft only if user is still editing the same record.
                val latest = editing
                if (latest != null && latest.id == draftIdAtStart) {
                    editing = latest.copy(receiptPhotoPath = savedPath)
                }
                receiptFlowMessage = "Receipt Attached ✓"
            } else {
                receiptFlowMessage = "Could not process receipt. Please try again."
            }
            isAttachingReceipt = false
            onComplete?.invoke()
        }
    }

    val receiptCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val currentUri = pendingCameraCaptureUri
        if (success && currentUri != null) {
            autoAttachReceiptFromUri(currentUri) {
                clearPendingCameraCapture()
            }
        } else {
            clearPendingCameraCapture()
        }
    }

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                autoAttachReceiptFromUri(uri)
            } catch (e: Exception) {
                receiptFlowMessage = "Failed to attach receipt. Please try again."
            }
        }
    }

    val filtered = expenses.filter { expense ->
        val queryMatches = query.isBlank() || listOf(
            expense.title,
            expense.category,
            expense.amount,
            expense.paymentMethod?.name.orEmpty()
        ).any { it.contains(query.trim(), ignoreCase = true) }
        val categoryMatches = selectedCategory == "All" || expense.category.equals(selectedCategory, ignoreCase = true)
        queryMatches && categoryMatches
    }

    val cashTotal = filtered.filter { it.paymentMethod == PaymentMethod.Cash }.sumOf { it.numericAmount() }
    val cardTotal = filtered.filter { it.paymentMethod == PaymentMethod.Card }.sumOf { it.numericAmount() }
    val allCategories = (ExpenseCategories + expenses.map { it.category }).distinct()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Expenses", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpenseBronzeButton,
                            contentColor = ExpenseBronzeGold
                        )
                    ) {
                        Text("Back", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    Button(
                        onClick = { editing = ExpenseDraft() },
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpenseBronzeButton,
                            contentColor = ExpenseBronzeGold
                        )
                    ) {
                        Text("Add Expense", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ExpenseBronzeDark,
                    titleContentColor = ExpenseBronzeGold
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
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
                    title = "Expense Control",
                    body = "Track outgoing cash and card spending with editable categories and fast filters."
                )
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    label = { Text("Search expenses") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allCategories) { category ->
                        SelectionPill(
                            label = category,
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category }
                        )
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TotalsCard("Cash Expenses", cashTotal.asCurrency(), Modifier.weight(1f))
                    TotalsCard("Card Expenses", cardTotal.asCurrency(), Modifier.weight(1f))
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No expenses found",
                        body = "Add your first expense or switch categories to review saved costs.",
                        buttonLabel = "Add Expense",
                        onClick = { editing = ExpenseDraft() }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { expense ->
                    ExpenseCard(
                        expense = expense,
                        onEdit = {
                            editing = ExpenseDraft(
                                id = expense.id,
                                amount = expense.numericAmount().toString(),
                                title = expense.title,
                                category = expense.category,
                                paymentMethod = expense.paymentMethod ?: PaymentMethod.Cash,
                                receiptPhotoPath = expense.receiptPhotoPath
                            )
                        },
                        onDelete = { deleteCandidate = expense }
                    )
                }
            }
        }
    }

    editing?.let { draft ->
        ExpenseEditorDialog(
            draft = draft,
            categories = allCategories.filter { it != "All" },
            isAttachingReceipt = isAttachingReceipt,
            onDraftChange = {
                editing = it
                if (!isAttachingReceipt) {
                    receiptFlowMessage = null
                }
            },
            onAttachReceipt = { showAttachChoiceDialog = true },
            receiptFlowMessage = receiptFlowMessage,
            onDismiss = { editing = null },
            onSave = { updated ->
                if (isAttachingReceipt) {
                    receiptFlowMessage = "Please wait, receipt is still processing."
                    return@ExpenseEditorDialog
                }
                val amountText = updated.amount.trim()
                if (amountText.isNotBlank()) {
                    onSaveExpense(
                        FinanceRecord(
                            id = updated.id,
                            kind = RecordKind.Expense,
                            paymentMethod = updated.paymentMethod,
                            amount = if (amountText.startsWith("$")) amountText else "$${amountText}",
                            title = updated.title.ifBlank { "Expense" },
                            category = updated.category.ifBlank { "Kitchen Supplies" },
                            createdAt = if (updated.id == 0L) LocalDateTime.now() else records.firstOrNull { it.id == updated.id }?.createdAt
                                ?: LocalDateTime.now(),
                            receiptPhotoPath = updated.receiptPhotoPath
                        )
                    )
                    editing = null
                }
            }
        )
    }

    if (showAttachChoiceDialog) {
        AttachReceiptChoiceDialog(
            onCamera = {
                showAttachChoiceDialog = false
                val tempCaptureFile = createTempReceiptCaptureFile(context)
                val tempCaptureUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    tempCaptureFile
                )
                pendingCameraCapturePath = tempCaptureFile.absolutePath
                pendingCameraCaptureUri = tempCaptureUri
                receiptCameraLauncher.launch(tempCaptureUri)
            },
            onGallery = {
                showAttachChoiceDialog = false
                receiptPicker.launch("image/*")
            },
            onCancel = { showAttachChoiceDialog = false }
        )
    }

    deleteCandidate?.let { expense ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Expense") },
            text = { Text("Remove ${expense.title} from saved expenses? This cannot be undone.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteExpense(expense.id)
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
private fun ExpenseCard(expense: FinanceRecord, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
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
                Text(expense.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "${expense.paymentMethod?.name ?: "Manual"} • ${expense.category}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = expense.createdAt.format(ExpenseTimeFormatter),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (expense.receiptPhotoPath != null) {
                    Text(
                        text = "Receipt attached",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = expense.amount,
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
private fun ExpenseEditorDialog(
    draft: ExpenseDraft,
    categories: List<String>,
    isAttachingReceipt: Boolean,
    onDraftChange: (ExpenseDraft) -> Unit,
    onAttachReceipt: () -> Unit,
    receiptFlowMessage: String?,
    onDismiss: () -> Unit,
    onSave: (ExpenseDraft) -> Unit
) {
    var errorText by remember(draft.id) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (draft.id == 0L) "Add Expense" else "Edit Expense", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = draft.amount,
                    onValueChange = {
                        onDraftChange(draft.copy(amount = it.filter { ch -> ch.isDigit() || ch == '.' }))
                        errorText = null
                    },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = {
                        onDraftChange(draft.copy(title = it))
                        errorText = null
                    },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.category,
                    onValueChange = {
                        onDraftChange(draft.copy(category = it))
                        errorText = null
                    },
                    label = { Text("Category") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Payment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectionPill("Cash", draft.paymentMethod == PaymentMethod.Cash) {
                        onDraftChange(draft.copy(paymentMethod = PaymentMethod.Cash))
                        errorText = null
                    }
                    SelectionPill("Card", draft.paymentMethod == PaymentMethod.Card) {
                        onDraftChange(draft.copy(paymentMethod = PaymentMethod.Card))
                        errorText = null
                    }
                }

                Text("Suggested Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { suggestion ->
                        SelectionPill(
                            label = suggestion,
                            selected = draft.category.equals(suggestion, ignoreCase = true),
                            onClick = {
                                onDraftChange(draft.copy(category = suggestion))
                                errorText = null
                            }
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Receipt Photo (Optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = draft.receiptPhotoPath?.let { "Attached: ${it.substringAfterLast('\\')}" }
                                ?: "You can save expense without a receipt.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onAttachReceipt, enabled = !isAttachingReceipt) {
                            Text(
                                if (isAttachingReceipt) "Processing..."
                                else if (draft.receiptPhotoPath == null) "Attach Receipt"
                                else "Replace Receipt"
                            )
                        }
                        receiptFlowMessage?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                errorText?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (draft.amount.isBlank()) {
                                errorText = "Amount is required."
                            } else {
                                onSave(draft)
                            }
                        },
                        enabled = !isAttachingReceipt,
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
private fun AttachReceiptChoiceDialog(
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Attach Receipt", fontWeight = FontWeight.Bold) },
        text = { Text("Choose receipt source.") },
        confirmButton = {
            Button(onClick = onCamera) {
                Text("Camera")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onGallery) {
                    Text("Gallery")
                }
                TextButton(onClick = onCancel) {
                    Text("Cancel")
                }
            }
        }
    )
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
