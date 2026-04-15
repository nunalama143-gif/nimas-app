package com.nimasapp.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nimasapp.R
import com.nimasapp.ui.components.PremiumAssetImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Admin Dashboard",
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
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                )
                .padding(innerPadding)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PremiumAssetImage(
                    resId = R.drawable.admin_user_card,
                    contentDescription = "Admin dashboard hero visual",
                    modifier = Modifier
                        .height(220.dp)
                        .fillParentMaxWidth(),
                    contentScale = ContentScale.Crop,
                    cornerRadiusDp = 22
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminCard("Total Accounts", "15", Modifier.weight(1f), showVisual = true)
                    AdminCard("Active Users", "3", Modifier.weight(1f), showVisual = true)
                    AdminCard("Total Records", "174", Modifier.weight(1f), showVisual = true)
                }
            }
            item {
                AdminCard("Manage Accounts", "View and manage all user accounts.")
            }
            item {
                AdminCard("Reports & Finance", "Generate, view, and export reports.")
            }
            item {
                AdminCard("Security", "Admin PIN, password, and security settings.")
            }
            item {
                AdminCard("App Settings", "Configure app preferences and settings.")
            }
        }
    }
}

@Composable
private fun AdminCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    showVisual: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (showVisual) {
                PremiumAssetImage(
                    resId = R.drawable.admin_user_card,
                    contentDescription = "Admin user card visual",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp),
                    contentScale = ContentScale.Crop,
                    cornerRadiusDp = 14
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
