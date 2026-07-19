package com.example.allergenguard.ui.onboarding

import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.Diet
import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.domain.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `finishing onboarding saves selected profile and completion flag`() = runTest {
        val repository = FakeOnboardingProfileRepository()
        val viewModel = OnboardingViewModel(repository)
        advanceUntilIdle()

        viewModel.toggleAllergen(Allergen.MILK)
        viewModel.selectDiet(Diet.VEGAN)
        viewModel.setDailyCalories(2_400)
        viewModel.next()
        viewModel.next()
        viewModel.next()
        viewModel.next()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isComplete)
        assertEquals(listOf(Allergen.MILK), repository.savedProfile?.allergens)
        assertEquals(Diet.VEGAN, repository.savedProfile?.diet)
        assertEquals(2_400, repository.savedProfile?.dailyCalories)
        assertTrue(repository.savedProfile?.onboardingCompleted == true)
    }
}

private class FakeOnboardingProfileRepository : UserProfileRepository {
    private val profile = MutableStateFlow(UserProfile())
    var savedProfile: UserProfile? = null

    override fun getUserProfile(): Flow<UserProfile> = profile

    override suspend fun saveUserProfile(profile: UserProfile) {
        savedProfile = profile
        this.profile.value = profile
    }
}
