package com.nimasapp.ui.navigation

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nimasapp.R
import com.nimasapp.ui.components.PremiumAssetImage
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private enum class EntryLauncherMode {
    Sale,
    Expense,
    OtherIncome,
    Payout
}

private data class EntryDraft(
    val mode: EntryLauncherMode,
    val paymentMethod: PaymentMethod,
    val amount: String = "",
    val title: String = "",
    val category: String = defaultCategory(mode = mode, paymentMethod = paymentMethod),
    val createdAt: LocalDateTime = LocalDateTime.now()
)

private fun defaultCategory(mode: EntryLauncherMode, paymentMethod: PaymentMethod): String = when (mode) {
    EntryLauncherMode.Sale -> if (paymentMethod == PaymentMethod.Cash) "Cash Sale" else "Card Sale"
    EntryLauncherMode.Expense -> if (paymentMethod == PaymentMethod.Cash) "Cash Expense" else "Card Expense"
    EntryLauncherMode.OtherIncome -> if (paymentMethod == PaymentMethod.Cash) "Other Income Cash" else "Other Income Card"
    EntryLauncherMode.Payout -> if (paymentMethod == PaymentMethod.Cash) "Cash Payout" else "Card Payout"
}

private val EntryTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a")
private val DashboardDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy")
private val BronzeDark = Color(0xFF2B1810)
private val BronzeMid = Color(0xFF4A2A1B)
private val BronzeLight = Color(0xFF6B3C24)
private val BronzeGold = Color(0xFFF0C06A)
private val BronzeBorder = Color(0xFF9A6230)
private val ReceiptInactive = Color(0xFF7F7F7F)

private fun EntryDraft.reviewTypeLabel(): String = when (mode) {
    EntryLauncherMode.Sale -> if (paymentMethod == PaymentMethod.Cash) "Cash Income" else "Card Income"
    EntryLauncherMode.Expense -> "Expense"
    EntryLauncherMode.OtherIncome -> "Other Income"
    EntryLauncherMode.Payout -> "Payout"
}

private fun EntryDraft.reviewCategoryLabel(): String = if (mode == EntryLauncherMode.Payout) "Payout" else category

private fun EntryDraft.reviewDetailsLabel(): String = title.ifBlank {
    if (mode == EntryLauncherMode.Payout) "Payout" else reviewCategoryLabel()
}

