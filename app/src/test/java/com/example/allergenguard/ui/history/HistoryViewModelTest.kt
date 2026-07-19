package com.example.allergenguard.ui.history

import com.example.allergenguard.domain.common.Resource
import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.ScanHistoryEntry
import com.example.allergenguard.domain.repository.ProductRepository
import com.example.allergenguard.domain.repository.ScanHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `delete and clear are delegated to repository`() = runTest {
        val repository = FakeHistoryRepository()
        val viewModel = HistoryViewModel(repository, FakeProductRepository())

        viewModel.delete(7L)
        viewModel.clear()
        advanceUntilIdle()

        assertEquals(listOf(7L), repository.deletedIds)
        assertEquals(1, repository.clearCalls)
    }

    @Test
    fun `query and favorite filter are combined in view model`() = runTest {
        val repository = FakeHistoryRepository()
        repository.emit(
            listOf(
                historyEntry(id = 1L, name = "Milk", barcode = "5901", isFavorite = true),
                historyEntry(id = 2L, name = "Bread", barcode = "5902", isFavorite = false)
            )
        )
        val viewModel = HistoryViewModel(repository, FakeProductRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.updateQuery("bread")
        advanceUntilIdle()
        assertEquals(listOf(2L), viewModel.uiState.value.visibleEntries.map { it.id })

        viewModel.updateQuery("")
        viewModel.updateFilter(HistoryFilter.FAVORITES)
        advanceUntilIdle()
        assertEquals(listOf(1L), viewModel.uiState.value.visibleEntries.map { it.id })
    }

    @Test
    fun `favorite toggle is delegated using inverse value`() = runTest {
        val productRepository = FakeProductRepository()
        val viewModel = HistoryViewModel(FakeHistoryRepository(), productRepository)
        val entry = historyEntry(
            id = 1L,
            name = "Milk",
            barcode = "5901",
            isFavorite = false
        )

        viewModel.toggleFavorite(entry)
        advanceUntilIdle()

        assertEquals(listOf("5901" to true), productRepository.favoriteChanges)
    }

    private fun historyEntry(
        id: Long,
        name: String,
        barcode: String,
        isFavorite: Boolean
    ) = ScanHistoryEntry(
        id = id,
        barcode = barcode,
        productName = name,
        imageUrl = null,
        status = SafetyStatus.SAFE,
        scannedAt = id,
        isFavorite = isFavorite
    )
}

private class FakeHistoryRepository : ScanHistoryRepository {
    private val entries = MutableStateFlow<List<ScanHistoryEntry>>(emptyList())
    val deletedIds = mutableListOf<Long>()
    var clearCalls = 0

    override fun observeHistory(): Flow<List<ScanHistoryEntry>> = entries
    fun emit(value: List<ScanHistoryEntry>) {
        entries.value = value
    }
    override suspend fun record(product: Product, status: SafetyStatus) = Unit
    override suspend fun delete(id: Long) { deletedIds += id }
    override suspend fun clear() { clearCalls += 1 }
}

private class FakeProductRepository : ProductRepository {
    val favoriteChanges = mutableListOf<Pair<String, Boolean>>()

    override fun getProduct(barcode: String): Flow<Resource<Product>> =
        flowOf(Resource.Error("Not used"))

    override suspend fun setFavorite(barcode: String, isFavorite: Boolean) {
        favoriteChanges += barcode to isFavorite
    }
}
