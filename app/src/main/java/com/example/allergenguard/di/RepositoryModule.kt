package com.example.allergenguard.di

import com.example.allergenguard.data.repository.ProductRepositoryImpl
import com.example.allergenguard.data.repository.UserProfileRepositoryImpl
import com.example.allergenguard.data.repository.ScanHistoryRepositoryImpl
import com.example.allergenguard.domain.repository.ProductRepository
import com.example.allergenguard.domain.repository.UserProfileRepository
import com.example.allergenguard.domain.repository.ScanHistoryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import com.example.allergenguard.ui.scanner.BarcodeScanner
import com.example.allergenguard.ui.scanner.BarcodeScannerWrapper

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindProductRepository(
        productRepositoryImpl: ProductRepositoryImpl
    ): ProductRepository

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(
        userProfileRepositoryImpl: UserProfileRepositoryImpl
    ): UserProfileRepository

    @Binds
    @Singleton
    abstract fun bindScanHistoryRepository(
        scanHistoryRepositoryImpl: ScanHistoryRepositoryImpl
    ): ScanHistoryRepository

    @Binds
    abstract fun bindBarcodeScanner(
        barcodeScannerWrapper: BarcodeScannerWrapper
    ): BarcodeScanner
}
