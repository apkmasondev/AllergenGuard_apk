package com.example.allergenguard.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.ScanHistoryEntry

@Entity(tableName = "scan_history")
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
