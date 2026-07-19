package com.example.allergenguard.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.allergenguard.domain.model.ScanHistoryEntry
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.repository.ProductRepository
import com.example.allergenguard.domain.repository.ScanHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistoryFilter {
    ALL,
    FAVORITES,
    DANGER,
    WARNING,
    UNKNOWN
}

data class HistoryUiState(
    val allEntries: List<ScanHistoryEntry> = emptyList(),
    val visibleEntries: List<ScanHistoryEntry> = emptyList(),
    val query: String = "",
    val filter: HistoryFilter = HistoryFilter.ALL
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val historyRepository: ScanHistoryRepository,
    private val productRepository: ProductRepository
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(HistoryFilter.ALL)

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.observeHistory(),
        query,
        filter
    ) { entries, currentQuery, currentFilter ->
        val normalizedQuery = currentQuery.trim()
        val visibleEntries = entries.filter { entry ->
            entry.matches(currentFilter) && entry.matches(normalizedQuery)
        }
        HistoryUiState(
            allEntries = entries,
            visibleEntries = visibleEntries,
            query = currentQuery,
            filter = currentFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun updateQuery(value: String) {
        query.value = value
    }

    fun updateFilter(value: HistoryFilter) {
        filter.value = value
    }

    fun toggleFavorite(entry: ScanHistoryEntry) {
        launchOperation {
            productRepository.setFavorite(entry.barcode, !entry.isFavorite)
        }
    }

    fun delete(id: Long) {
        launchOperation { historyRepository.delete(id) }
    }

    fun clear() {
        launchOperation { historyRepository.clear() }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private fun launchOperation(operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Nie udało się zmienić historii. Spróbuj ponownie."
            }
        }
    }
}

private fun ScanHistoryEntry.matches(filter: HistoryFilter): Boolean = when (filter) {
    HistoryFilter.ALL -> true
    HistoryFilter.FAVORITES -> isFavorite
    HistoryFilter.DANGER -> status == SafetyStatus.DANGER
    HistoryFilter.WARNING -> status == SafetyStatus.WARNING
    HistoryFilter.UNKNOWN -> status == SafetyStatus.UNKNOWN
}

private fun ScanHistoryEntry.matches(query: String): Boolean =
    query.isBlank() ||
        productName.contains(query, ignoreCase = true) ||
        barcode.contains(query, ignoreCase = true)
