package com.example.allergenguard.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE barcode = :barcode")
    fun getProduct(barcode: String): Flow<ProductEntity?>

    @Query("SELECT isFavorite FROM products WHERE barcode = :barcode")
    suspend fun isFavorite(barcode: String): Boolean?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Query("UPDATE products SET isFavorite = :isFavorite WHERE barcode = :barcode")
    suspend fun setFavorite(barcode: String, isFavorite: Boolean)
}
