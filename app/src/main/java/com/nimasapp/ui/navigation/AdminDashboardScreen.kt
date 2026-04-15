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
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.setValue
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
import java.time.format.DateTimeFormatter

private val AdminBronzeDark = Color(0xFF2B1810)
private val AdminBronzeMid = Color(0xFF4A2A1B)
private val AdminBronzeGold = Color(0xFFF0C06A)
private val AdminBronzeBorder = Color(0xFF9A6230)
private val AdminCardBg = Color(0xFF3A2217)
private val AdminSubText = Color(0xFFBBA880)
private val AdminLogoutRed = Color(0xFFE07070)

private val AdminDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")

private enum class UserSelectionMode {
    Manage,
    ResetPin
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    summary: FinanceSummary,
    totalRecords: Int,
    onOpenRecords: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenCleanup: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val users = remember { mutableStateListOf<AdminManagedUser>() }
    var didLoadUsers by remember { mutableStateOf(false) }

    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var userSelectionMode by remember { mutableStateOf(UserSelectionMode.Manage) }
    var showUserSelectionDialog by remember { mutableStateOf(false) }
    var selectedUserId by remember { mutableStateOf<Long?>(null) }
    var showSecurityDialog by remember { mutableStateOf(false) }

    val dateString = LocalDate.now().format(AdminDateFormatter)

