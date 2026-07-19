package com.example.allergenguard.ui.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.allergenguard.domain.common.Resource
import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.domain.repository.ProductRepository
import com.example.allergenguard.domain.repository.UserProfileRepository
import com.example.allergenguard.domain.repository.ScanHistoryRepository
import com.example.allergenguard.domain.usecase.AnalysisResult
import com.example.allergenguard.domain.usecase.AnalyzeProductUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ResultUiState {
    data object Loading : ResultUiState()
    data class Success(
        val product: Product,
        val analysis: AnalysisResult,
        val dailyCalories: Int = 2000,
        val isRefreshing: Boolean = false,
        val isStale: Boolean = false,
        val notice: String? = null
    ) : ResultUiState()
    data class Error(val message: String) : ResultUiState()
}

@HiltViewModel
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    private val userProfileRepository: UserProfileRepository,
    private val analyzeProductUseCase: AnalyzeProductUseCase,
    private val historyRepository: ScanHistoryRepository
) : ViewModel() {

    private val barcode: String = checkNotNull(savedStateHandle["barcode"])
    private val shouldRecordHistory: Boolean = savedStateHandle["recordHistory"] ?: true

    private val _uiState = MutableStateFlow<ResultUiState>(ResultUiState.Loading)
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()
    private var historyRecorded = false
    private val refreshTrigger = MutableStateFlow(0)
    private val favoriteMutex = Mutex()

    init {
        refreshTrigger.flatMapLatest {
            combine(
                productRepository.getProduct(barcode),
                userProfileRepository.getUserProfile(),
                ::mapResult
            )
        }.onEach { state ->
            _uiState.value = state
            recordHistoryIfNeeded(state)
        }.launchIn(viewModelScope)
    }

    fun retry() {
        refreshTrigger.value += 1
    }

    fun toggleFavorite() {
        val current = _uiState.value as? ResultUiState.Success ?: return
        val desiredFavorite = !current.product.isFavorite
        _uiState.value = current.copy(
            product = current.product.copy(isFavorite = desiredFavorite)
        )

        viewModelScope.launch {
            favoriteMutex.withLock {
                try {
                    productRepository.setFavorite(barcode, desiredFavorite)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val latest = _uiState.value as? ResultUiState.Success
                    if (latest?.product?.isFavorite == desiredFavorite) {
                        _uiState.value = latest.copy(
                            product = latest.product.copy(isFavorite = !desiredFavorite),
                            notice = "Nie udało się zmienić ulubionych. Spróbuj ponownie."
                        )
                    }
                }
            }
        }
    }

    private fun mapResult(
        productResource: Resource<Product>,
        userProfile: UserProfile
    ): ResultUiState =
            when (productResource) {
                is Resource.Loading -> productResource.data?.let { product ->
                    ResultUiState.Success(
                        product = product,
                        analysis = analyzeProductUseCase(product, userProfile),
                        dailyCalories = UserProfile.normalizeDailyCalories(userProfile.dailyCalories),
                        isRefreshing = true,
                        notice = "Wyświetlam zapisane dane i sprawdzam aktualizacje…"
                    )
                } ?: ResultUiState.Loading
                is Resource.Error -> productResource.data?.let { product ->
                    ResultUiState.Success(
                        product = product,
                        analysis = analyzeProductUseCase(product, userProfile),
                        dailyCalories = UserProfile.normalizeDailyCalories(userProfile.dailyCalories),
                        isStale = true,
                        notice = "Dane z pamięci urządzenia. ${productResource.message.orEmpty()}"
                    )
                } ?: ResultUiState.Error(productResource.message ?: "Wystąpił błąd")
                is Resource.Success -> {
                    val product = productResource.data
                    if (product != null) {
                        val analysis = analyzeProductUseCase(product, userProfile)
                        ResultUiState.Success(
                            product,
                            analysis,
                            dailyCalories = UserProfile.normalizeDailyCalories(userProfile.dailyCalories)
                        )
                    } else {
                        ResultUiState.Error("Produkt nie istnieje w bazie.")
                    }
                }
            }

    private suspend fun recordHistoryIfNeeded(state: ResultUiState) {
        if (
            state !is ResultUiState.Success ||
            state.isRefreshing ||
            historyRecorded ||
            !shouldRecordHistory
        ) return
        try {
            historyRepository.record(state.product, state.analysis.status)
            historyRecorded = true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.value = state.copy(
                notice = listOfNotNull(
                    state.notice,
                    "Nie udało się zapisać tego skanu w historii."
                ).joinToString(" ")
            )
        }
    }
}
