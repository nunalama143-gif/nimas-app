package com.nimasapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RestaurantSettingsDao {
    @Query("SELECT * FROM restaurant_settings WHERE id = 1")
    fun observe(): Flow<RestaurantSettingsEntity?>

    @Query("SELECT * FROM restaurant_settings WHERE id = 1")
    suspend fun getOnce(): RestaurantSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: RestaurantSettingsEntity)
}
