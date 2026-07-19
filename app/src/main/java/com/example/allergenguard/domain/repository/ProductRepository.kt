package com.example.allergenguard.domain.repository

import com.example.allergenguard.domain.common.Resource
import com.example.allergenguard.domain.model.Product
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun getProduct(barcode: String): Flow<Resource<Product>>
    suspend fun setFavorite(barcode: String, isFavorite: Boolean)
}
