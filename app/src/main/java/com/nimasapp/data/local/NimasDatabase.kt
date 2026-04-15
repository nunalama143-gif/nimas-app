package com.nimasapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FinanceRecordEntity::class, RestaurantSettingsEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NimasDatabase : RoomDatabase() {
    abstract fun financeRecordDao(): FinanceRecordDao
    abstract fun restaurantSettingsDao(): RestaurantSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: NimasDatabase? = null

        fun getInstance(context: Context): NimasDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NimasDatabase::class.java,
                    "nimas_app_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
