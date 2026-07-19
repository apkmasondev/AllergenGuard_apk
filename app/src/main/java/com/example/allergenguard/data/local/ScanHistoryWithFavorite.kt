package com.example.allergenguard.data.local

import androidx.room.Embedded
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.ScanHistoryEntry

data class ScanHistoryWithFavorite(
    @Embedded val history: ScanHistoryEntity,
    val isFavorite: Boolean
) {
    fun toDomainModel(): ScanHistoryEntry = ScanHistoryEntry(
        id = history.id,
        barcode = history.barcode,
        productName = history.productName,
        imageUrl = history.imageUrl,
        status = runCatching { SafetyStatus.valueOf(history.status) }
            .getOrDefault(SafetyStatus.UNKNOWN),
        scannedAt = history.scannedAt,
        isFavorite = isFavorite
    )
}
