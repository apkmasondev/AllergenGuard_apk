package com.example.allergenguard.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.Diet
import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val step: Int = 0,
    val allergens: Set<Allergen> = emptySet(),
    val diet: Diet = Diet.NONE,
    val dailyCalories: Int = 2000,
    val isSaving: Boolean = false,
    val isComplete: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val repository: UserProfileRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = repository.getUserProfile().first()
            _uiState.value = _uiState.value.copy(
                allergens = profile.allergens.toSet(),
                diet = profile.diet,
                dailyCalories = UserProfile.normalizeDailyCalories(profile.dailyCalories)
            )
        }
    }

    fun toggleAllergen(allergen: Allergen) {
        _uiState.value = _uiState.value.copy(
            allergens = _uiState.value.allergens.toMutableSet().apply {
                if (!add(allergen)) remove(allergen)
            }
        )
    }

    fun selectDiet(diet: Diet) {
        _uiState.value = _uiState.value.copy(diet = diet)
    }

    fun setDailyCalories(kcal: Int) {
        _uiState.value = _uiState.value.copy(
            dailyCalories = UserProfile.normalizeDailyCalories(kcal)
        )
    }

    fun next() {
        if (_uiState.value.step < LAST_STEP) {
            _uiState.value = _uiState.value.copy(step = _uiState.value.step + 1)
        } else {
            finish()
        }
    }

    fun previous() {
        if (_uiState.value.step > 0) {
            _uiState.value = _uiState.value.copy(step = _uiState.value.step - 1)
        }
    }

    private fun finish() {
        if (_uiState.value.isSaving) return
        _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null)
        viewModelScope.launch {
            try {
                repository.saveUserProfile(
                    UserProfile(
                        allergens = _uiState.value.allergens.toList(),
                        diet = _uiState.value.diet,
                        onboardingCompleted = true,
                        dailyCalories = _uiState.value.dailyCalories
                    )
                )
                _uiState.value = _uiState.value.copy(isSaving = false, isComplete = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    errorMessage = "Nie udało się zapisać profilu. Spróbuj ponownie."
                )
            }
        }
    }

    private companion object {
        const val LAST_STEP = 3
    }
}
