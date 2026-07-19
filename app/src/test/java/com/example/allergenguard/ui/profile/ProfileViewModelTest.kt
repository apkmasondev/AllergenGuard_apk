package com.example.allergenguard.ui.profile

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
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `rapid profile changes preserve the latest complete profile`() = runTest {
        val repository = FakeProfileRepository()
        val viewModel = ProfileViewModel(repository)
        advanceUntilIdle()

        viewModel.toggleAllergen(Allergen.MILK)
        viewModel.toggleAllergen(Allergen.EGGS)
        advanceUntilIdle()

        assertEquals(listOf(Allergen.MILK, Allergen.EGGS), viewModel.uiState.value.profile.allergens)
        assertEquals(viewModel.uiState.value.profile, repository.savedProfiles.last())
    }

    @Test
    fun `save failure is exposed in ui state`() = runTest {
        val repository = FakeProfileRepository(shouldFail = true)
        val viewModel = ProfileViewModel(repository)
        advanceUntilIdle()

        viewModel.setDiet(Diet.VEGAN)
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `daily calories are constrained to supported range`() = runTest {
        val repository = FakeProfileRepository()
        val viewModel = ProfileViewModel(repository)
        advanceUntilIdle()

        viewModel.setDailyCalories(10_000)
        advanceUntilIdle()

        assertEquals(UserProfile.MAX_DAILY_CALORIES, repository.savedProfiles.last().dailyCalories)
    }
}

private class FakeProfileRepository(
    private val shouldFail: Boolean = false
) : UserProfileRepository {
    private val profile = MutableStateFlow(UserProfile())
    val savedProfiles = mutableListOf<UserProfile>()

    override fun getUserProfile(): Flow<UserProfile> = profile

    override suspend fun saveUserProfile(profile: UserProfile) {
        if (shouldFail) error("Save failed")
        savedProfiles += profile
        this.profile.value = profile
    }
}
