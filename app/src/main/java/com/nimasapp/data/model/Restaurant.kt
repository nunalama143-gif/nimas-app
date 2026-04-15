package com.nimasapp.data.model

data class Restaurant(
    val id: Long,
    val name: String,
    val cuisine: String,
    val district: String,
    val status: ServiceStatus,
    val occupancyRate: Float,
    val tableCount: Int,
    val avgTicketUsd: Int,
    val updatedMinutesAgo: Int
)

enum class ServiceStatus {
    Thriving,
    Steady,
    AtRisk
}