private fun EntryDraft.toFinanceRecord(): FinanceRecord {
    val kindToSave = when (mode) {
        EntryLauncherMode.Sale -> RecordKind.Sale
        EntryLauncherMode.Expense -> RecordKind.Expense
        EntryLauncherMode.OtherIncome -> RecordKind.OtherIncome
        EntryLauncherMode.Payout -> RecordKind.Payout
    }
    val parsedAmount = amount.trim()
    return FinanceRecord(
        id = 0L,
        kind = kindToSave,
        paymentMethod = paymentMethod,
        amount = if (parsedAmount.startsWith("$")) parsedAmount else "$${parsedAmount}",
        title = title.ifBlank {
            if (mode == EntryLauncherMode.Payout) "Payout" else reviewCategoryLabel()
        },
        category = reviewCategoryLabel(),
        createdAt = createdAt,
        receiptPhotoPath = null
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    records: List<FinanceRecord>,
    summary: FinanceSummary,
    settings: RestaurantSettings,
    activeUser: AdminManagedUser?,
    onLogout: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenPendingCleanup: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveRecord: (FinanceRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var showIncomeSourcesDialog by remember { mutableStateOf(false) }
    var showSalesDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var paymentSelectorMode by remember { mutableStateOf<EntryLauncherMode?>(null) }
    var activeDraft by remember { mutableStateOf<EntryDraft?>(null) }
    var reviewDraft by remember { mutableStateOf<EntryDraft?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    val welcomeDate = LocalDate.now().format(DashboardDateFormatter)

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            BronzeDark,
                            BronzeMid,
                            BronzeDark
                        )
                    )
                )
                .padding(innerPadding),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DashboardHeaderRow(
                    accountName = settings.businessName.ifBlank {
                        activeUser?.restaurantName?.ifBlank { "Nima's App" } ?: "Nima's App"
                    },
                    ownerName = activeUser?.ownerName.orEmpty(),
                    welcomeDate = welcomeDate,
                    onOpenSearch = { showSearchDialog = true },
                    onOpenSettings = onOpenSettings,
                    onLogout = onLogout
                )
            }
            item {
                DashboardHeroSection(
                    profit = summary.monthProfit.asCurrency(),
                    monthSales = summary.totalSales.asCurrency(),
                    monthExpenses = summary.totalExpenses.asCurrency(),
                    recordCount = summary.monthRecordCount.toString(),
                    onOpenRecords = onOpenRecords,
                    onOpenProfit = { showIncomeSourcesDialog = true }
                )
            }
            item {
                ActionTileRow(
                    leftTitle = "Sales Records",
                    leftBody = "View and manage all sales transactions.",
                    leftBadge = "SR",
                    leftClick = { showSalesDialog = true },
                    centerTitle = "Enter Expenses",
                    centerBody = "Quickly record and track expenses.",
                    centerBadge = "EX",
                    centerClick = onOpenExpenses,
                    rightTitle = "Pending Cleanup",
                    rightBody = "Review and clean up old records.",
                    rightBadge = "PC",
                    rightClick = onOpenPendingCleanup
                )
            }
            item {
                ActionTileRow(
                    leftTitle = "Payout",
                    leftBody = "Record money-out payouts to companies or people.",
                    leftBadge = "PO",
                    leftClick = { paymentSelectorMode = EntryLauncherMode.Payout },
                    centerTitle = "Reports",
                    centerBody = "View and export detailed reports.",
                    centerBadge = "RP",
                    centerClick = onOpenReports,
                    rightTitle = "Restaurant Settings",
                    rightBody = "Configure restaurant preferences.",
                    rightBadge = "ST",
                    rightClick = onOpenSettings,
                    showLogoutStrip = true,
                    onLogout = onLogout
                )
            }
        }
    }

    if (showIncomeSourcesDialog) {
        IncomeSourceDialog(
            cashNet = summary.remainingCash,
            cardNet = summary.remainingCard,
            totalProfit = summary.monthProfit,
            onDismiss = { showIncomeSourcesDialog = false }
        )
    }

    if (showSearchDialog) {
        DashboardSearchDialog(
            records = records,
            onDismiss = { showSearchDialog = false }
        )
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
            title = when (mode) {
                EntryLauncherMode.Expense -> "Enter Expenses"
                EntryLauncherMode.OtherIncome -> "Other Income"
                EntryLauncherMode.Payout -> "Payout"
                EntryLauncherMode.Sale -> "Sales"
            },
            onSelect = { method ->
                activeDraft = EntryDraft(
                    mode = mode,
                    paymentMethod = method,
                    title = when (mode) {
                        EntryLauncherMode.Expense -> "Expense Entry"
                        EntryLauncherMode.OtherIncome -> "Other Income Entry"
                        EntryLauncherMode.Sale -> "Sale Entry"
                        EntryLauncherMode.Payout -> "Payout"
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
                    reviewDraft = draft
                }
            },
            onDismiss = {
                activeDraft = null
                formError = null
            }
        )
    }

    reviewDraft?.let { draft ->
        EntryReviewDialog(
            draft = draft,
            onConfirmSave = {
                val record = draft.toFinanceRecord()
                onSaveRecord(record)
                reviewDraft = null
                activeDraft = null
                formError = null
            },
            onCancel = {
                reviewDraft = null
            }
        )
    }
}

