package com.example.allergenguard.domain.repository

import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.ScanHistoryEntry
import kotlinx.coroutines.flow.Flow

interface ScanHistoryRepository {
    fun observeHistory(): Flow<List<ScanHistoryEntry>>
    suspend fun record(product: Product, status: SafetyStatus)
    suspend fun delete(id: Long)
    suspend fun clear()
}
