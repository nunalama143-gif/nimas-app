package com.nimasapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "finance_records")
data class FinanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Int = 1,
    val kind: String,
    val paymentMethod: String?,
    val amount: String,
    val title: String,
    val category: String,
    val createdAtEpochMillis: Long,
    val receiptPhotoPath: String?
)
