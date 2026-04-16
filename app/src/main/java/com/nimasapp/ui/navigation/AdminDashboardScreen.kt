package com.nimasapp.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nimasapp.R
import com.nimasapp.ui.components.PremiumAssetImage
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val AdminBronzeDark = Color(0xFF2B1810)
private val AdminBronzeMid = Color(0xFF4A2A1B)
private val AdminBronzeGold = Color(0xFFF0C06A)
private val AdminBronzeBorder = Color(0xFF9A6230)
private val AdminCardBg = Color(0xFF3A2217)
private val AdminSubText = Color(0xFFBBA880)
private val AdminLogoutRed = Color(0xFFE07070)

private val AdminDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")
private val AdminMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")

private enum class UserSelectionMode {
    Manage,
    ResetPin
}

private enum class AdminSecurityMode {
    Overview,
    ResetPin,
    ResetPassword
}

private fun settingsSlotForManagedUserId(userId: Long): Int {
    val mixed = (userId xor (userId ushr 32)).toInt() and Int.MAX_VALUE
    return mixed.coerceAtLeast(1)
}

private fun AdminManagedUser.isHiddenAdminAccount(adminPin: String): Boolean {
    val restaurantKey = restaurantName.trim().lowercase()
    val ownerKey = ownerName.trim().lowercase()
    val adminRestaurantNames = setOf("admin", "owner", "admin account", "owner account", "nima's app", "nimas app")
    val adminOwnerNames = setOf("admin", "owner", "nima", "nima admin")

    return pin == adminPin || restaurantKey in adminRestaurantNames || ownerKey in adminOwnerNames
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    summary: FinanceSummary,
    totalRecords: Int,
    records: List<FinanceRecord>,
    onOpenReports: () -> Unit,
    onOpenCleanup: () -> Unit,
    onOpenSettings: () -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onResetMonth: (Int, YearMonth) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val users = remember { mutableStateListOf<AdminManagedUser>() }
    val adminPin = remember { loadAdminMainPin(context) }
    var didLoadUsers by remember { mutableStateOf(false) }

    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var userSelectionMode by remember { mutableStateOf(UserSelectionMode.Manage) }
    var showUserSelectionDialog by remember { mutableStateOf(false) }
    var selectedUserId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteUserId by remember { mutableStateOf<Long?>(null) }
    var showDeleteInputUserDialog by remember { mutableStateOf(false) }
    var deleteInputUserId by remember { mutableStateOf<Long?>(null) }
    var deleteInputDateText by remember { mutableStateOf("") }
    var deleteInputDateError by remember { mutableStateOf<String?>(null) }
    var pendingDeleteRecordId by remember { mutableStateOf<Long?>(null) }
    var showResetMonthUserDialog by remember { mutableStateOf(false) }
    var resetMonthUserId by remember { mutableStateOf<Long?>(null) }
    var resetMonthMonthInput by remember { mutableStateOf("") }
    var resetMonthYearInput by remember { mutableStateOf("") }
    var resetMonthError by remember { mutableStateOf<String?>(null) }
    var pendingResetMonth by remember { mutableStateOf<YearMonth?>(null) }
    var showFinalResetMonthConfirmation by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }

    // ---- Kiosk state ----
    var kioskEnabled by remember { mutableStateOf(KioskManager.isEnabled(context)) }
    var showKioskDialog by remember { mutableStateOf(false) }
    var showKioskExitDialog by remember { mutableStateOf(false) }
    var kioskExitPinInput by remember { mutableStateOf("") }
    var kioskExitPasswordInput by remember { mutableStateOf("") }
    var kioskExitError by remember { mutableStateOf<String?>(null) }

    // ---- Backup state ----
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupInProgress by remember { mutableStateOf(false) }

    // ---- Backup Reminder state ----
    var showReminderSettingsDialog by remember { mutableStateOf(false) }
    var showBackupReminderPrompt by remember { mutableStateOf(false) }
    var selectedReminderFrequency by remember { mutableStateOf(BackupReminderManager.getFrequency(context)) }

    LaunchedEffect(Unit) {
        if (BackupReminderManager.shouldShowReminder(context)) {
            showBackupReminderPrompt = true
        }
    }
    val dateString = LocalDate.now().format(AdminDateFormatter)
    val visibleUsers = users.filterNot { it.isHiddenAdminAccount(adminPin) }

    LaunchedEffect(Unit) {
        if (!didLoadUsers) {
            val loadedUsers = loadAdminManagedUsers(context)
            if (loadedUsers.isNotEmpty()) {
                users.addAll(loadedUsers)
            }
            didLoadUsers = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AdminBronzeDark, AdminBronzeMid)))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AdminHeaderBar(onOpenSettings = onOpenSettings, onLogout = onLogout)

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AdminLeftPanel(
                    usersCount = visibleUsers.size,
                    totalRecords = totalRecords,
                    modifier = Modifier
                        .weight(0.30f)
                        .fillMaxHeight()
                )
                AdminRightContent(
                    usersCount = visibleUsers.size,
                    summary = summary,
                    totalRecords = totalRecords,
                    dateString = dateString,
                    onOpenReports = onOpenReports,
                    onOpenCleanup = onOpenCleanup,
                    onOpenDeleteInput = { showDeleteInputUserDialog = true },
                    onOpenResetMonth = { showResetMonthUserDialog = true },
                    onManageAccounts = {
                        userSelectionMode = UserSelectionMode.Manage
                        showUserSelectionDialog = true
                    },
                    onCreateUser = { showCreateUserDialog = true },
                    onResetUserPin = {
                        userSelectionMode = UserSelectionMode.ResetPin
                        showUserSelectionDialog = true
                    },
                    onOpenSecurity = { showSecurityDialog = true },
                    kioskEnabled = kioskEnabled,
                    onOpenKiosk = { showKioskDialog = true },
                    onOpenBackup = { showBackupDialog = true },
                    onOpenReminderSettings = { showReminderSettingsDialog = true },
                    modifier = Modifier
                        .weight(0.70f)
                        .fillMaxHeight()
                )
            }
        }
    }

    if (showCreateUserDialog) {
        CreateUserDialog(
            existingPins = users.map { it.pin }.toSet(),
            onDismiss = { showCreateUserDialog = false },
            onSave = { createdUser ->
                users.add(createdUser)
                saveAdminManagedUsers(context, users)
                showCreateUserDialog = false
                infoDialog = "User Created" to "${createdUser.displayName} was added to local account list."
            }
        )
    }

    if (showUserSelectionDialog) {
        UserSelectionDialog(
            users = visibleUsers,
            mode = userSelectionMode,
            onDismiss = { showUserSelectionDialog = false },
            onSelectUser = { user ->
                selectedUserId = user.id
                showUserSelectionDialog = false
            }
        )
    }

    selectedUserId?.let { userId ->
        val activeUser = visibleUsers.firstOrNull { it.id == userId }
        if (activeUser != null) {
            UserDetailDialog(
                user = activeUser,
                mode = userSelectionMode,
                onDismiss = { selectedUserId = null },
                onDeleteUser = if (userSelectionMode == UserSelectionMode.Manage) {
                    { pendingDeleteUserId = userId }
                } else {
                    null
                },
                onSavePin = { updatedPin ->
                    if (users.any { it.id != userId && it.pin == updatedPin }) {
                        infoDialog = "PIN In Use" to "This PIN already belongs to another account. Choose a unique PIN."
                    } else {
                        val index = users.indexOfFirst { it.id == userId }
                        if (index >= 0) {
                            users[index] = users[index].copy(pin = updatedPin)
                            saveAdminManagedUsers(context, users)
                        }
                        selectedUserId = null
                        infoDialog = "PIN Updated" to "${activeUser.restaurantName} PIN was updated successfully."
                    }
                }
            )
        }
    }

    pendingDeleteUserId?.let { userId ->
        val targetUser = visibleUsers.firstOrNull { it.id == userId }
        if (targetUser != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteUserId = null },
                containerColor = AdminBronzeMid,
                titleContentColor = AdminBronzeGold,
                textContentColor = AdminSubText,
                title = { Text("Delete Account", fontWeight = FontWeight.Bold) },
                text = { Text("Delete this restaurant account?") },
                confirmButton = {
                    Button(
                        onClick = {
                            users.removeAll { it.id == userId }
                            saveAdminManagedUsers(context, users)
                            pendingDeleteUserId = null
                            selectedUserId = null
                            infoDialog = "Account Deleted" to "${targetUser.restaurantName} was removed from the active user list."
                        }
                    ) {
                        Text("Confirm")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteUserId = null }) {
                        Text("Cancel", color = AdminBronzeGold)
                    }
                }
            )
        } else {
            pendingDeleteUserId = null
        }
    }

    if (showDeleteInputUserDialog) {
        DeleteInputRestaurantDialog(
            users = visibleUsers,
            onDismiss = { showDeleteInputUserDialog = false },
            onSelectUser = { user ->
                deleteInputUserId = user.id
                deleteInputDateText = ""
                deleteInputDateError = null
                showDeleteInputUserDialog = false
            }
        )
    }

    deleteInputUserId?.let { userId ->
        val targetUser = visibleUsers.firstOrNull { it.id == userId }
        if (targetUser != null) {
            val targetDate = runCatching { LocalDate.parse(deleteInputDateText.trim()) }.getOrNull()
            val userSlot = settingsSlotForManagedUserId(targetUser.id)
            val matchingRecords = if (targetDate != null) {
                records.filter { it.userId == userSlot && it.createdAt.toLocalDate() == targetDate }
            } else {
                emptyList()
            }

            if (targetDate == null) {
                DeleteInputDateDialog(
                    user = targetUser,
                    dateText = deleteInputDateText,
                    errorText = deleteInputDateError,
                    onDateChange = {
                        deleteInputDateText = it
                        deleteInputDateError = null
                    },
                    onDismiss = {
                        deleteInputUserId = null
                        deleteInputDateText = ""
                        deleteInputDateError = null
                    },
                    onContinue = {
                        if (runCatching { LocalDate.parse(deleteInputDateText.trim()) }.getOrNull() == null) {
                            deleteInputDateError = "Enter a valid date like 2026-04-15."
                        }
                    }
                )
            } else {
                DeleteInputRecordsDialog(
                    user = targetUser,
                    targetDate = targetDate,
                    records = matchingRecords,
                    onDismiss = {
                        deleteInputUserId = null
                        deleteInputDateText = ""
                        deleteInputDateError = null
                    },
                    onChangeDate = {
                        deleteInputDateText = ""
                        deleteInputDateError = null
                    },
                    onDeleteRecord = { record ->
                        pendingDeleteRecordId = record.id
                    }
                )
            }
        } else {
            deleteInputUserId = null
            deleteInputDateText = ""
            deleteInputDateError = null
        }
    }

    if (showResetMonthUserDialog) {
        ResetMonthRestaurantDialog(
            users = visibleUsers,
            onDismiss = { showResetMonthUserDialog = false },
            onSelectUser = { user ->
                resetMonthUserId = user.id
                resetMonthMonthInput = ""
                resetMonthYearInput = ""
                resetMonthError = null
                pendingResetMonth = null
                showFinalResetMonthConfirmation = false
                showResetMonthUserDialog = false
            }
        )
    }

    resetMonthUserId?.let { userId ->
        val targetUser = visibleUsers.firstOrNull { it.id == userId }
        if (targetUser != null) {
            if (pendingResetMonth == null) {
                ResetMonthSelectionDialog(
                    user = targetUser,
                    monthInput = resetMonthMonthInput,
                    yearInput = resetMonthYearInput,
                    errorText = resetMonthError,
                    onMonthChange = {
                        resetMonthMonthInput = it.filter { ch -> ch.isDigit() }.take(2)
                        resetMonthError = null
                    },
                    onYearChange = {
                        resetMonthYearInput = it.filter { ch -> ch.isDigit() }.take(4)
                        resetMonthError = null
                    },
                    onDismiss = {
                        resetMonthUserId = null
                        resetMonthMonthInput = ""
                        resetMonthYearInput = ""
                        resetMonthError = null
                    },
                    onContinue = {
                        val month = resetMonthMonthInput.toIntOrNull()
                        val year = resetMonthYearInput.toIntOrNull()
                        when {
                            month == null || month !in 1..12 -> resetMonthError = "Enter a valid month from 1 to 12."
                            year == null || year < 2000 -> resetMonthError = "Enter a valid year like 2026."
                            else -> pendingResetMonth = YearMonth.of(year, month)
                        }
                    }
                )
            } else {
                val targetMonth = pendingResetMonth!!
                ResetMonthConfirmationDialog(
                    user = targetUser,
                    month = targetMonth,
                    onDismiss = {
                        pendingResetMonth = null
                        resetMonthUserId = null
                        resetMonthMonthInput = ""
                        resetMonthYearInput = ""
                        resetMonthError = null
                        showFinalResetMonthConfirmation = false
                    },
                    onBack = {
                        pendingResetMonth = null
                        showFinalResetMonthConfirmation = false
                    },
                    onContinue = { showFinalResetMonthConfirmation = true },
                    showFinalConfirmation = showFinalResetMonthConfirmation,
                    onFinalConfirm = {
                        val userSlot = settingsSlotForManagedUserId(targetUser.id)
                        onResetMonth(userSlot, targetMonth)
                        infoDialog = "Month Reset" to "All records for ${targetMonth.format(AdminMonthFormatter)} were reset for ${targetUser.restaurantName}."
                        pendingResetMonth = null
                        resetMonthUserId = null
                        resetMonthMonthInput = ""
                        resetMonthYearInput = ""
                        resetMonthError = null
                        showFinalResetMonthConfirmation = false
                    }
                )
            }
        } else {
            resetMonthUserId = null
            pendingResetMonth = null
            showFinalResetMonthConfirmation = false
        }
    }

    pendingDeleteRecordId?.let { recordId ->
        val record = records.firstOrNull { it.id == recordId }
        if (record != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteRecordId = null },
                containerColor = AdminBronzeMid,
                titleContentColor = AdminBronzeGold,
                textContentColor = AdminSubText,
                title = { Text("Delete Input", fontWeight = FontWeight.Bold) },
                text = { Text("Delete this saved entry only?") },
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteRecord(recordId)
                            pendingDeleteRecordId = null
                            infoDialog = "Entry Deleted" to "The selected financial entry was deleted and totals were recalculated from current records."
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteRecordId = null }) {
                        Text("Cancel", color = AdminBronzeGold)
                    }
                }
            )
        } else {
            pendingDeleteRecordId = null
        }
    }

    if (showSecurityDialog) {
        SecuritySettingsDialog(
            onDismiss = { showSecurityDialog = false },
            onSavePin = { newPin ->
                saveAdminMainPin(context, newPin)
                showSecurityDialog = false
                infoDialog = "Security Saved" to "Admin PIN was updated successfully."
            },
            onSavePassword = { newPassword ->
                saveAdminPassword(context, newPassword)
                showSecurityDialog = false
                infoDialog = "Security Saved" to "Admin password was updated successfully."
            }
        )
    }

    infoDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            containerColor = AdminBronzeMid,
            titleContentColor = AdminBronzeGold,
            textContentColor = AdminSubText,
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = { Text(body) },
            confirmButton = {
                TextButton(onClick = { infoDialog = null }) {
                    Text("Close", color = AdminBronzeGold)
                }
            }
        )
    }

    // ---- Kiosk dialog ----
    if (showKioskDialog) {
        KioskControlDialog(
            kioskEnabled = kioskEnabled,
            onDismiss = { showKioskDialog = false },
            onEnable = {
                KioskManager.setEnabled(context, true)
                kioskEnabled = true
                showKioskDialog = false
                infoDialog = "Kiosk Mode On" to "Kiosk mode is now active. The app will stay full-screen and block the back button. Only admin can exit."
            },
            onRequestExit = {
                showKioskDialog = false
                kioskExitPinInput = ""
                kioskExitPasswordInput = ""
                kioskExitError = null
                showKioskExitDialog = true
            }
        )
    }

    if (showKioskExitDialog) {
        KioskExitDialog(
            pinInput = kioskExitPinInput,
            passwordInput = kioskExitPasswordInput,
            errorText = kioskExitError,
            hasPassword = hasAdminPassword(context),
            onPinChange = { kioskExitPinInput = it.filter { ch -> ch.isDigit() }.take(5); kioskExitError = null },
            onPasswordChange = { kioskExitPasswordInput = it.take(32); kioskExitError = null },
            onDismiss = { showKioskExitDialog = false },
            onConfirm = {
                val correctPin = loadAdminMainPin(context)
                val correctPassword = loadAdminPassword(context)
                val pinOk = kioskExitPinInput == correctPin
                val passOk = correctPassword.isBlank() || kioskExitPasswordInput == correctPassword
                when {
                    !pinOk -> kioskExitError = "Incorrect admin PIN."
                    !passOk -> kioskExitError = "Incorrect admin password."
                    else -> {
                        KioskManager.setEnabled(context, false)
                        kioskEnabled = false
                        showKioskExitDialog = false
                        infoDialog = "Kiosk Mode Off" to "Kiosk mode has been disabled."
                    }
                }
            }
        )
    }

    // ---- Backup dialog ----
    if (showBackupDialog) {
        BackupDialog(
            inProgress = backupInProgress,
            onDismiss = { showBackupDialog = false },
            onBackupNow = {
                backupInProgress = true
                coroutineScope.launch {
                    val file = withContext(Dispatchers.IO) { exportBackupToFile(context, records) }
                    backupInProgress = false
                    showBackupDialog = false
                    shareBackupFile(context, file)
                    BackupReminderManager.markReminded(context)
                }
            }
        )
    }

    // ---- Backup reminder prompt ----
    if (showBackupReminderPrompt) {
        BackupReminderPromptDialog(
            onBackupNow = {
                showBackupReminderPrompt = false
                BackupReminderManager.markReminded(context)
                showBackupDialog = true
            },
            onLater = {
                showBackupReminderPrompt = false
            },
            onRemindNextTime = {
                showBackupReminderPrompt = false
                BackupReminderManager.markReminded(context)
            }
        )
    }

    // ---- Reminder settings ----
    if (showReminderSettingsDialog) {
        BackupReminderSettingsDialog(
            currentFrequency = selectedReminderFrequency,
            onDismiss = { showReminderSettingsDialog = false },
            onSave = { freq ->
                selectedReminderFrequency = freq
                BackupReminderManager.setFrequency(context, freq)
                showReminderSettingsDialog = false
                infoDialog = "Reminder Set" to "Backup reminder frequency set to: ${freq.label}."
            }
        )
    }
}

