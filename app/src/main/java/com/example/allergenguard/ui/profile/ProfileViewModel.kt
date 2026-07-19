package com.example.allergenguard.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.Diet
import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

data class ProfileUiState(
    val profile: UserProfile = UserProfile(),
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

private data class SaveRequest(val version: Long, val profile: UserProfile)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: UserProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()
    private val saveRequests = Channel<SaveRequest>(Channel.CONFLATED)
    private var saveVersion = 0L

    init {
        repository.getUserProfile().onEach { profile ->
            if (!_uiState.value.isSaving) {
                _uiState.value = _uiState.value.copy(profile = profile)
            }
        }.launchIn(viewModelScope)

        viewModelScope.launch {
            for (request in saveRequests) {
                try {
                    repository.saveUserProfile(request.profile)
                    if (request.version == saveVersion) {
                        _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = null)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (request.version == saveVersion) {
                        _uiState.value = _uiState.value.copy(
                            isSaving = false,
                            errorMessage = "Nie udało się zapisać profilu. Spróbuj ponownie."
                        )
                    }
                }
            }
        }
    }

    fun toggleAllergen(allergen: Allergen) {
        val currentAllergens = _uiState.value.profile.allergens.toMutableList()
        if (currentAllergens.contains(allergen)) {
            currentAllergens.remove(allergen)
        } else {
            currentAllergens.add(allergen)
        }
        
        val newProfile = _uiState.value.profile.copy(allergens = currentAllergens)
        saveProfile(newProfile)
    }

    fun setDiet(diet: Diet) {
        val newProfile = _uiState.value.profile.copy(diet = diet)
        saveProfile(newProfile)
    }

    fun setDailyCalories(kcal: Int) {
        val newProfile = _uiState.value.profile.copy(
            dailyCalories = UserProfile.normalizeDailyCalories(kcal)
        )
        saveProfile(newProfile)
    }

    private fun saveProfile(profile: UserProfile) {
        saveVersion += 1
        _uiState.value = _uiState.value.copy(
            profile = profile,
            isSaving = true,
            errorMessage = null
        )
        saveRequests.trySend(SaveRequest(saveVersion, profile))
    }
}