@Composable
private fun DashboardHeaderRow(
    accountName: String,
    ownerName: String,
    welcomeDate: String,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BronzeMid),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BronzeBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = accountName.ifBlank { "Nima's App" },
                    color = BronzeGold,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                if (ownerName.isNotBlank()) {
                    Text(
                        text = ownerName,
                        color = Color(0xFFE7D0A5),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    text = welcomeDate,
                    color = Color(0xFFE7D0A5),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            HeaderIconButton("⌕", onClick = onOpenSearch)
            HeaderIconButton("⚙", onClick = onOpenSettings)
            TextButton(onClick = onLogout) {
                Text("Logout", color = BronzeGold, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HeaderIconButton(label: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .size(38.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = BronzeDark)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(text = label, color = BronzeGold, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DashboardHeroSection(
    profit: String,
    monthSales: String,
    monthExpenses: String,
    recordCount: String,
    onOpenRecords: () -> Unit,
    onOpenProfit: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(
            modifier = Modifier
                .weight(1f)
                .height(290.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = BronzeMid)
        ) {
            PremiumAssetImage(
                resId = R.drawable.dashboard_owner_nima,
                contentDescription = "Dashboard owner visual",
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, BronzeBorder, RoundedCornerShape(18.dp)),
                contentScale = ContentScale.Crop,
                cornerRadiusDp = 18
            )
        }

        Card(
            modifier = Modifier
                .weight(1.45f)
                .clickable(onClick = onOpenProfit),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = BronzeMid
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                BronzeLight,
                                BronzeMid,
                                BronzeDark
                            )
                        )
                    )
                    .fillMaxWidth()
                    .border(1.dp, BronzeBorder, RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        text = "This Month Profit",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color(0xFFFFE3B0),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = profit,
                        style = MaterialTheme.typography.displaySmall,
                        color = BronzeGold,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tap to view detailed breakdown",
                        color = Color(0xFFE2C89C)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryMiniCard(
                            title = "This Month Sales",
                            value = monthSales,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMiniCard(
                            title = "This Month Expenses",
                            value = monthExpenses,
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
            containerColor = Color(0xFF3A2217)
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .border(1.dp, Color(0xFF6B3F26), RoundedCornerShape(10.dp))
                .padding(8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = Color(0xFFE6CAA2))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = BronzeGold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ActionTileRow(
    leftTitle: String,
    leftBody: String,
    leftBadge: String,
    leftClick: () -> Unit,
    centerTitle: String,
    centerBody: String,
    centerBadge: String,
    centerClick: () -> Unit,
    rightTitle: String,
    rightBody: String,
    rightBadge: String,
    rightClick: () -> Unit,
    showLogoutStrip: Boolean = false,
    onLogout: () -> Unit = {}
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ActionTile(leftTitle, leftBody, leftBadge, Modifier.weight(1f), leftClick)
        ActionTile(centerTitle, centerBody, centerBadge, Modifier.weight(1f), centerClick)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionTile(rightTitle, rightBody, rightBadge, Modifier.fillMaxWidth(), rightClick)
            if (showLogoutStrip) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onLogout),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2217))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("Logout", color = Color(0xFFFF7A5C), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionTile(
    title: String,
    body: String,
    badge: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(132.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2217))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF5D351F))
            ) {
                Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    Text(text = badge, color = BronzeGold, fontWeight = FontWeight.ExtraBold)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color(0xFFFFE3B0),
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFE2C89C)
                )
            }
        }
    }
}

@Composable
private fun IncomeSourceDialog(
    cashNet: Double,
    cardNet: Double,
    totalProfit: Double,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = true)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = BronzeMid),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "This Month Net Profit",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BronzeGold,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    // Cash net = cashIncome - cashExpenses - cashPayouts
                    // Card net = cardIncome - cardExpenses - cardPayouts
                    "Remaining profit after expenses and payouts, split by payment type.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE7D0A5)
                )
                ProfitLine("Cash Remaining", cashNet.asCurrency())
                ProfitLine("Card Remaining", cardNet.asCurrency())
                ProfitLine("Total Net Profit", totalProfit.asCurrency())
                if (totalProfit <= 0.0 && cashNet <= 0.0 && cardNet <= 0.0) {
                    Text(
                        "No profit recorded for this month yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFE7D0A5)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Close", color = BronzeGold)
                }
            }
        }
    }
}