    LaunchedEffect(Unit) {
        if (!didLoadUsers) {
            val loadedUsers = loadAdminManagedUsers(context)
            if (loadedUsers.isEmpty()) {
                users.add(
                    AdminManagedUser(
                        id = 1L,
                        firstName = "Nima",
                        lastName = "Owner",
                        username = "nima_owner",
                        pin = "12345"
                    )
                )
                saveAdminManagedUsers(context, users)
            } else {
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
                    usersCount = users.size,
                    totalRecords = totalRecords,
                    modifier = Modifier
                        .weight(0.30f)
                        .fillMaxHeight()
                )
                AdminRightContent(
                    usersCount = users.size,
                    summary = summary,
                    totalRecords = totalRecords,
                    dateString = dateString,
                    onOpenRecords = onOpenRecords,
                    onOpenReports = onOpenReports,
                    onOpenCleanup = onOpenCleanup,
                    onOpenSettings = onOpenSettings,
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
                    modifier = Modifier
                        .weight(0.70f)
                        .fillMaxHeight()
                )
            }
        }
    }

    if (showCreateUserDialog) {
        CreateUserDialog(
            onDismiss = { showCreateUserDialog = false },
            onSave = { createdUser ->
                users.add(createdUser)
                saveAdminManagedUsers(context, users)
                showCreateUserDialog = false
                infoDialog = "User Created" to "${createdUser.fullName} was added to local account list."
            }
        )
    }

    if (showUserSelectionDialog) {
        UserSelectionDialog(
            users = users,
            mode = userSelectionMode,
            onDismiss = { showUserSelectionDialog = false },
            onSelectUser = { user ->
                selectedUserId = user.id
                showUserSelectionDialog = false
            }
        )
    }

    selectedUserId?.let { userId ->
        val activeUser = users.firstOrNull { it.id == userId }
        if (activeUser != null) {
            UserDetailDialog(
                user = activeUser,
                mode = userSelectionMode,
                onDismiss = { selectedUserId = null },
                onSavePin = { updatedPin ->
                    val index = users.indexOfFirst { it.id == userId }
                    if (index >= 0) {
                        users[index] = users[index].copy(pin = updatedPin)
                        saveAdminManagedUsers(context, users)
                    }
                    selectedUserId = null
                    infoDialog = "PIN Updated" to "${activeUser.username} PIN was updated successfully."
                }
            )
        }
    }

    if (showSecurityDialog) {
        SecuritySettingsDialog(
            onDismiss = { showSecurityDialog = false },
            onSave = { mainPin, verifyPin ->
                saveAdminSecurityPins(context, mainPin, verifyPin)
                showSecurityDialog = false
                infoDialog = "Security Saved" to "Admin PIN settings were updated locally."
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
    onOpenRecords: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenCleanup: () -> Unit,
    onOpenSettings: () -> Unit,
    onManageAccounts: () -> Unit,
    onCreateUser: () -> Unit,
    onResetUserPin: () -> Unit,
    onOpenSecurity: () -> Unit,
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
                body = "Add local user profiles with first name, last name, username, and PIN.",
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
                title = "App Settings",
                body = "Configure app preferences, restaurant profile, and behavior defaults.",
                icon = Icons.Filled.Settings,
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f)
            )
            AdminActionTile(
                title = "Records Ledger",
                body = "Open detailed records list to review, edit, or delete entries.",
                icon = Icons.Filled.ReceiptLong,
                onClick = onOpenRecords,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.weight(1f))
        }
    }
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
private fun CreateUserDialog(onDismiss: () -> Unit, onSave: (AdminManagedUser) -> Unit) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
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
                OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("First Name") }, singleLine = true)
                OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Last Name") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Confirm PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                formError?.let { Text(it, color = AdminLogoutRed, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeFirstName = firstName.trim()
                    val safeLastName = lastName.trim()
                    val safeUsername = username.trim()
                    when {
                        safeFirstName.isBlank() -> formError = "First name is required."
                        safeLastName.isBlank() -> formError = "Last name is required."
                        safeUsername.isBlank() -> formError = "Username is required."
                        pin.length < 4 -> formError = "PIN must be at least 4 digits."
                        pin != confirmPin -> formError = "PIN and confirm PIN must match."
                        else -> onSave(
                            AdminManagedUser(
                                id = System.currentTimeMillis(),
                                firstName = safeFirstName,
                                lastName = safeLastName,
                                username = safeUsername,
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
                                Text(user.fullName, color = AdminBronzeGold, fontWeight = FontWeight.Bold)
                                Text("@${user.username}", color = AdminSubText, fontSize = 12.sp)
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
                text = if (mode == UserSelectionMode.Manage) "User Profile" else "Reset User PIN",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Full Name: ${user.fullName}")
                Text("Username: ${user.username}")
                OutlinedTextField(
                    value = editablePin,
                    onValueChange = {
                        editablePin = it.filter { ch -> ch.isDigit() }.take(5)
                        pinError = null
                    },
                    label = { Text("PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                pinError?.let { Text(it, color = AdminLogoutRed, fontSize = 12.sp) }
            }
        },
        confirmButton = {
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
    onSave: (String, String) -> Unit
) {
    val context = LocalContext.current
    var mainPin by remember { mutableStateOf(loadAdminMainPin(context)) }
    var verifyPin by remember { mutableStateOf(loadAdminPassword(context)) }
    var confirmVerifyPin by remember { mutableStateOf(loadAdminPassword(context)) }
    var securityError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdminBronzeMid,
        titleContentColor = AdminBronzeGold,
        textContentColor = AdminSubText,
        title = { Text("Security", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Admin PIN and admin password are stored locally.")
                OutlinedTextField(
                    value = mainPin,
                    onValueChange = {
                        mainPin = it.filter { ch -> ch.isDigit() }.take(5)
                        securityError = null
                    },
                    label = { Text("Admin PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                OutlinedTextField(
                    value = verifyPin,
                    onValueChange = {
                            verifyPin = it
                        securityError = null
                    },
                        label = { Text("Admin Password") },
                    singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                        OutlinedTextField(
                            value = confirmVerifyPin,
                            onValueChange = {
                                confirmVerifyPin = it
                                securityError = null
                            },
                            label = { Text("Confirm Admin Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )
                securityError?.let { Text(it, color = AdminLogoutRed, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        mainPin.length < 4 -> securityError = "Admin PIN must be at least 4 digits."
                            verifyPin.length < 4 -> securityError = "Admin password must be at least 4 characters."
                            verifyPin != confirmVerifyPin -> securityError = "Admin password values do not match."
                        else -> onSave(mainPin, verifyPin)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AdminBronzeGold)
            }
        }
    )
}

