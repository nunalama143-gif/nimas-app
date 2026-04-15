package com.nimasapp.data

import com.nimasapp.data.local.FinanceRecordDao
import com.nimasapp.data.local.FinanceRecordEntity
import com.nimasapp.data.local.RestaurantSettingsDao
import com.nimasapp.data.local.RestaurantSettingsEntity
import com.nimasapp.ui.navigation.FinanceRecord
import com.nimasapp.ui.navigation.PaymentMethod
import com.nimasapp.ui.navigation.RecordKind
import com.nimasapp.ui.navigation.RestaurantSettings
import com.nimasapp.ui.navigation.seedFinanceRecords
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NimasRepository(
    private val recordDao: FinanceRecordDao,
    private val settingsDao: RestaurantSettingsDao
) {
    val recordsFlow: Flow<List<FinanceRecord>> = recordDao.observeAll().map { entities ->
        entities.map { entityToDomain(it) }
    }

    val settingsFlow: Flow<RestaurantSettings> = settingsDao.observe().map { entity ->
        entity?.let { settingsEntityToDomain(it) } ?: RestaurantSettings()
    }

    suspend fun seedIfEmpty() {
        if (recordDao.count() == 0) {
            seedFinanceRecords().forEach { insertRecord(it) }
        }
        if (settingsDao.getOnce() == null) {
            settingsDao.upsert(domainToSettingsEntity(RestaurantSettings()))
        }
    }

    suspend fun insertRecord(record: FinanceRecord) {
        recordDao.insert(domainToEntity(record))
    }

    suspend fun updateRecord(record: FinanceRecord) {
        recordDao.update(domainToEntity(record))
    }

    suspend fun deleteRecord(recordId: Long) {
        recordDao.deleteById(recordId)
    }

    suspend fun saveSettings(settings: RestaurantSettings) {
        settingsDao.upsert(domainToSettingsEntity(settings))
    }

    private fun entityToDomain(entity: FinanceRecordEntity): FinanceRecord {
        return FinanceRecord(
            id = entity.id,
            kind = RecordKind.valueOf(entity.kind),
            paymentMethod = entity.paymentMethod?.let { PaymentMethod.valueOf(it) },
            amount = entity.amount,
            title = entity.title,
            category = entity.category,
            createdAt = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(entity.createdAtEpochMillis),
                ZoneId.systemDefault()
            ),
            receiptPhotoPath = entity.receiptPhotoPath
        )
    }

    private fun domainToEntity(record: FinanceRecord): FinanceRecordEntity {
        return FinanceRecordEntity(
            id = if (record.id <= 0L) 0L else record.id,
            kind = record.kind.name,
            paymentMethod = record.paymentMethod?.name,
            amount = record.amount,
            title = record.title,
            category = record.category,
            createdAtEpochMillis = record.createdAt
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli(),
            receiptPhotoPath = record.receiptPhotoPath
        )
    }

    private fun settingsEntityToDomain(entity: RestaurantSettingsEntity): RestaurantSettings {
        return RestaurantSettings(
            userPin = entity.userPin,
            businessName = entity.businessName,
            currency = entity.currency,
            photoCompressionQuality = entity.photoCompressionQuality,
            lockTimeout = entity.lockTimeout,
            aboutApp = entity.aboutApp
        )
    }

    private fun domainToSettingsEntity(settings: RestaurantSettings): RestaurantSettingsEntity {
        return RestaurantSettingsEntity(
            id = 1,
            userPin = settings.userPin,
            businessName = settings.businessName,
            currency = settings.currency,
            photoCompressionQuality = settings.photoCompressionQuality,
            lockTimeout = settings.lockTimeout,
            aboutApp = settings.aboutApp
        )
    }
}