@Composable
private fun AdminHeaderBar(onOpenSettings: () -> Unit, onLogout: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A0E08), AdminBronzeDark)))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(Color.Transparent, AdminBronzeBorder, Color.Transparent)),
                shape = RoundedCornerShape(0.dp)
            )
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Welcome, Nima!",
            color = AdminBronzeGold,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterStart)
        )

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = AdminBronzeGold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, AdminBronzeBorder, RoundedCornerShape(22.dp))
                    .background(Color(0x33F0C06A))
                    .clickable(onClick = onLogout)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Logout", color = AdminBronzeGold, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Icon(
                    imageVector = Icons.Filled.PowerSettingsNew,
                    contentDescription = null,
                    tint = AdminLogoutRed,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AdminLeftPanel(usersCount: Int, totalRecords: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .border(1.5.dp, AdminBronzeBorder, RoundedCornerShape(18.dp))
        ) {
            PremiumAssetImage(
                resId = R.drawable.admin_user_card,
                contentDescription = "Admin portrait",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                cornerRadiusDp = 18
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC2B1810))
                    .border(1.dp, AdminBronzeGold, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = AdminBronzeGold,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AdminStatChip(value = usersCount.toString(), label = "Total\nAccounts", modifier = Modifier.weight(1f))
            AdminStatChip(value = usersCount.toString(), label = "Active Users\nThis Month", modifier = Modifier.weight(1f))
            AdminStatChip(value = totalRecords.toString(), label = "Total\nRecords", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun AdminStatChip(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = AdminCardBg),
        border = BorderStroke(1.dp, AdminBronzeBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(value, color = AdminBronzeGold, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(label, color = AdminSubText, fontSize = 9.sp, textAlign = TextAlign.Center, lineHeight = 12.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminRightContent(
    usersCount: Int,
    summary: FinanceSummary,
    totalRecords: Int,
    dateString: String,
    onOpenReports: () -> Unit,
    onOpenCleanup: () -> Unit,
    onOpenDeleteInput: () -> Unit,
    onOpenResetMonth: () -> Unit,
    onManageAccounts: () -> Unit,
    onCreateUser: () -> Unit,
    onResetUserPin: () -> Unit,
    onOpenSecurity: () -> Unit,
    kioskEnabled: Boolean,
    onOpenKiosk: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenReminderSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = dateString,
            color = AdminSubText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminMetricCardSmall("Users", usersCount.toString(), Modifier.weight(1f))
            AdminMetricCardSmall("Today Sales", summary.todaySales.asCurrency(), Modifier.weight(1f))
            AdminMetricCardSmall("Today Expense", summary.todayExpenses.asCurrency(), Modifier.weight(1f))
            AdminMetricCardSmall("Records", totalRecords.toString(), Modifier.weight(1f))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminActionTile(
                title = "Manage Accounts",
                body = "View account list, open user profiles, and edit user PINs.",
                icon = Icons.Filled.Group,
                onClick = onManageAccounts,
                modifier = Modifier.weight(1f)
            )
            AdminActionTile(
                title = "Create New User",
                body = "Add local restaurant accounts with restaurant name, owner name, and PIN.",
                icon = Icons.Filled.PersonAdd,
                onClick = onCreateUser,
                modifier = Modifier.weight(1f)
            )
            AdminActionTile(
                title = "Reset User PIN",
                body = "Select a user and update the PIN from detail view.",
                icon = Icons.Filled.LockReset,
                onClick = onResetUserPin,
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminActionTile(
                title = "Storage & Cleanup",
                body = "Open cleanup actions for archived exports and local temporary files.",
                icon = Icons.Filled.CleaningServices,
                onClick = onOpenCleanup,
                modifier = Modifier.weight(1f)
            )
            AdminActionTile(
                title = "Reports & Finance",
                body = "Open analytics, monthly summary, and export tools.",
                icon = Icons.Filled.Assessment,
                onClick = onOpenReports,
                modifier = Modifier.weight(1f)
            )
            AdminActionTile(
                title = "Security",
                body = "Manage admin PIN settings and security foundation options.",
                icon = Icons.Filled.Lock,
                onClick = onOpenSecurity,
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminActionTile(
                title = "Delete Input",
                body = "Select a restaurant, pick a date, and remove one wrong saved financial entry.",
                icon = Icons.Filled.Delete,
                onClick = onOpenDeleteInput,
                modifier = Modifier.weight(1f)
            )
            AdminActionTile(
                title = "Reset Month",
                body = "Reset all records for one selected restaurant for one selected month and year only.",
                icon = Icons.Filled.PowerSettingsNew,
                onClick = onOpenResetMonth,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.weight(1f))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminActionTile(
                title = if (kioskEnabled) "Kiosk Mode (ON)" else "Kiosk Mode (OFF)",
                body = if (kioskEnabled) "Tablet is locked as kiosk. Tap to open kiosk controls and exit with admin credentials." else "Lock the tablet as a dedicated device. Only admin can exit.",
                icon = Icons.Filled.TabletAndroid,
                onClick = onOpenKiosk,
                modifier = Modifier.weight(1f)
            )
            AdminActionTile(
                title = "Create Backup",
                body = "Export all financial records to a JSON backup file. Save to Drive, Dropbox, or local storage.",
                icon = Icons.Filled.Backup,
                onClick = onOpenBackup,
                modifier = Modifier.weight(1f)
            )
            AdminActionTile(
                title = "Backup Reminder",
                body = "Set how often the app reminds you to create a backup. Weekly, biweekly, or monthly.",
                icon = Icons.Filled.NotificationsActive,
                onClick = onOpenReminderSettings,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ResetMonthRestaurantDialog(
    users: List<AdminManagedUser>,
    onDismiss: () -> Unit,
    onSelectUser: (AdminManagedUser) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Reset Month", fontWeight = FontWeight.Bold) },
        text = {
            if (users.isEmpty()) {
                Text("No restaurant accounts are available.")
            } else {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(users, key = { it.id }) { user ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectUser(user) },
                            colors = CardDefaults.cardColors(containerColor = AdminCardBg),
                            border = BorderStroke(1.dp, AdminBronzeBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(user.restaurantName, color = AdminBronzeGold, fontWeight = FontWeight.Bold)
                                Text(if (user.ownerName.isBlank()) "No username available" else "User: ${user.ownerName}", color = AdminSubText, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = AdminBronzeGold) }
        }
    )
}

@Composable
private fun ResetMonthSelectionDialog(
    user: AdminManagedUser,
    monthInput: String,
    yearInput: String,
    errorText: String?,
    onMonthChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onContinue: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Reset Month", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Restaurant: ${user.restaurantName}")
                Text(if (user.ownerName.isBlank()) "User: Not set" else "User: ${user.ownerName}")
                OutlinedTextField(
                    value = monthInput,
                    onValueChange = onMonthChange,
                    label = { Text("Month (1-12)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = yearInput,
                    onValueChange = onYearChange,
                    label = { Text("Year") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                errorText?.let { Text(it, color = AdminLogoutRed, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(onClick = onContinue) { Text("Continue") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AdminBronzeGold) }
        }
    )
}

@Composable
private fun ResetMonthConfirmationDialog(
    user: AdminManagedUser,
    month: YearMonth,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    showFinalConfirmation: Boolean,
    onFinalConfirm: () -> Unit
) {
    if (showFinalConfirmation) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = AdminBronzeMid,
            titleContentColor = AdminBronzeGold,
            textContentColor = AdminSubText,
            title = { Text("Final Warning", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will permanently remove all financial records for ${month.format(AdminMonthFormatter)} for ${user.restaurantName} only. This cannot be undone.")
            },
            confirmButton = {
                Button(onClick = onFinalConfirm) { Text("Confirm Reset") }
            },
            dismissButton = {
                TextButton(onClick = onBack) { Text("Back", color = AdminBronzeGold) }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = AdminBronzeMid,
            titleContentColor = AdminBronzeGold,
            textContentColor = AdminSubText,
            title = { Text("Reset Month", fontWeight = FontWeight.Bold) },
            text = {
                Text("Reset all records for ${month.format(AdminMonthFormatter)} for this restaurant?")
            },
            confirmButton = {
                Button(onClick = onContinue) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = onBack) { Text("Back", color = AdminBronzeGold) }
            }
        )
    }
}

@Composable
private fun DeleteInputRestaurantDialog(
    users: List<AdminManagedUser>,
    onDismiss: () -> Unit,
    onSelectUser: (AdminManagedUser) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Delete Input", fontWeight = FontWeight.Bold) },
        text = {
            if (users.isEmpty()) {
                Text("No restaurant accounts are available.")
            } else {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(users, key = { it.id }) { user ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectUser(user) },
                            colors = CardDefaults.cardColors(containerColor = AdminCardBg),
                            border = BorderStroke(1.dp, AdminBronzeBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(user.restaurantName, color = AdminBronzeGold, fontWeight = FontWeight.Bold)
                                Text(if (user.ownerName.isBlank()) "No username available" else "User: ${user.ownerName}", color = AdminSubText, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = AdminBronzeGold) }
        }
    )
}

@Composable
private fun DeleteInputDateDialog(
    user: AdminManagedUser,
    dateText: String,
    errorText: String?,
    onDateChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onContinue: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Delete Input", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Restaurant: ${user.restaurantName}")
                Text(if (user.ownerName.isBlank()) "User: Not set" else "User: ${user.ownerName}")
                OutlinedTextField(
                    value = dateText,
                    onValueChange = onDateChange,
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true
                )
                errorText?.let { Text(it, color = AdminLogoutRed, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(onClick = onContinue) { Text("Continue") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AdminBronzeGold) }
        }
    )
}

@Composable
private fun DeleteInputRecordsDialog(
    user: AdminManagedUser,
    targetDate: LocalDate,
    records: List<FinanceRecord>,
    onDismiss: () -> Unit,
    onChangeDate: () -> Unit,
    onDeleteRecord: (FinanceRecord) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Delete Input", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Restaurant: ${user.restaurantName}")
                Text("Date: $targetDate")
                if (records.isEmpty()) {
                    Text("No saved entries were found for this restaurant on that date.")
                } else {
                    LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(records, key = { it.id }) { record ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AdminCardBg),
                                border = BorderStroke(1.dp, AdminBronzeBorder),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "${record.kind.name} • ${record.amount}",
                                        color = AdminBronzeGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Title: ${record.title}", color = AdminSubText, fontSize = 12.sp)
                                    Text("Category: ${record.category}", color = AdminSubText, fontSize = 12.sp)
                                    Text(
                                        "Payment: ${record.paymentMethod?.name ?: "Cash"} • Time: ${record.createdAt.toLocalTime()}",
                                        color = AdminSubText,
                                        fontSize = 12.sp
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        Button(onClick = { onDeleteRecord(record) }) {
                                            Text("Delete")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onChangeDate) { Text("Change Date", color = AdminBronzeGold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = AdminBronzeGold) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminActionTile(
    title: String,
    body: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AdminCardBg),
        border = BorderStroke(1.dp, AdminBronzeBorder),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = AdminBronzeGold, modifier = Modifier.size(20.dp))
                Text(title, color = AdminBronzeGold, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp)
            }
            Text(body, color = AdminSubText, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun AdminMetricCardSmall(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = AdminCardBg),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AdminBronzeBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(title, color = AdminSubText, fontSize = 11.sp)
            Text(value, color = AdminBronzeGold, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CreateUserDialog(
    existingPins: Set<String>,
    onDismiss: () -> Unit,
    onSave: (AdminManagedUser) -> Unit
) {
    var restaurantName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Create New User", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = restaurantName, onValueChange = { restaurantName = it }, label = { Text("Restaurant Name") }, singleLine = true)
                OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Restaurant Owner Name") }, singleLine = true)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Login PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Confirm Login PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                formError?.let { Text(it, color = AdminLogoutRed, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeRestaurantName = restaurantName.trim()
                    val safeOwnerName = ownerName.trim()
                    when {
                        safeRestaurantName.isBlank() -> formError = "Restaurant name is required."
                        safeOwnerName.isBlank() -> formError = "Restaurant owner name is required."
                        pin.length < 4 -> formError = "PIN must be at least 4 digits."
                        existingPins.contains(pin) -> formError = "PIN is already used by another account."
                        pin != confirmPin -> formError = "PIN and confirm PIN must match."
                        else -> onSave(
                            AdminManagedUser(
                                id = System.currentTimeMillis(),
                                restaurantName = safeRestaurantName,
                                ownerName = safeOwnerName,
                                pin = pin
                            )
                        )
                    }
                }
            ) {
                Text("Save User")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AdminBronzeGold)
            }
        }
    )
}

@Composable
private fun UserSelectionDialog(
    users: List<AdminManagedUser>,
    mode: UserSelectionMode,
    onDismiss: () -> Unit,
    onSelectUser: (AdminManagedUser) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = {
            Text(
                text = if (mode == UserSelectionMode.Manage) "Manage Accounts" else "Reset User PIN",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (users.isEmpty()) {
                Text("No users available. Create a user first.")
            } else {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(users, key = { it.id }) { user ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectUser(user) },
                            colors = CardDefaults.cardColors(containerColor = AdminCardBg),
                            border = BorderStroke(1.dp, AdminBronzeBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(user.restaurantName, color = AdminBronzeGold, fontWeight = FontWeight.Bold)
                                val secondaryLabel = if (user.ownerName.isBlank()) "No username available" else "User: ${user.ownerName}"
                                Text(secondaryLabel, color = AdminSubText, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AdminBronzeGold)
            }
        }
    )
}

@Composable
private fun UserDetailDialog(
    user: AdminManagedUser,
    mode: UserSelectionMode,
    onDismiss: () -> Unit,
    onDeleteUser: (() -> Unit)?,
    onSavePin: (String) -> Unit
) {
    var editablePin by remember(user.id) { mutableStateOf(user.pin) }
    var pinError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = {
            Text(
                text = if (mode == UserSelectionMode.Manage) "Restaurant Account" else "Reset User PIN",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Restaurant: ${user.restaurantName}")
                Text(if (user.ownerName.isBlank()) "User: Not set" else "User: ${user.ownerName}")
                if (mode == UserSelectionMode.ResetPin) {
                    OutlinedTextField(
                        value = editablePin,
                        onValueChange = {
                            editablePin = it.filter { ch -> ch.isDigit() }.take(5)
                            pinError = null
                        },
                        label = { Text("Login PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    pinError?.let { Text(it, color = AdminLogoutRed, fontSize = 12.sp) }
                } else {
                    Text("Delete this account to remove restaurant access from the active user list.")
                }
            }
        },
        confirmButton = {
            if (mode == UserSelectionMode.ResetPin) {
                Button(
                    onClick = {
                        if (editablePin.length < 4) {
                            pinError = "PIN must be at least 4 digits."
                        } else {
                            onSavePin(editablePin)
                        }
                    }
                ) {
                    Text("Save PIN")
                }
            } else {
                Button(onClick = { onDeleteUser?.invoke() }) {
                    Text("Delete Account")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AdminBronzeGold)
            }
        }
    )
}

@Composable
private fun SecuritySettingsDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit,
    onSavePassword: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(AdminSecurityMode.Overview) }
    var mainPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var adminPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var securityError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = {
            Text(
                when (mode) {
                    AdminSecurityMode.Overview -> "Security"
                    AdminSecurityMode.ResetPin -> "Reset Admin PIN"
                    AdminSecurityMode.ResetPassword -> "Reset Admin Password"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (mode) {
                    AdminSecurityMode.Overview -> {
                        Text("Admin-only security settings.")
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    mode = AdminSecurityMode.ResetPin
                                    securityError = null
                                    mainPin = ""
                                    confirmPin = ""
                                },
                            colors = CardDefaults.cardColors(containerColor = AdminCardBg),
                            border = BorderStroke(1.dp, AdminBronzeBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Reset Admin PIN", color = AdminBronzeGold, fontWeight = FontWeight.Bold)
                                Text("Create a new admin login PIN and confirm it before saving.", color = AdminSubText, fontSize = 12.sp)
                            }
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    mode = AdminSecurityMode.ResetPassword
                                    securityError = null
                                    adminPassword = ""
                                    confirmPassword = ""
                                },
                            colors = CardDefaults.cardColors(containerColor = AdminCardBg),
                            border = BorderStroke(1.dp, AdminBronzeBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Reset Admin Password", color = AdminBronzeGold, fontWeight = FontWeight.Bold)
                                Text("Set the second-step admin password using letters, numbers, and symbols.", color = AdminSubText, fontSize = 12.sp)
                            }
                        }
                    }

                    AdminSecurityMode.ResetPin -> {
                        Text("Enter a new admin PIN, then confirm it.")
                        OutlinedTextField(
                            value = mainPin,
                            onValueChange = {
                                mainPin = it.filter { ch -> ch.isDigit() }.take(5)
                                securityError = null
                            },
                            label = { Text("New PIN") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = {
                                confirmPin = it.filter { ch -> ch.isDigit() }.take(5)
                                securityError = null
                            },
                            label = { Text("Confirm PIN") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                    }

                    AdminSecurityMode.ResetPassword -> {
                        Text("Set a new admin password. Letters, numbers, and symbols are supported.")
                        OutlinedTextField(
                            value = adminPassword,
                            onValueChange = {
                                adminPassword = it.take(32)
                                securityError = null
                            },
                            label = { Text("New Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it.take(32)
                                securityError = null
                            },
                            label = { Text("Confirm Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )
                    }
                }

                securityError?.let { Text(it, color = AdminLogoutRed, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            when (mode) {
                AdminSecurityMode.Overview -> {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = AdminBronzeGold)
                    }
                }

                AdminSecurityMode.ResetPin -> {
                    Button(
                        onClick = {
                            when {
                                mainPin.length < 4 -> securityError = "Admin PIN must be at least 4 digits."
                                mainPin != confirmPin -> securityError = "PIN values do not match."
                                else -> onSavePin(mainPin)
                            }
                        }
                    ) {
                        Text("Save")
                    }
                }

                AdminSecurityMode.ResetPassword -> {
                    Button(
                        onClick = {
                            when {
                                adminPassword.length < 4 -> securityError = "Admin password must be at least 4 characters."
                                adminPassword != confirmPassword -> securityError = "Password values do not match."
                                else -> onSavePassword(adminPassword)
                            }
                        }
                    ) {
                        Text("Save")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (mode == AdminSecurityMode.Overview) {
                        onDismiss()
                    } else {
                        mode = AdminSecurityMode.Overview
                        securityError = null
                    }
                }
            ) {
                Text(if (mode == AdminSecurityMode.Overview) "Cancel" else "Back", color = AdminBronzeGold)
            }
        }
    )
}

// ---- Kiosk Dialogs ----

@Composable
private fun KioskControlDialog(
    kioskEnabled: Boolean,
    onDismiss: () -> Unit,
    onEnable: () -> Unit,
    onRequestExit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Kiosk Mode", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (kioskEnabled) {
                    Text("Kiosk mode is currently ON.")
                    Text("The app is locked as a dedicated device. Back button is blocked and the screen stays full-screen.")
                    Text("To exit, you must enter your admin PIN and password.", color = AdminLogoutRed, fontSize = 12.sp)
                } else {
                    Text("Kiosk mode locks this tablet as a dedicated restaurant device.")
                    Text("When enabled: back button is blocked, screen stays full-screen, and only admin can exit.")
                }
            }
        },
        confirmButton = {
            if (kioskEnabled) {
                Button(onClick = onRequestExit) { Text("Exit Kiosk Mode") }
            } else {
                Button(onClick = onEnable) { Text("Enable Kiosk Mode") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AdminBronzeGold) }
        }
    )
}

@Composable
private fun KioskExitDialog(
    pinInput: String,
    passwordInput: String,
    errorText: String?,
    hasPassword: Boolean,
    onPinChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Exit Kiosk Mode", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter admin credentials to disable kiosk mode.")
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = onPinChange,
                    label = { Text("Admin PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                if (hasPassword) {
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = onPasswordChange,
                        label = { Text("Admin Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                }
                errorText?.let { Text(it, color = AdminLogoutRed, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text("Confirm Exit") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AdminBronzeGold) }
        }
    )
}

// ---- Backup Dialogs ----

@Composable
private fun BackupDialog(
    inProgress: Boolean,
    onDismiss: () -> Unit,
    onBackupNow: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!inProgress) onDismiss() },
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Create Backup", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (inProgress) {
                    Text("Preparing backup file…")
                } else {
                    Text("This will export all financial records to a JSON backup file.")
                    Text("After export you can save it to Google Drive, Dropbox, local storage, or an SD card via the share sheet.", fontSize = 12.sp, color = AdminSubText)
                    Text("No data is uploaded automatically. This is a manual export only.", fontSize = 11.sp, color = AdminLogoutRed)
                }
            }
        },
        confirmButton = {
            Button(onClick = onBackupNow, enabled = !inProgress) {
                Text(if (inProgress) "Working…" else "Backup Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !inProgress) {
                Text("Cancel", color = AdminBronzeGold)
            }
        }
    )
}

@Composable
private fun BackupReminderPromptDialog(
    onBackupNow: () -> Unit,
    onLater: () -> Unit,
    onRemindNextTime: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onLater,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Backup Reminder", fontWeight = FontWeight.Bold) },
        text = {
            Text("It's time to create a backup of your financial records. Create a backup now?")
        },
        confirmButton = {
            Button(onClick = onBackupNow) { Text("Backup Now") }
        },
        dismissButton = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onRemindNextTime) { Text("Remind Next Time", color = AdminBronzeGold) }
                TextButton(onClick = onLater) { Text("Later", color = AdminSubText) }
            }
        }
    )
}

@Composable
private fun BackupReminderSettingsDialog(
    currentFrequency: BackupReminderFrequency,
    onDismiss: () -> Unit,
    onSave: (BackupReminderFrequency) -> Unit
) {
    var selected by remember { mutableStateOf(currentFrequency) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Backup Reminder", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("How often should the app remind you to create a backup?")
                BackupReminderFrequency.entries.forEach { freq ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = freq },
                        colors = CardDefaults.cardColors(
                            containerColor = if (freq == selected) AdminBronzeBorder else AdminCardBg
                        ),
                        border = BorderStroke(1.dp, AdminBronzeBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = freq.label,
                            color = AdminBronzeGold,
                            fontWeight = if (freq == selected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selected) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AdminBronzeGold) }
        }
    )
}
