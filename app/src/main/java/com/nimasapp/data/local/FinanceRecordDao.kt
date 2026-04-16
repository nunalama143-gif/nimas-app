package com.nimasapp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceRecordDao {
    @Query("SELECT * FROM finance_records ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<FinanceRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: FinanceRecordEntity)

    @Update
    suspend fun update(record: FinanceRecordEntity)

    @Delete
    suspend fun delete(record: FinanceRecordEntity)

    @Query("DELETE FROM finance_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM finance_records WHERE userId = :userId AND createdAtEpochMillis >= :startEpochMillis AND createdAtEpochMillis <= :endEpochMillis")
    suspend fun deleteByUserIdAndRange(userId: Int, startEpochMillis: Long, endEpochMillis: Long)

    @Query("SELECT COUNT(*) FROM finance_records")
    suspend fun count(): Int

    @Query("DELETE FROM finance_records")
    suspend fun clearAll()
}
