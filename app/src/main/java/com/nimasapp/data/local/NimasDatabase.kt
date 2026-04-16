package com.nimasapp.data.local

import android.content.Context
import androidx.room.migration.Migration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FinanceRecordEntity::class, RestaurantSettingsEntity::class],
    version = 2,
    exportSchema = false
)
abstract class NimasDatabase : RoomDatabase() {
    abstract fun financeRecordDao(): FinanceRecordDao
    abstract fun restaurantSettingsDao(): RestaurantSettingsDao

    companion object {
        private val Migration1To2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE finance_records ADD COLUMN userId INTEGER NOT NULL DEFAULT 1")
            }
        }

        @Volatile
        private var INSTANCE: NimasDatabase? = null

        fun getInstance(context: Context): NimasDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NimasDatabase::class.java,
                    "nimas_app_db"
                ).addMigrations(Migration1To2).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
