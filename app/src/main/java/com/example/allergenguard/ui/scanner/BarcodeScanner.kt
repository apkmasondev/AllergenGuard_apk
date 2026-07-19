package com.example.allergenguard.ui.scanner

interface BarcodeScanner {
    suspend fun scan(): String?
}

enum class BarcodeScannerFailure {
    MODULE_UNAVAILABLE,
    GOOGLE_PLAY_SERVICES_UNAVAILABLE,
    SCAN_FAILED
}

class BarcodeScannerException(
    val failure: BarcodeScannerFailure,
    cause: Throwable? = null
) : Exception(failure.name, cause)
