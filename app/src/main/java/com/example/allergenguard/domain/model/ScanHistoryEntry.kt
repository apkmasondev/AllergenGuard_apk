package com.example.allergenguard.domain.model

data class ScanHistoryEntry(
    val id: Long,
    val barcode: String,
    val productName: String,
    val imageUrl: String?,
    val status: SafetyStatus,
    val scannedAt: Long,
    val isFavorite: Boolean = false
)
