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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val SettingsBronzeDark = Color(0xFF2B1810)
private val SettingsBronzeGold = Color(0xFFF0C06A)
private val SettingsBronzeButton = Color(0xFF5D351F)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantSettingsScreen(
    settings: RestaurantSettings,
    onBack: () -> Unit,
    onSettingsChange: (RestaurantSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSavedDialog by remember { mutableStateOf(false) }
    var businessName by rememberSaveable(settings.businessName) { mutableStateOf(settings.businessName) }
    var currency by rememberSaveable(settings.currency) { mutableStateOf(settings.currency) }
    var photoCompressionQuality by rememberSaveable(settings.photoCompressionQuality) { mutableStateOf(settings.photoCompressionQuality) }
    var lockTimeout by rememberSaveable(settings.lockTimeout) { mutableStateOf(settings.lockTimeout) }
    var aboutApp by rememberSaveable(settings.aboutApp) { mutableStateOf(settings.aboutApp) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Restaurant Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SettingsBronzeButton,
                            contentColor = SettingsBronzeGold
                        )
                    ) {
                        Text("Back", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SettingsBronzeDark,
                    titleContentColor = SettingsBronzeGold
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "User Authentication",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "User accounts and PINs are managed in the Admin Dashboard. Use the admin interface to create users, reset PINs, and manage access.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                SettingsField("Business Name", businessName) { businessName = it }
            }
            item {
                SettingsField("Currency", currency) { currency = it }
            }
            item {
                SettingsField("Photo Compression Quality", photoCompressionQuality) { photoCompressionQuality = it }
            }
            item {
                SettingsField("Lock Timeout", lockTimeout) { lockTimeout = it }
            }
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("About App", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = aboutApp,
                            onValueChange = { aboutApp = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("About app") }
                        )
                        Text(
                            text = "Save to apply updated settings for this account.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                onSettingsChange(
                                    settings.copy(
                                        businessName = businessName.trim(),
                                        currency = currency.trim(),
                                        photoCompressionQuality = photoCompressionQuality.trim(),
                                        lockTimeout = lockTimeout.trim(),
                                        aboutApp = aboutApp
                                    )
                                )
                                showSavedDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Settings")
                        }
                    }
                }
            }
        }
    }

    if (showSavedDialog) {
        AlertDialog(
            onDismissRequest = { showSavedDialog = false },
            title = { Text("Settings") },
            text = { Text("Settings saved") },
            confirmButton = {
                TextButton(onClick = { showSavedDialog = false }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun SettingsField(label: String, value: String, onValueChange: (String) -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
    }
}
