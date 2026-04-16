package com.nimasapp.data

import com.nimasapp.data.local.FinanceRecordDao
import com.nimasapp.data.local.FinanceRecordEntity
import com.nimasapp.data.local.RestaurantSettingsDao
import com.nimasapp.data.local.RestaurantSettingsEntity
import com.nimasapp.ui.navigation.FinanceRecord
import com.nimasapp.ui.navigation.PaymentMethod
import com.nimasapp.ui.navigation.RecordKind
import com.nimasapp.ui.navigation.RestaurantSettings
import com.nimasapp.ui.navigation.AdminManagedUser
import java.time.Instant
import java.time.YearMonth
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NimasRepository(
    private val recordDao: FinanceRecordDao,
    private val settingsDao: RestaurantSettingsDao
) {
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nextTemporaryRecordId = AtomicLong(-1L)
    private val recordsState = MutableStateFlow<List<FinanceRecord>>(emptyList())

    val recordsFlow: Flow<List<FinanceRecord>> = recordsState.asStateFlow()

    init {
        repositoryScope.launch {
            recordDao.observeAll()
                .map { entities -> entities.map { entityToDomain(it) } }
                .collect { persistedRecords ->
                    recordsState.value = persistedRecords
                }
        }
    }

    fun settingsFlow(userId: Int): Flow<RestaurantSettings> = settingsDao.observe(userId).map { entity ->
        entity?.let { settingsEntityToDomain(it) } ?: RestaurantSettings()
    }

    suspend fun ensureSettingsForUser(userId: Int, activeUser: AdminManagedUser?) {
        if (settingsDao.getOnce(userId) == null) {
            settingsDao.upsert(
                domainToSettingsEntity(
                    userId = userId,
                    settings = RestaurantSettings(
                        userPin = activeUser?.pin ?: "",
                        businessName = activeUser?.restaurantName?.ifBlank { "Nima's App" } ?: "Nima's App"
                    )
                )
            )
        }
    }

    suspend fun insertRecord(record: FinanceRecord) {
        val previousRecords = recordsState.value
        val optimisticRecord = if (record.id > 0L) record else record.copy(id = nextTemporaryRecordId.getAndDecrement())
        recordsState.update { current ->
            (current + optimisticRecord).sortedByDescending { it.createdAt }
        }
        try {
            recordDao.insert(domainToEntity(record))
        } catch (error: Throwable) {
            recordsState.value = previousRecords
            throw error
        }
    }

    suspend fun updateRecord(record: FinanceRecord) {
        val previousRecords = recordsState.value
        recordsState.update { current ->
            current.map { existing -> if (existing.id == record.id) record else existing }
        }
        try {
            recordDao.update(domainToEntity(record))
        } catch (error: Throwable) {
            recordsState.value = previousRecords
            throw error
        }
    }

    suspend fun deleteRecord(recordId: Long) {
        val previousRecords = recordsState.value
        recordsState.update { current -> current.filterNot { it.id == recordId } }
        try {
            recordDao.deleteById(recordId)
        } catch (error: Throwable) {
            recordsState.value = previousRecords
            throw error
        }
    }

    suspend fun resetRecordsForMonth(userId: Int, month: YearMonth) {
        val zoneId = ZoneId.systemDefault()
        val startEpochMillis = month.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endEpochMillis = month.atEndOfMonth().atTime(23, 59, 59).atZone(zoneId).toInstant().toEpochMilli()
        val previousRecords = recordsState.value
        recordsState.update { current ->
            current.filterNot { record ->
                record.userId == userId &&
                    record.createdAt.atZone(zoneId).toInstant().toEpochMilli() >= startEpochMillis &&
                    record.createdAt.atZone(zoneId).toInstant().toEpochMilli() <= endEpochMillis
            }
        }
        try {
            recordDao.deleteByUserIdAndRange(userId, startEpochMillis, endEpochMillis)
        } catch (error: Throwable) {
            recordsState.value = previousRecords
            throw error
        }
    }

    suspend fun saveSettings(userId: Int, settings: RestaurantSettings) {
        settingsDao.upsert(domainToSettingsEntity(userId, settings))
    }

    private fun entityToDomain(entity: FinanceRecordEntity): FinanceRecord {
        return FinanceRecord(
            id = entity.id,
            userId = entity.userId,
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
            userId = record.userId,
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

    private fun domainToSettingsEntity(userId: Int, settings: RestaurantSettings): RestaurantSettingsEntity {
        return RestaurantSettingsEntity(
            id = userId,
            userPin = settings.userPin,
            businessName = settings.businessName,
            currency = settings.currency,
            photoCompressionQuality = settings.photoCompressionQuality,
            lockTimeout = settings.lockTimeout,
            aboutApp = settings.aboutApp
        )
    }
}
