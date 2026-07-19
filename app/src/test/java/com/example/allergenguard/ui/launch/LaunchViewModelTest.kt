package com.example.allergenguard.ui.launch

import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.domain.repository.UserProfileRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LaunchViewModelTest {
    @Test
    fun `incomplete profile routes to onboarding`() = runTest {
        val viewModel = LaunchViewModel(FakeLaunchProfileRepository(UserProfile()))

        val destination = viewModel.destination.first { it != LaunchDestination.LOADING }

        assertEquals(LaunchDestination.ONBOARDING, destination)
    }

    @Test
    fun `completed profile routes to scanner`() = runTest {
        val viewModel = LaunchViewModel(
            FakeLaunchProfileRepository(UserProfile(onboardingCompleted = true))
        )

        val destination = viewModel.destination.first { it != LaunchDestination.LOADING }

        assertEquals(LaunchDestination.SCANNER, destination)
    }
}

private class FakeLaunchProfileRepository(initial: UserProfile) : UserProfileRepository {
    private val profile = MutableStateFlow(initial)
    override fun getUserProfile(): Flow<UserProfile> = profile
    override suspend fun saveUserProfile(profile: UserProfile) {
        this.profile.value = profile
    }
}
