package com.nimasapp.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nimasapp.data.NimasRepository
import com.nimasapp.data.local.NimasDatabase
import com.nimasapp.ui.navigation.AdminDashboardRoute
import com.nimasapp.ui.navigation.AdminDashboardScreen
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
import com.nimasapp.ui.navigation.FinanceRecord
import com.nimasapp.ui.navigation.LoginRoute
import com.nimasapp.ui.navigation.LoginScreen
import com.nimasapp.ui.navigation.RecordsRoute
import com.nimasapp.ui.navigation.RecordsScreen
import com.nimasapp.ui.navigation.SplashRoute
import com.nimasapp.ui.navigation.SplashScreen
import com.nimasapp.ui.theme.NimasAppTheme
import kotlinx.coroutines.launch

@Composable
fun NimasApp(windowSizeClass: WindowSizeClass) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val repository = remember {
        val db = NimasDatabase.getInstance(context)
        NimasRepository(db.financeRecordDao(), db.restaurantSettingsDao())
    }

    val records by repository.recordsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by repository.settingsFlow.collectAsStateWithLifecycle(initialValue = RestaurantSettings())
    val financeSummary = calculateFinanceSummary(records)

    LaunchedEffect(Unit) {
        repository.seedIfEmpty()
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
                        LoginScreen(
                            userPin = settings.userPin,
                            onUserLoginSuccess = {
                                navController.navigate(DashboardRoute) {
                                    popUpTo(LoginRoute) { inclusive = true }
                                }
                            },
                            onAdminLoginSuccess = {
                                navController.navigate(AdminDashboardRoute) {
                                    popUpTo(LoginRoute) { inclusive = true }
                                }
                            }
                        )
                    }
                    composable(DashboardRoute) {
                        DashboardScreen(
                            modifier = Modifier.fillMaxSize(),
                            summary = financeSummary,
                            settings = settings,
                            onOpenRecords = {
                                navController.navigate(RecordsRoute)
                            },
                            onOpenPendingCleanup = {
                                navController.navigate(PendingCleanupRoute)
                            },
                            onOpenReports = {
                                navController.navigate(ReportsRoute)
                            },
                            onOpenSettings = {
                                navController.navigate(SettingsRoute)
                            },
                            onSaveRecord = { record ->
                                coroutineScope.launch {
                                    repository.insertRecord(record)
                                }
                            }
                        )
                    }
                    composable(AdminDashboardRoute) {
                        AdminDashboardScreen(modifier = Modifier.fillMaxSize())
                    }
                    composable(RecordsRoute) {
                        RecordsScreen(
                            records = records,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(PendingCleanupRoute) {
                        PendingCleanupScreen(modifier = Modifier.fillMaxSize())
                    }
                    composable(ReportsRoute) {
                        ReportsScreen(
                            summary = financeSummary,
                            records = records,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(SettingsRoute) {
                        RestaurantSettingsScreen(
                            settings = settings,
                            onSettingsChange = { updatedSettings ->
                                coroutineScope.launch {
                                    repository.saveSettings(updatedSettings)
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
