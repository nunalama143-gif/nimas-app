package com.nimasapp.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nimasapp.data.model.Restaurant
import com.nimasapp.data.model.ServiceStatus
import kotlin.math.roundToInt

@Composable
fun RestaurantTrackerScreen(
    windowSizeClass: WindowSizeClass,
    restaurants: List<Restaurant>,
    modifier: Modifier = Modifier
) {
    var selectedId by remember(restaurants) {
        mutableLongStateOf(restaurants.firstOrNull()?.id ?: -1L)
    }

    val selectedRestaurant = restaurants.firstOrNull { it.id == selectedId }

    if (windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact) {
        RestaurantList(
            restaurants = restaurants,
            selectedId = selectedId,
            onRestaurantSelected = { selectedId = it.id },
            modifier = modifier.fillMaxSize()
        )
    } else {
        Row(modifier = modifier.fillMaxSize()) {
            RestaurantList(
                restaurants = restaurants,
                selectedId = selectedId,
                onRestaurantSelected = { selectedId = it.id },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(end = 8.dp)
            )

            selectedRestaurant?.let { restaurant ->
                RestaurantDetailPane(
                    restaurant = restaurant,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun RestaurantList(
    restaurants: List<Restaurant>,
    selectedId: Long,
    onRestaurantSelected: (Restaurant) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Live Restaurants",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        items(restaurants, key = { it.id }) { restaurant ->
            val isSelected = restaurant.id == selectedId
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clickable { onRestaurantSelected(restaurant) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = restaurant.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        StatusBadge(status = restaurant.status)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${restaurant.cuisine} • ${restaurant.district}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { restaurant.occupancyRate },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Occupancy ${percentText(restaurant.occupancyRate)} • Updated ${restaurant.updatedMinutesAgo}m ago",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RestaurantDetailPane(
    restaurant: Restaurant,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .padding(end = 16.dp, top = 16.dp, bottom = 16.dp)
            .fillMaxSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(text = restaurant.name, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${restaurant.cuisine} in ${restaurant.district}",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(18.dp))
            MetricRow(label = "Current Occupancy", value = percentText(restaurant.occupancyRate))
            MetricRow(label = "Tables", value = restaurant.tableCount.toString())
            MetricRow(label = "Avg Ticket", value = "$${restaurant.avgTicketUsd}")
            MetricRow(label = "Status", value = restaurant.status.name)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Foundation ready for reservations, staffing, and daily sales modules.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StatusBadge(status: ServiceStatus) {
    val color = when (status) {
        ServiceStatus.Thriving -> MaterialTheme.colorScheme.primary
        ServiceStatus.Steady -> MaterialTheme.colorScheme.tertiary
        ServiceStatus.AtRisk -> MaterialTheme.colorScheme.error
    }

    Box(
        modifier = Modifier
            .background(color = color.copy(alpha = 0.2f), shape = MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = status.name,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun percentText(value: Float): String = "${(value * 100).roundToInt()}%"
