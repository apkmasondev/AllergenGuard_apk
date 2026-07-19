package com.example.allergenguard.ui.launch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.allergenguard.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class LaunchDestination {
    LOADING,
    ONBOARDING,
    SCANNER
}

@HiltViewModel
class LaunchViewModel @Inject constructor(
    userProfileRepository: UserProfileRepository
) : ViewModel() {
    val destination: StateFlow<LaunchDestination> = userProfileRepository.getUserProfile()
        .map { profile ->
            if (profile.onboardingCompleted) LaunchDestination.SCANNER else LaunchDestination.ONBOARDING
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LaunchDestination.LOADING)
}
