package com.nimasapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RestaurantSettingsDao {
    @Query("SELECT * FROM restaurant_settings WHERE id = :userId")
    fun observe(userId: Int): Flow<RestaurantSettingsEntity?>

    @Query("SELECT * FROM restaurant_settings WHERE id = :userId")
    suspend fun getOnce(userId: Int): RestaurantSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: RestaurantSettingsEntity)
}
