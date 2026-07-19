package com.example.allergenguard.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.DietCompatibility

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey
    val barcode: String,
    val name: String,
    val ingredients: String,
    // Comma separated lists
    val allergens: String,
    val traces: String,
    val imageUrl: String?,
    @ColumnInfo(name = "isVegan")
    val legacyIsVegan: Boolean = false,
    @ColumnInfo(name = "isVegetarian")
    val legacyIsVegetarian: Boolean = false,
    val veganStatus: String? = null,
    val vegetarianStatus: String? = null,
    val glutenFreeStatus: String? = null,
    val allergenDataAvailable: Boolean = false,
    val traceDataAvailable: Boolean = false,
    val proteins: Double?,
    val carbohydrates: Double?,
    val fats: Double?,
    val kcal: Double?,
    // Timestamp for caching purposes
    val lastUpdated: Long,
    val isFavorite: Boolean = false
) {
    fun toDomainModel(): Product {
        return Product(
            barcode = barcode,
            name = name,
            ingredients = ingredients,
            allergens = if (allergens.isBlank()) emptyList() else allergens.split(","),
            traces = if (traces.isBlank()) emptyList() else traces.split(","),
            imageUrl = imageUrl,
            veganStatus = veganStatus.toDietCompatibility(),
            vegetarianStatus = vegetarianStatus.toDietCompatibility(),
            glutenFreeStatus = glutenFreeStatus.toDietCompatibility(),
            allergenDataAvailable = allergenDataAvailable,
            traceDataAvailable = traceDataAvailable,
            proteins = proteins,
            carbohydrates = carbohydrates,
            fats = fats,
            kcal = kcal,
            lastUpdated = lastUpdated,
            isFavorite = isFavorite
        )
    }
}

fun Product.toEntity(timestamp: Long): ProductEntity {
    return ProductEntity(
        barcode = barcode,
        name = name,
        ingredients = ingredients,
        allergens = allergens.joinToString(","),
        traces = traces.joinToString(","),
        imageUrl = imageUrl,
        legacyIsVegan = veganStatus == DietCompatibility.COMPATIBLE,
        legacyIsVegetarian = vegetarianStatus == DietCompatibility.COMPATIBLE,
        veganStatus = veganStatus.name,
        vegetarianStatus = vegetarianStatus.name,
        glutenFreeStatus = glutenFreeStatus.name,
        allergenDataAvailable = allergenDataAvailable,
        traceDataAvailable = traceDataAvailable,
        proteins = proteins,
        carbohydrates = carbohydrates,
        fats = fats,
        kcal = kcal,
        lastUpdated = timestamp,
        isFavorite = isFavorite
    )
}

private fun String?.toDietCompatibility(): DietCompatibility =
    runCatching { DietCompatibility.valueOf(this.orEmpty()) }
        .getOrDefault(DietCompatibility.UNKNOWN)
