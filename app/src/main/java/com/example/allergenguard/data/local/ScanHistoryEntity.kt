package com.example.allergenguard.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.ScanHistoryEntry

/**
 * Historia jest sortowana po `scannedAt` i łączona z `products` po `barcode`,
 * więc obie kolumny mają własne indeksy — bez nich każde odświeżenie listy
 * wymagało pełnego skanu tabeli i sortowania w pamięci.
 */
@Entity(
    tableName = "scan_history",
    indices = [
        Index(value = ["scannedAt"]),
        Index(value = ["barcode"])
    ]
)
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val barcode: String,
    val productName: String,
    val imageUrl: String?,
    val status: String,
    val scannedAt: Long
) {
    fun toDomainModel(): ScanHistoryEntry = ScanHistoryEntry(
        id = id,
        barcode = barcode,
        productName = productName,
        imageUrl = imageUrl,
        status = runCatching { SafetyStatus.valueOf(status) }.getOrDefault(SafetyStatus.UNKNOWN),
        scannedAt = scannedAt
    )
}
