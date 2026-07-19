package com.example.allergenguard.ui.result

import androidx.lifecycle.SavedStateHandle
import com.example.allergenguard.domain.common.Resource
import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.DietCompatibility
import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.domain.repository.ProductRepository
import com.example.allergenguard.domain.repository.UserProfileRepository
import com.example.allergenguard.domain.repository.ScanHistoryRepository
import com.example.allergenguard.domain.model.ScanHistoryEntry
import com.example.allergenguard.domain.usecase.AnalyzeProductUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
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
class ResultViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var fakeProductRepo: FakeProductRepository
    private lateinit var fakeUserProfileRepo: FakeUserProfileRepository
    private lateinit var fakeHistoryRepo: FakeScanHistoryRepository
    
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeProductRepo = FakeProductRepository()
        fakeUserProfileRepo = FakeUserProfileRepository()
        fakeHistoryRepo = FakeScanHistoryRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when product and profile are loaded, state is Success with analysis`() = runTest {
        // Arrange
        val savedStateHandle = SavedStateHandle(mapOf("barcode" to "123"))
        
        val testProduct = Product(
            barcode = "123",
            name = "Test",
            ingredients = "Test",
            allergens = emptyList(),
            traces = emptyList(),
            imageUrl = null,
            veganStatus = DietCompatibility.COMPATIBLE,
            vegetarianStatus = DietCompatibility.COMPATIBLE,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )
        val testProfile = UserProfile()
        fakeProductRepo.productResource = Resource.Success(testProduct)
        fakeUserProfileRepo.profileToReturn = testProfile
        val useCase = AnalyzeProductUseCase()

        // Act
        val viewModel = ResultViewModel(
            savedStateHandle = savedStateHandle,
            productRepository = fakeProductRepo,
            userProfileRepository = fakeUserProfileRepo,
            analyzeProductUseCase = useCase,
            historyRepository = fakeHistoryRepo
        )
        
        advanceUntilIdle() // Wait for coroutines to finish

        // Assert
        val state = viewModel.uiState.value
        assertTrue(state is ResultUiState.Success)
        val successState = state as ResultUiState.Success
        assertEquals(testProduct, successState.product)
        assertEquals(useCase(testProduct, testProfile), successState.analysis)
        assertEquals(1, fakeHistoryRepo.recorded.size)
    }

    @Test
    fun `when product loading fails, state is Error`() = runTest {
         // Arrange
         val savedStateHandle = SavedStateHandle(mapOf("barcode" to "123"))
         
         fakeProductRepo.productResource = Resource.Error("Network error")
         fakeUserProfileRepo.profileToReturn = UserProfile()
         val useCase = AnalyzeProductUseCase()
 
         // Act
         val viewModel = ResultViewModel(
             savedStateHandle = savedStateHandle,
             productRepository = fakeProductRepo,
             userProfileRepository = fakeUserProfileRepo,
             analyzeProductUseCase = useCase,
             historyRepository = fakeHistoryRepo
         )
         
         advanceUntilIdle()
 
         // Assert
         val state = viewModel.uiState.value
         assertTrue(state is ResultUiState.Error)
         assertEquals("Network error", (state as ResultUiState.Error).message)
    }

    @Test
    fun `when refresh fails with cached product, state contains stale Success`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf("barcode" to "123"))
        val cachedProduct = Product(
            barcode = "123",
            name = "Cached",
            ingredients = "Water",
            allergens = emptyList(),
            traces = emptyList(),
            imageUrl = null,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )
        fakeProductRepo.productResource = Resource.Error("Brak internetu", cachedProduct)

        val viewModel = ResultViewModel(
            savedStateHandle,
            fakeProductRepo,
            fakeUserProfileRepo,
            AnalyzeProductUseCase(),
            fakeHistoryRepo
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is ResultUiState.Success)
        state as ResultUiState.Success
        assertTrue(state.isStale)
        assertEquals(cachedProduct, state.product)
    }

    @Test
    fun `opening result from history does not create duplicate history entry`() = runTest {
        fakeProductRepo.productResource = Resource.Success(
            Product(
                barcode = "123",
                name = "History item",
                ingredients = "Water",
                allergens = emptyList(),
                traces = emptyList(),
                imageUrl = null
            )
        )
        val viewModel = ResultViewModel(
            SavedStateHandle(mapOf("barcode" to "123", "recordHistory" to false)),
            fakeProductRepo,
            fakeUserProfileRepo,
            AnalyzeProductUseCase(),
            fakeHistoryRepo
        )

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is ResultUiState.Success)
        assertTrue(fakeHistoryRepo.recorded.isEmpty())
    }

    @Test
    fun `toggling favorite updates state and delegates persistence`() = runTest {
        fakeProductRepo.productResource = Resource.Success(
            Product(
                barcode = "123",
                name = "Favorite",
                ingredients = "Water",
                allergens = emptyList(),
                traces = emptyList(),
                imageUrl = null
            )
        )
        val viewModel = ResultViewModel(
            SavedStateHandle(mapOf("barcode" to "123")),
            fakeProductRepo,
            fakeUserProfileRepo,
            AnalyzeProductUseCase(),
            fakeHistoryRepo
        )
        advanceUntilIdle()

        viewModel.toggleFavorite()
        advanceUntilIdle()

        val state = viewModel.uiState.value as ResultUiState.Success
        assertTrue(state.product.isFavorite)
        assertEquals(listOf("123" to true), fakeProductRepo.favoriteChanges)
    }
}

class FakeProductRepository : ProductRepository {
    var productResource: Resource<Product> = Resource.Loading()
    val favoriteChanges = mutableListOf<Pair<String, Boolean>>()
    
    override fun getProduct(barcode: String): Flow<Resource<Product>> = flow {
        emit(productResource)
    }

    override suspend fun setFavorite(barcode: String, isFavorite: Boolean) {
        favoriteChanges += barcode to isFavorite
    }
}

class FakeUserProfileRepository : UserProfileRepository {
    var profileToReturn: UserProfile = UserProfile()
    
    override fun getUserProfile(): Flow<UserProfile> = flowOf(profileToReturn)
    override suspend fun saveUserProfile(profile: UserProfile) {}
}

class FakeScanHistoryRepository : ScanHistoryRepository {
    val recorded = mutableListOf<Pair<Product, SafetyStatus>>()

    override fun observeHistory(): Flow<List<ScanHistoryEntry>> = flowOf(emptyList())
    override suspend fun record(product: Product, status: SafetyStatus) {
        recorded += product to status
    }
    override suspend fun delete(id: Long) = Unit
    override suspend fun clear() = Unit
}
