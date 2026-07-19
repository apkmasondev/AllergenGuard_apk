package com.example.allergenguard.data.repository

import com.example.allergenguard.data.local.ScanHistoryDao
import com.example.allergenguard.data.local.ScanHistoryEntity
import com.example.allergenguard.data.local.ScanHistoryWithFavorite
import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.ScanHistoryEntry
import com.example.allergenguard.domain.repository.ScanHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ScanHistoryRepositoryImpl @Inject constructor(
    private val dao: ScanHistoryDao
) : ScanHistoryRepository {
    override fun observeHistory(): Flow<List<ScanHistoryEntry>> =
        dao.observeHistory().map { entries -> entries.map(ScanHistoryWithFavorite::toDomainModel) }

    override suspend fun record(product: Product, status: SafetyStatus) {
        dao.insert(
            ScanHistoryEntity(
                barcode = product.barcode,
                productName = product.name,
                imageUrl = product.imageUrl,
                status = status.name,
                scannedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun clear() = dao.clear()
}
