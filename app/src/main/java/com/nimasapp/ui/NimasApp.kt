package com.nimasapp.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nimasapp.data.NimasRepository
import com.nimasapp.data.local.NimasDatabase
import com.nimasapp.ui.navigation.AdminDashboardRoute
import com.nimasapp.ui.navigation.AdminDashboardScreen
import com.nimasapp.ui.navigation.AdminManagedUser
import com.nimasapp.ui.navigation.PendingCleanupRoute
import com.nimasapp.ui.navigation.PendingCleanupScreen
import com.nimasapp.ui.navigation.ReportsRoute
import com.nimasapp.ui.navigation.ReportsScreen
import com.nimasapp.ui.navigation.RestaurantSettings
import com.nimasapp.ui.navigation.RestaurantSettingsScreen
import com.nimasapp.ui.navigation.SettingsRoute
import com.nimasapp.ui.navigation.calculateFinanceSummary
import com.nimasapp.ui.navigation.DashboardRoute
import com.nimasapp.ui.navigation.DashboardScreen
import com.nimasapp.ui.navigation.ExpensesRoute
import com.nimasapp.ui.navigation.ExpensesScreen
import com.nimasapp.ui.navigation.FinanceRecord
import com.nimasapp.ui.navigation.LoginRoute
import com.nimasapp.ui.navigation.LoginScreen
import com.nimasapp.ui.navigation.RecordsRoute
import com.nimasapp.ui.navigation.RecordsScreen
import com.nimasapp.ui.navigation.SplashRoute
import com.nimasapp.ui.navigation.SplashScreen
import com.nimasapp.ui.theme.NimasAppTheme
import java.time.Duration
import java.time.LocalDateTime
import java.time.YearMonth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun settingsSlotForUserId(userId: Long?): Int {
    if (userId == null) return 1
    val mixed = (userId xor (userId ushr 32)).toInt() and Int.MAX_VALUE
    return mixed.coerceAtLeast(1)
}

private fun recordsForUser(records: List<FinanceRecord>, userId: Int): List<FinanceRecord> {
    return records.filter { it.userId == userId }
}

