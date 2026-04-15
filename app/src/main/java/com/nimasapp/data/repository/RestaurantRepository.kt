package com.nimasapp.data.repository

import com.nimasapp.data.model.Restaurant
import com.nimasapp.data.model.ServiceStatus

object RestaurantRepository {
    fun initialRestaurants(): List<Restaurant> = listOf(
        Restaurant(
            id = 101,
            name = "Aurum Grill",
            cuisine = "Modern Persian",
            district = "North Terrace",
            status = ServiceStatus.Thriving,
            occupancyRate = 0.87f,
            tableCount = 34,
            avgTicketUsd = 62,
            updatedMinutesAgo = 4
        ),
        Restaurant(
            id = 102,
            name = "Saffron Harbor",
            cuisine = "Seafood",
            district = "Old Port",
            status = ServiceStatus.Steady,
            occupancyRate = 0.64f,
            tableCount = 26,
            avgTicketUsd = 54,
            updatedMinutesAgo = 9
        ),
        Restaurant(
            id = 103,
            name = "Coal & Cedar",
            cuisine = "Steakhouse",
            district = "Ridge Quarter",
            status = ServiceStatus.AtRisk,
            occupancyRate = 0.39f,
            tableCount = 19,
            avgTicketUsd = 71,
            updatedMinutesAgo = 2
        ),
        Restaurant(
            id = 104,
            name = "Golden Olive",
            cuisine = "Mediterranean",
            district = "River Walk",
            status = ServiceStatus.Thriving,
            occupancyRate = 0.81f,
            tableCount = 30,
            avgTicketUsd = 49,
            updatedMinutesAgo = 6
        )
    )
}
