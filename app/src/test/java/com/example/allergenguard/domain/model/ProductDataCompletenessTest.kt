package com.example.allergenguard.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductDataCompletenessTest {
    @Test
    fun `complete product requires all relevant Open Food Facts sections`() {
        val product = product(
            ingredients = "Water",
            allergenDataAvailable = true,
            traceDataAvailable = true,
            proteins = 1.0,
            carbohydrates = 2.0,
            fats = 3.0,
            kcal = 40.0
        )

        assertEquals(ProductDataCompleteness.COMPLETE, product.dataCompleteness())
    }

    @Test
    fun `missing one relevant section produces partial completeness`() {
        val product = product(
            ingredients = "Water",
            allergenDataAvailable = true,
            traceDataAvailable = false,
            proteins = 1.0,
            carbohydrates = 2.0,
            fats = 3.0,
            kcal = 40.0
        )

        assertEquals(ProductDataCompleteness.PARTIAL, product.dataCompleteness())
    }

    @Test
    fun `selected diet with unknown compatibility makes complete product partial`() {
        val product = product(
            ingredients = "Water",
            allergenDataAvailable = true,
            traceDataAvailable = true,
            proteins = 1.0,
            carbohydrates = 2.0,
            fats = 3.0,
            kcal = 40.0
        )

        listOf(Diet.VEGAN, Diet.VEGETARIAN, Diet.GLUTEN_FREE).forEach { diet ->
            assertEquals(ProductDataCompleteness.PARTIAL, product.dataCompleteness(diet))
        }
    }

    @Test
    fun `known compatibility for selected diet preserves complete status`() {
        val completeProduct = product(
            ingredients = "Water",
            allergenDataAvailable = true,
            traceDataAvailable = true,
            proteins = 1.0,
            carbohydrates = 2.0,
            fats = 3.0,
            kcal = 40.0
        )

        listOf(DietCompatibility.COMPATIBLE, DietCompatibility.INCOMPATIBLE).forEach { status ->
            assertEquals(
                ProductDataCompleteness.COMPLETE,
                completeProduct.copy(vegetarianStatus = status)
                    .dataCompleteness(Diet.VEGETARIAN)
            )
        }
    }

    @Test
    fun `known diet status does not hide limited product data`() {
        val product = product(ingredients = "Water")
            .copy(vegetarianStatus = DietCompatibility.COMPATIBLE)

        assertEquals(
            ProductDataCompleteness.LIMITED,
            product.dataCompleteness(Diet.VEGETARIAN)
        )
    }

    @Test
    fun `product with at most one relevant section has limited completeness`() {
        assertEquals(
            ProductDataCompleteness.LIMITED,
            product(ingredients = "Water").dataCompleteness()
        )
    }

    private fun product(
        ingredients: String = "",
        allergenDataAvailable: Boolean = false,
        traceDataAvailable: Boolean = false,
        proteins: Double? = null,
        carbohydrates: Double? = null,
        fats: Double? = null,
        kcal: Double? = null
    ) = Product(
        barcode = "123",
        name = "Test",
        ingredients = ingredients,
        allergens = emptyList(),
        traces = emptyList(),
        imageUrl = null,
        allergenDataAvailable = allergenDataAvailable,
        traceDataAvailable = traceDataAvailable,
        proteins = proteins,
        carbohydrates = carbohydrates,
        fats = fats,
        kcal = kcal
    )
}
