package com.example.allergenguard.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.allergenguard.domain.model.ScanHistoryEntry
import com.example.allergenguard.domain.repository.ScanHistoryRepository
import com.example.allergenguard.domain.repository.UserProfileRepository
import com.example.allergenguard.domain.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data object Scanning : ScannerUiState
    data class Success(val barcode: String) : ScannerUiState
    data class Error(val reason: ScannerErrorReason) : ScannerUiState
}

enum class ScannerErrorReason {
    INVALID_BARCODE,
    MODULE_UNAVAILABLE,
    GOOGLE_PLAY_SERVICES_UNAVAILABLE,
    SCAN_FAILED
}

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val barcodeScanner: BarcodeScanner,
    historyRepository: ScanHistoryRepository,
    userProfileRepository: UserProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()
    val recentScans: StateFlow<List<ScanHistoryEntry>> = historyRepository.observeHistory()
        .map { it.take(3) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val profile: StateFlow<UserProfile> = userProfileRepository.getUserProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserProfile())

    fun startScan() {
        if (_uiState.value == ScannerUiState.Scanning) return
        
        _uiState.value = ScannerUiState.Scanning
        viewModelScope.launch {
            try {
                val barcode = barcodeScanner.scan()
                if (barcode != null) {
                    _uiState.value = ScannerUiState.Success(barcode)
                } else {
                    _uiState.value = ScannerUiState.Idle // Canceled by user
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: BarcodeScannerException) {
                _uiState.value = ScannerUiState.Error(e.failure.toUiReason())
            } catch (e: Exception) {
                _uiState.value = ScannerUiState.Error(ScannerErrorReason.SCAN_FAILED)
            }
        }
    }
    
    fun resetState() {
        _uiState.value = ScannerUiState.Idle
    }

    fun submitBarcode(value: String) {
        val barcode = value.trim()
        _uiState.value = if (barcode.matches(Regex("\\d{8,14}"))) {
            ScannerUiState.Success(barcode)
        } else {
            ScannerUiState.Error(ScannerErrorReason.INVALID_BARCODE)
        }
    }

    private fun BarcodeScannerFailure.toUiReason(): ScannerErrorReason = when (this) {
        BarcodeScannerFailure.MODULE_UNAVAILABLE -> ScannerErrorReason.MODULE_UNAVAILABLE
        BarcodeScannerFailure.GOOGLE_PLAY_SERVICES_UNAVAILABLE -> {
            ScannerErrorReason.GOOGLE_PLAY_SERVICES_UNAVAILABLE
        }
        BarcodeScannerFailure.SCAN_FAILED -> ScannerErrorReason.SCAN_FAILED
    }
}