@Composable
fun NimasApp(windowSizeClass: WindowSizeClass) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val repository = remember {
        val db = NimasDatabase.getInstance(context)
        NimasRepository(db.financeRecordDao(), db.restaurantSettingsDao())
    }
    var activeUser by remember { mutableStateOf<AdminManagedUser?>(null) }
    var isAdminSession by remember { mutableStateOf(false) }
    val activeUserId = settingsSlotForUserId(activeUser?.id)
    var activeMonth by remember { mutableStateOf(YearMonth.now()) }

    val records by repository.recordsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeRecords = recordsForUser(records, activeUserId)
    val settings by repository.settingsFlow(activeUserId).collectAsStateWithLifecycle(initialValue = RestaurantSettings())
    val financeSummary = calculateFinanceSummary(activeRecords, month = activeMonth)
    val adminFinanceSummary = calculateFinanceSummary(records, month = activeMonth)

    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalDateTime.now()
            val nextMonthStart = now
                .withDayOfMonth(1)
                .plusMonths(1)
                .toLocalDate()
                .atStartOfDay()
            val millisUntilNextMonth = Duration.between(now, nextMonthStart)
                .toMillis()
                .coerceAtLeast(1_000L)
            delay(millisUntilNextMonth)
            activeMonth = YearMonth.now()
        }
    }

    LaunchedEffect(activeUserId, activeUser) {
        repository.ensureSettingsForUser(activeUserId, activeUser)
    }

    val goToLogin: () -> Unit = {
        activeUser = null
        isAdminSession = false
        navController.navigate(LoginRoute) {
            // popUpTo(0) clears the ENTIRE back stack regardless of what is on it,
            // preventing any protected screen from appearing when back is pressed.
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    // Route-level session guard: if the user somehow reaches a protected route
    // without a valid session (e.g. recomposition after lock/logout), immediately
    // redirect to the login screen.
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    LaunchedEffect(currentRoute, activeUser, isAdminSession) {
        val userOnlyRoutes = setOf(DashboardRoute, RecordsRoute, PendingCleanupRoute, ExpensesRoute)
        val adminOnlyRoutes = setOf(AdminDashboardRoute)
        val sharedProtectedRoutes = setOf(ReportsRoute, SettingsRoute)
        when (currentRoute) {
            in userOnlyRoutes -> if (activeUser == null) goToLogin()
            in adminOnlyRoutes -> if (!isAdminSession) goToLogin()
            in sharedProtectedRoutes -> if (activeUser == null && !isAdminSession) goToLogin()
        }
    }

    NimasAppTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = SplashRoute,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(SplashRoute) {
                        SplashScreen(
                            onFinished = {
                                navController.navigate(LoginRoute) {
                                    popUpTo(SplashRoute) { inclusive = true }
                                }
                            }
                        )
                    }
                    composable(LoginRoute) {
                        // Consume Android back presses on the login screen so the user
                        // can never navigate back to a protected screen from here.
                        BackHandler { /* intentionally empty – lock screen must stay visible */ }
                        LoginScreen(
                            onUserLoginSuccess = { managedUser ->
                                activeUser = managedUser
                                navController.navigate(DashboardRoute) {
                                    popUpTo(LoginRoute) { inclusive = true }
                                }
                            },
                            onAdminLoginSuccess = {
                                isAdminSession = true
                                navController.navigate(AdminDashboardRoute) {
                                    popUpTo(LoginRoute) { inclusive = true }
                                }
                            }
                        )
                    }
                    composable(DashboardRoute) {
                        DashboardScreen(
                            modifier = Modifier.fillMaxSize(),
                            records = activeRecords,
                            summary = financeSummary,
                            settings = settings,
                            activeUser = activeUser,
                            onLogout = goToLogin,
                            onOpenRecords = {
                                navController.navigate(RecordsRoute)
                            },
                            onOpenPendingCleanup = {
                                navController.navigate(PendingCleanupRoute)
                            },
                            onOpenExpenses = {
                                navController.navigate(ExpensesRoute)
                            },
                            onOpenReports = {
                                navController.navigate(ReportsRoute)
                            },
                            onOpenSettings = {
                                navController.navigate(SettingsRoute)
                            },
                            onSaveRecord = { record ->
                                coroutineScope.launch {
                                    val scopedRecord = record.copy(userId = activeUserId)
                                    if (scopedRecord.id > 0L) repository.updateRecord(scopedRecord) else repository.insertRecord(scopedRecord)
                                }
                            }
                        )
                    }
                    composable(AdminDashboardRoute) {
                        AdminDashboardScreen(
                            summary = adminFinanceSummary,
                            totalRecords = records.size,
                            records = records,
                            onOpenReports = {
                                navController.navigate(ReportsRoute)
                            },
                            onOpenCleanup = {
                                navController.navigate(PendingCleanupRoute)
                            },
                            onOpenSettings = {
                                navController.navigate(SettingsRoute)
                            },
                            onDeleteRecord = { id ->
                                coroutineScope.launch {
                                    repository.deleteRecord(id)
                                }
                            },
                            onResetMonth = { userId, month ->
                                coroutineScope.launch {
                                    repository.resetRecordsForMonth(userId, month)
                                }
                            },
                            onLogout = goToLogin,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(RecordsRoute) {
                        RecordsScreen(
                            records = activeRecords,
                            onBack = { navController.popBackStack() },
                            onSaveRecord = { record ->
                                coroutineScope.launch {
                                    val scopedRecord = record.copy(userId = activeUserId)
                                    if (scopedRecord.id > 0L) repository.updateRecord(scopedRecord) else repository.insertRecord(scopedRecord)
                                }
                            },
                            onDeleteRecord = { id ->
                                coroutineScope.launch {
                                    repository.deleteRecord(id)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(PendingCleanupRoute) {
                        PendingCleanupScreen(
                            records = activeRecords,
                            onBack = { navController.popBackStack() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(ExpensesRoute) {
                        ExpensesScreen(
                            records = activeRecords,
                            onBack = { navController.popBackStack() },
                            onSaveExpense = { expense ->
                                coroutineScope.launch {
                                    val scopedExpense = expense.copy(userId = activeUserId)
                                    if (scopedExpense.id > 0L) repository.updateRecord(scopedExpense) else repository.insertRecord(scopedExpense)
                                }
                            },
                            onDeleteExpense = { id ->
                                coroutineScope.launch {
                                    repository.deleteRecord(id)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(ReportsRoute) {
                        ReportsScreen(
                            summary = financeSummary,
                            records = activeRecords,
                            onBack = { navController.popBackStack() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(SettingsRoute) {
                        RestaurantSettingsScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onSettingsChange = { updatedSettings ->
                                coroutineScope.launch {
                                    repository.saveSettings(activeUserId, updatedSettings)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}
