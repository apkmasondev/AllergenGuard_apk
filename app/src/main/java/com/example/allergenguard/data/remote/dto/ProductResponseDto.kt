package com.example.allergenguard.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductResponseDto(
    @SerialName("code")
    val code: String? = null,
    @SerialName("status")
    val status: Int? = null,
    @SerialName("status_verbose")
    val statusVerbose: String? = null,
    @SerialName("product")
    val product: ProductDto? = null
)

@Serializable
data class ProductDto(
    @SerialName("product_name")
    val productName: String? = null,
    
    @SerialName("ingredients_text")
    val ingredientsText: String? = null,
    
    @SerialName("allergens_tags")
    val allergensTags: List<String>? = null,
    
    @SerialName("traces_tags")
    val tracesTags: List<String>? = null,

    @SerialName("ingredients_analysis_tags")
    val ingredientsAnalysisTags: List<String>? = null,

    @SerialName("labels_tags")
    val labelsTags: List<String>? = null,
    
    @SerialName("image_url")
    val imageUrl: String? = null,
    
    @SerialName("nutriments")
    val nutriments: NutrimentsDto? = null
)

@Serializable
data class NutrimentsDto(
    @SerialName("proteins_100g")
    val proteins100g: Double? = null,
    @SerialName("carbohydrates_100g")
    val carbohydrates100g: Double? = null,
    @SerialName("fat_100g")
    val fat100g: Double? = null,
    @SerialName("energy-kcal_100g")
    val energyKcal100g: Double? = null
)
