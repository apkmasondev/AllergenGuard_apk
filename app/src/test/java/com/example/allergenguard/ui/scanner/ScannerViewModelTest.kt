package com.example.allergenguard.ui.scanner

import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.ScanHistoryEntry
import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.domain.repository.ScanHistoryRepository
import com.example.allergenguard.domain.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
class ScannerViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `manual barcode accepts 8 to 14 digits`() {
        val viewModel = createViewModel()

        viewModel.submitBarcode(" 5901234123457 ")

        assertEquals(ScannerUiState.Success("5901234123457"), viewModel.uiState.value)
    }

    @Test
    fun `manual barcode rejects invalid value`() {
        val viewModel = createViewModel()

        viewModel.submitBarcode("123")

        assertTrue(viewModel.uiState.value is ScannerUiState.Error)
    }

    @Test
    fun `scanner result becomes Success`() = runTest {
        val viewModel = createViewModel(barcode = "12345678")

        viewModel.startScan()
        advanceUntilIdle()

        assertEquals(ScannerUiState.Success("12345678"), viewModel.uiState.value)
    }

    @Test
    fun `module failure is mapped to actionable scanner error`() = runTest {
        val viewModel = createViewModel(
            failure = BarcodeScannerException(BarcodeScannerFailure.MODULE_UNAVAILABLE)
        )

        viewModel.startScan()
        advanceUntilIdle()

        assertEquals(
            ScannerUiState.Error(ScannerErrorReason.MODULE_UNAVAILABLE),
            viewModel.uiState.value
        )
    }

    private fun createViewModel(
        barcode: String? = null,
        failure: Exception? = null
    ) = ScannerViewModel(
        barcodeScanner = object : BarcodeScanner {
            override suspend fun scan(): String? {
                failure?.let { throw it }
                return barcode
            }
        },
        historyRepository = EmptyHistoryRepository(),
        userProfileRepository = EmptyProfileRepository()
    )
}

private class EmptyHistoryRepository : ScanHistoryRepository {
    override fun observeHistory(): Flow<List<ScanHistoryEntry>> = flowOf(emptyList())
    override suspend fun record(product: Product, status: SafetyStatus) = Unit
    override suspend fun delete(id: Long) = Unit
    override suspend fun clear() = Unit
}

private class EmptyProfileRepository : UserProfileRepository {
    override fun getUserProfile(): Flow<UserProfile> = flowOf(UserProfile())
    override suspend fun saveUserProfile(profile: UserProfile) = Unit
}
