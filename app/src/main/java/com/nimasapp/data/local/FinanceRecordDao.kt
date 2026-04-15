package com.nimasapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceRecordDao {
    @Query("SELECT * FROM finance_records ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<FinanceRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: FinanceRecordEntity)

    @Query("SELECT COUNT(*) FROM finance_records")
    suspend fun count(): Int
}
