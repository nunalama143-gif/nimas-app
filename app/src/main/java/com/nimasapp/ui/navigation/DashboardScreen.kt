package com.nimasapp.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nimasapp.R
import com.nimasapp.ui.components.PremiumAssetImage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private enum class EntryLauncherMode {
    Sale,
    Expense,
    OtherIncome
}

private data class EntryDraft(
    val mode: EntryLauncherMode,
    val paymentMethod: PaymentMethod,
    val amount: String = "",
    val title: String = "",
    val category: String = defaultCategory(mode = mode, paymentMethod = paymentMethod),
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val receiptPhotoPath: String? = null
)

private fun defaultCategory(mode: EntryLauncherMode, paymentMethod: PaymentMethod): String = when (mode) {
    EntryLauncherMode.Sale -> if (paymentMethod == PaymentMethod.Cash) "Cash Sale" else "Card Sale"
    EntryLauncherMode.Expense -> if (paymentMethod == PaymentMethod.Cash) "Cash Expense" else "Card Expense"
    EntryLauncherMode.OtherIncome -> if (paymentMethod == PaymentMethod.Cash) "Other Income Cash" else "Other Income Card"
}

private val EntryTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    summary: FinanceSummary,
    settings: RestaurantSettings,
    onOpenRecords: () -> Unit,
    onOpenPendingCleanup: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveRecord: (FinanceRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showProfitDialog by remember { mutableStateOf(false) }
    var showSalesDialog by remember { mutableStateOf(false) }
    var paymentSelectorMode by remember { mutableStateOf<EntryLauncherMode?>(null) }
    var activeDraft by remember { mutableStateOf<EntryDraft?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val currentDraft = activeDraft
        if (uri != null && currentDraft != null) {
            val savedPath = saveCompressedReceipt(
                context = context,
                sourceUri = uri,
                quality = settings.compressionQualityInt()
            )
            if (savedPath != null) {
                activeDraft = currentDraft.copy(receiptPhotoPath = savedPath)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Restaurant Dashboard",
                        fontWeight = FontWeight.Bold
                    )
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
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DashboardHeroSection(
                    profit = summary.monthProfit.asCurrency(),
                    sales = summary.totalSales.asCurrency(),
                    expenses = summary.totalExpenses.asCurrency(),
                    recordCount = summary.monthRecordCount.toString(),
                    onOpenRecords = onOpenRecords,
                    onOpenProfit = { showProfitDialog = true }
                )
            }
            item {
                DashboardActionButton("Sales Record", onClick = { showSalesDialog = true })
            }
            item {
                DashboardActionButton("Enter Expenses", onClick = { paymentSelectorMode = EntryLauncherMode.Expense })
            }
            item {
                DashboardActionButton("Pending Cleanup", onClick = onOpenPendingCleanup)
            }
            item {
                DashboardActionButton("Reports", onClick = onOpenReports)
            }
            item {
                DashboardActionButton("Restaurant Settings", onClick = onOpenSettings)
            }
            item {
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showProfitDialog) {
        ProfitBreakdownDialog(summary = summary, onDismiss = { showProfitDialog = false })
    }

    if (showSalesDialog) {
        OptionDialog(
            title = "Sales Record",
            message = "Choose the type of sales entry to record.",
            options = listOf("Cash Sale", "Card Sale", "Other Income"),
            onSelect = { option ->
                showSalesDialog = false
                when (option) {
                    "Cash Sale" -> {
                        activeDraft = EntryDraft(
                            mode = EntryLauncherMode.Sale,
                            paymentMethod = PaymentMethod.Cash,
                            title = "Cash Sale"
                        )
                    }
                    "Card Sale" -> {
                        activeDraft = EntryDraft(
                            mode = EntryLauncherMode.Sale,
                            paymentMethod = PaymentMethod.Card,
                            title = "Card Sale"
                        )
                    }
                    "Other Income" -> paymentSelectorMode = EntryLauncherMode.OtherIncome
                }
                formError = null
            },
            onDismiss = { showSalesDialog = false }
        )
    }

    paymentSelectorMode?.let { mode ->
        PaymentMethodDialog(
            title = if (mode == EntryLauncherMode.Expense) "Enter Expenses" else "Other Income",
            onSelect = { method ->
                activeDraft = EntryDraft(
                    mode = mode,
                    paymentMethod = method,
                    title = when (mode) {
                        EntryLauncherMode.Expense -> "Expense Entry"
                        EntryLauncherMode.OtherIncome -> "Other Income Entry"
                        EntryLauncherMode.Sale -> "Sale Entry"
                    }
                )
                paymentSelectorMode = null
                formError = null
            },
            onDismiss = { paymentSelectorMode = null }
        )
    }

    activeDraft?.let { draft ->
        EntryFormDialog(
            draft = draft,
            errorText = formError,
            onDraftChange = {
                activeDraft = it
                formError = null
            },
            onSave = {
                val parsedAmount = draft.amount.trim()
                if (parsedAmount.isBlank()) {
                    formError = "Amount is required"
                } else {
                    onSaveRecord(
                        FinanceRecord(
                            id = System.currentTimeMillis(),
                            kind = when (draft.mode) {
                                EntryLauncherMode.Sale -> RecordKind.Sale
                                EntryLauncherMode.Expense -> RecordKind.Expense
                                EntryLauncherMode.OtherIncome -> RecordKind.OtherIncome
                            },
                            paymentMethod = draft.paymentMethod,
                            amount = if (parsedAmount.startsWith("$")) parsedAmount else "$${parsedAmount}",
                            title = draft.title.ifBlank { draft.category },
                            category = draft.category,
                            createdAt = draft.createdAt,
                            receiptPhotoPath = draft.receiptPhotoPath
                        )
                    )
                    activeDraft = null
                    formError = null
                }
            },
            onAttachReceipt = {
                receiptPicker.launch("image/*")
            },
            onDismiss = {
                activeDraft = null
                formError = null
            }
        )
    }
}

@Composable
private fun DashboardHeroSection(
    profit: String,
    sales: String,
    expenses: String,
    recordCount: String,
    onOpenRecords: () -> Unit,
    onOpenProfit: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumAssetImage(
            resId = R.drawable.dashboard_owner_nima,
            contentDescription = "Dashboard owner visual",
            modifier = Modifier
                .weight(1f)
                .height(220.dp),
            contentScale = ContentScale.Crop,
            cornerRadiusDp = 22
        )

        Card(
            modifier = Modifier
                .weight(1.45f)
                .clickable(onClick = onOpenProfit),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            )
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.primary
                            )
                        )
                    )
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Column {
                    Text(
                        text = "This Month Profit",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = profit,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tap to view detailed breakdown",
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryMiniCard(
                            title = "January Sales",
                            value = sales,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMiniCard(
                            title = "January Expenses",
                            value = expenses,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMiniCard(
                            title = "This Month Records",
                            value = recordCount,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenRecords
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DashboardActionButton(label: String, onClick: () -> Unit = {}) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ProfitBreakdownDialog(summary: FinanceSummary, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = true)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("This Month Profit Breakdown", style = MaterialTheme.typography.headlineMedium)
                ProfitLine("Cash Sales", summary.cashSales.asCurrency())
                ProfitLine("Card Sales", summary.cardSales.asCurrency())
                ProfitLine("Other Income", summary.otherIncome.asCurrency())
                ProfitLine("Cash Expenses", summary.cashExpenses.asCurrency())
                ProfitLine("Card Expenses", summary.cardExpenses.asCurrency())
                ProfitLine("Remaining Cash", summary.remainingCash.asCurrency())
                ProfitLine("Remaining Card", summary.remainingCard.asCurrency())
                ProfitLine("This Month Profit", summary.monthProfit.asCurrency())
                Spacer(modifier = Modifier.height(2.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun ProfitLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun OptionDialog(
    title: String,
    message: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(message)
                options.forEach { option ->
                    Button(
                        onClick = { onSelect(option) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(option)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PaymentMethodDialog(
    title: String,
    onSelect: (PaymentMethod) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose payment type first.")
                Button(onClick = { onSelect(PaymentMethod.Cash) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Cash")
                }
                Button(onClick = { onSelect(PaymentMethod.Card) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Card")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EntryFormDialog(
    draft: EntryDraft,
    errorText: String?,
    onDraftChange: (EntryDraft) -> Unit,
    onSave: () -> Unit,
    onAttachReceipt: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = when (draft.mode) {
                        EntryLauncherMode.Sale -> "Sales Entry Form"
                        EntryLauncherMode.Expense -> "Expense Entry Form"
                        EntryLauncherMode.OtherIncome -> "Other Income Entry Form"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${draft.paymentMethod.name} • ${draft.createdAt.format(EntryTimeFormatter)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = draft.amount,
                    onValueChange = { onDraftChange(draft.copy(amount = it.filter { ch -> ch.isDigit() || ch == '.' })) },
                    label = { Text("Amount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { onDraftChange(draft.copy(title = it)) },
                    label = { Text("Title or Note") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.category,
                    onValueChange = { onDraftChange(draft.copy(category = it)) },
                    label = { Text("Category") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (draft.mode != EntryLauncherMode.OtherIncome) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Receipt Photo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = draft.receiptPhotoPath?.let { "Attached: ${it.substringAfterLast('\\')}" }
                                    ?: "Optional photo attachment for sales/expense records.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = onAttachReceipt) {
                                Text(if (draft.receiptPhotoPath == null) "Attach Receipt" else "Replace Receipt")
                            }
                        }
                    }
                }
                errorText?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onSave,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