@Composable
private fun DashboardSearchDialog(
    records: List<FinanceRecord>,
    onDismiss: () -> Unit
) {
    var dayInput by remember { mutableStateOf("") }
    var monthInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var receiptStatusMessage by remember { mutableStateOf<String?>(null) }
    var filteredRecords by remember { mutableStateOf<List<FinanceRecord>>(emptyList()) }
    var viewingReceiptPath by remember { mutableStateOf<String?>(null) }

    if (viewingReceiptPath != null) {
        val path = viewingReceiptPath!!
        val bitmap = remember(path) { BitmapFactory.decodeFile(path) }
        var receiptFullScreen by remember { mutableStateOf(false) }

        if (receiptFullScreen) {
            // Full-screen view: tap anywhere or press back to exit
            Dialog(
                onDismissRequest = { receiptFullScreen = false },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = false
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .clickable { receiptFullScreen = false },
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            painter = BitmapPainter(bitmap.asImageBitmap()),
                            contentDescription = "Receipt full screen",
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Text(
                        text = "Tap to close",
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 28.dp)
                    )
                }
            }
            return
        }

        // Normal preview – tap image to go full-screen
        Dialog(onDismissRequest = { viewingReceiptPath = null }) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Receipt", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (bitmap != null) {
                        Image(
                            painter = BitmapPainter(bitmap.asImageBitmap()),
                            contentDescription = "Receipt image",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { receiptFullScreen = true },
                            contentScale = ContentScale.FillWidth
                        )
                        Text(
                            text = "Tap image to view full screen",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("Could not load receipt image.", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { viewingReceiptPath = null }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close")
                    }
                }
            }
        }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Search Records") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Search by day (YYYY.MM.DD) or month (YYYY.MM).")
                OutlinedTextField(
                    value = dayInput,
                    onValueChange = {
                        dayInput = it
                        errorText = null
                        receiptStatusMessage = null
                    },
                    label = { Text("Day  e.g. 2026.04.16") },
                    placeholder = { Text("YYYY.MM.DD") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = monthInput,
                    onValueChange = {
                        monthInput = it
                        errorText = null
                        receiptStatusMessage = null
                    },
                    label = { Text("Month  e.g. 2026.04") },
                    placeholder = { Text("YYYY.MM") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val trimmedDay = dayInput.trim()
                        val trimmedMonth = monthInput.trim()
                        val relevantRecords = records.filter {
                            it.kind == RecordKind.Sale || it.kind == RecordKind.OtherIncome || it.kind == RecordKind.Expense
                        }

                        filteredRecords = when {
                            trimmedDay.isNotBlank() -> {
                                // Accept YYYY.MM.DD (dots) or legacy YYYY-MM-DD (dashes)
                                val normalised = trimmedDay.replace('.', '-')
                                val targetDate = runCatching { LocalDate.parse(normalised) }.getOrNull()
                                if (targetDate == null) {
                                    errorText = "Invalid day. Use format YYYY.MM.DD"
                                    emptyList()
                                } else {
                                    relevantRecords.filter { it.createdAt.toLocalDate() == targetDate }
                                }
                            }
                            trimmedMonth.isNotBlank() -> {
                                // Accept YYYY.MM (dots) or legacy YYYY-MM (dashes)
                                val normalised = trimmedMonth.replace('.', '-')
                                val targetMonth = runCatching { java.time.YearMonth.parse(normalised) }.getOrNull()
                                if (targetMonth == null) {
                                    errorText = "Invalid month. Use format YYYY.MM"
                                    emptyList()
                                } else {
                                    relevantRecords.filter { java.time.YearMonth.from(it.createdAt) == targetMonth }
                                }
                            }
                            else -> {
                                errorText = "Enter a day or month to search."
                                emptyList()
                            }
                        }
                        if (filteredRecords.isNotEmpty()) {
                            receiptStatusMessage = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Search")
                }

                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }

                receiptStatusMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                if (filteredRecords.isNotEmpty()) {
                    val expenseResults = filteredRecords.filter { it.kind == RecordKind.Expense }
                    val incomeResults = filteredRecords.filter { it.kind != RecordKind.Expense }

                    LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (expenseResults.isNotEmpty()) {
                            item {
                                Text(
                                    "Expenses",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            items(expenseResults.size) { index ->
                                val record = expenseResults[index]
                                val receiptPath = record.receiptPhotoPath?.trim()?.takeIf { it.isNotEmpty() }
                                val hasLinkedReceipt = receiptPath != null
                                val hasOpenableReceipt = receiptPath != null && File(receiptPath).exists()
                                SearchResultRow(
                                    record = record,
                                    hasReceipt = hasOpenableReceipt,
                                    receiptLabel = when {
                                        hasOpenableReceipt -> "View Receipt"
                                        hasLinkedReceipt -> "Receipt Missing"
                                        else -> "No Receipt"
                                    },
                                    onViewReceipt = if (hasOpenableReceipt) {
                                        { viewingReceiptPath = receiptPath }
                                    } else {
                                        {
                                            receiptStatusMessage = if (hasLinkedReceipt) {
                                                "Receipt is linked but missing on this device."
                                            } else {
                                                "No receipt attached"
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        if (incomeResults.isNotEmpty()) {
                            item {
                                Text(
                                    "Income",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(incomeResults.size) { index ->
                                val record = incomeResults[index]
                                val receiptPath = record.receiptPhotoPath?.trim()?.takeIf { it.isNotEmpty() }
                                val hasLinkedReceipt = receiptPath != null
                                val hasOpenableReceipt = receiptPath != null && File(receiptPath).exists()
                                SearchResultRow(
                                    record = record,
                                    hasReceipt = hasOpenableReceipt,
                                    receiptLabel = when {
                                        hasOpenableReceipt -> "View Receipt"
                                        hasLinkedReceipt -> "Receipt Missing"
                                        else -> "No Receipt"
                                    },
                                    onViewReceipt = if (hasOpenableReceipt) {
                                        { viewingReceiptPath = receiptPath }
                                    } else {
                                        {
                                            receiptStatusMessage = if (hasLinkedReceipt) {
                                                "Receipt is linked but missing on this device."
                                            } else {
                                                "No receipt attached"
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun SearchResultRow(
    record: FinanceRecord,
    hasReceipt: Boolean,
    receiptLabel: String,
    onViewReceipt: (() -> Unit)?
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    record.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${record.createdAt.toLocalDate()}  •  ${record.paymentMethod?.name ?: ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                record.amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 6.dp)
            )
            Button(
                onClick = { onViewReceipt?.invoke() },
                modifier = Modifier.height(42.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasReceipt) BronzeGold else ReceiptInactive,
                    contentColor = if (hasReceipt) BronzeDark else Color.White
                )
            ) {
                if (hasReceipt) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                }
                Text(
                    text = receiptLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EntryReviewDialog(
    draft: EntryDraft,
    onConfirmSave: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Review Entry", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Type: ${draft.reviewTypeLabel()}")
                Text("Category: ${draft.reviewCategoryLabel()}")
                Text("Amount: ${draft.amount.trim().ifBlank { "-" }}")
                Text("Note/Details: ${draft.reviewDetailsLabel()}")
                Text("Date: ${draft.createdAt.format(EntryTimeFormatter)}")
                Text("Receipt Attached: No")
            }
        },
        confirmButton = {
            Button(onClick = onConfirmSave) {
                Text("Confirm Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel")
            }
        }
    )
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
                        EntryLauncherMode.Payout -> "Payout Entry Form"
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
                    label = { Text(if (draft.mode == EntryLauncherMode.Payout) "Name" else "Title or Note") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (draft.mode != EntryLauncherMode.Payout) {
                    OutlinedTextField(
                        value = draft.category,
                        onValueChange = { onDraftChange(draft.copy(category = it)) },
                        label = { Text("Category") },
                        modifier = Modifier.fillMaxWidth()
                    )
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
