package com.nimasapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "restaurant_settings")
data class RestaurantSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val userPin: String,
    val businessName: String,
    val currency: String,
    val photoCompressionQuality: String,
    val lockTimeout: String,
    val aboutApp: String
)
