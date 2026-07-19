package com.example.allergenguard.data.repository

import com.example.allergenguard.data.remote.dto.ProductDto
import com.example.allergenguard.data.remote.dto.ProductResponseDto
import com.example.allergenguard.domain.model.DietCompatibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductMappingTest {
    @Test
    fun `maps diet analysis tags and data availability`() {
        val response = ProductResponseDto(
            status = 1,
            product = ProductDto(
                productName = "Test",
                allergensTags = emptyList(),
                tracesTags = emptyList(),
                ingredientsAnalysisTags = listOf("en:vegan", "en:vegetarian"),
                labelsTags = listOf("en:gluten-free")
            )
        )

        val product = response.toEntity("123", 1L).toDomainModel()

        assertEquals(DietCompatibility.COMPATIBLE, product.veganStatus)
        assertEquals(DietCompatibility.COMPATIBLE, product.vegetarianStatus)
        assertEquals(DietCompatibility.COMPATIBLE, product.glutenFreeStatus)
        assertTrue(product.allergenDataAvailable)
        assertTrue(product.traceDataAvailable)
    }

    @Test
    fun `missing diet tags remain UNKNOWN`() {
        val response = ProductResponseDto(
            status = 1,
            product = ProductDto(productName = "Test")
        )

        val product = response.toEntity("123", 1L).toDomainModel()

        assertEquals(DietCompatibility.UNKNOWN, product.veganStatus)
        assertEquals(DietCompatibility.UNKNOWN, product.vegetarianStatus)
        assertEquals(DietCompatibility.UNKNOWN, product.glutenFreeStatus)
    }
}
