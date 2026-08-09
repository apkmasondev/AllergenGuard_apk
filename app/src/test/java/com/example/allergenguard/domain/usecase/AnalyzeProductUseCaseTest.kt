package com.example.allergenguard.domain.usecase

import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.Diet
import com.example.allergenguard.domain.model.DietCompatibility
import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.ProductDataCompleteness
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AnalyzeProductUseCaseTest {

    private lateinit var analyzeProductUseCase: AnalyzeProductUseCase

    @Before
    fun setUp() {
        analyzeProductUseCase = AnalyzeProductUseCase()
    }

    @Test
    fun `when product contains allergen, return DANGER status`() {
        // Arrange
        val product = Product(
            barcode = "123",
            name = "Test Product",
            ingredients = "Milk, Sugar",
            allergens = listOf("en:milk"),
            traces = emptyList(),
            imageUrl = null,
            veganStatus = DietCompatibility.INCOMPATIBLE,
            vegetarianStatus = DietCompatibility.COMPATIBLE,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )
        val profile = UserProfile(
            allergens = listOf(Allergen.MILK),
            diet = Diet.NONE
        )

        // Act
        val result = analyzeProductUseCase(product, profile)

        // Assert
        assertEquals(SafetyStatus.DANGER, result.status)
        assertTrue(result.matchedAllergens.contains(Allergen.MILK))
        assertTrue(result.dietWarnings.isEmpty())
    }

    @Test
    fun `when product has trace of allergen, return WARNING status`() {
        // Arrange
        val product = Product(
            barcode = "123",
            name = "Test Product",
            ingredients = "Sugar",
            allergens = emptyList(),
            traces = listOf("en:nuts"),
            imageUrl = null,
            veganStatus = DietCompatibility.COMPATIBLE,
            vegetarianStatus = DietCompatibility.COMPATIBLE,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )
        val profile = UserProfile(
            allergens = listOf(Allergen.NUTS),
            diet = Diet.NONE
        )

        // Act
        val result = analyzeProductUseCase(product, profile)

        // Assert
        assertEquals(SafetyStatus.WARNING, result.status)
        assertTrue(result.matchedTraces.contains(Allergen.NUTS))
        assertTrue(result.matchedAllergens.isEmpty())
        assertTrue(result.dietWarnings.isEmpty())
    }

    @Test
    fun `when product is safe, return SAFE status`() {
        // Arrange
        val product = Product(
            barcode = "123",
            name = "Test Product",
            ingredients = "Water",
            allergens = emptyList(),
            traces = emptyList(),
            imageUrl = null,
            veganStatus = DietCompatibility.COMPATIBLE,
            vegetarianStatus = DietCompatibility.COMPATIBLE,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )
        val profile = UserProfile(
            allergens = listOf(Allergen.MILK),
            diet = Diet.NONE
        )

        // Act
        val result = analyzeProductUseCase(product, profile)

        // Assert
        assertEquals(SafetyStatus.SAFE, result.status)
        assertTrue(result.matchedAllergens.isEmpty())
        assertTrue(result.matchedTraces.isEmpty())
        assertTrue(result.dietWarnings.isEmpty())
    }

    @Test
    fun `when data is missing, return UNKNOWN status as default`() {
        // Arrange
        val product = Product(
            barcode = "123",
            name = "Test Product",
            ingredients = "",
            allergens = emptyList(),
            traces = emptyList(),
            imageUrl = null,
            veganStatus = DietCompatibility.UNKNOWN,
            vegetarianStatus = DietCompatibility.UNKNOWN
        )
        val profile = UserProfile(
            allergens = listOf(Allergen.MILK),
            diet = Diet.NONE
        )

        // Act
        val result = analyzeProductUseCase(product, profile)

        // Assert
        assertEquals(SafetyStatus.UNKNOWN, result.status)
        assertTrue(result.dietWarnings.isEmpty()) 
    }
    
    @Test
    fun `when user is vegan and product is not vegan, return DANGER status`() {
        // Arrange
        val product = Product(
            barcode = "123",
            name = "Milk Chocolate",
            ingredients = "Milk, Cocoa",
            allergens = emptyList(),
            traces = emptyList(),
            imageUrl = null,
            veganStatus = DietCompatibility.INCOMPATIBLE,
            vegetarianStatus = DietCompatibility.COMPATIBLE,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )
        val profile = UserProfile(
            allergens = emptyList(),
            diet = Diet.VEGAN
        )

        // Act
        val result = analyzeProductUseCase(product, profile)

        // Assert
        assertEquals(SafetyStatus.DANGER, result.status)
        assertTrue(result.matchedAllergens.isEmpty())
        assertTrue(result.matchedTraces.isEmpty())
        assertTrue(result.dietWarnings.contains("Produkt jest oznaczony jako niewegański."))
    }

    @Test
    fun `when vegan status is unavailable, return UNKNOWN instead of DANGER`() {
        val product = Product(
            barcode = "123",
            name = "Test",
            ingredients = "Water",
            allergens = emptyList(),
            traces = emptyList(),
            imageUrl = null,
            veganStatus = DietCompatibility.UNKNOWN,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )

        val result = analyzeProductUseCase(product, UserProfile(diet = Diet.VEGAN))

        assertEquals(SafetyStatus.UNKNOWN, result.status)
        assertTrue(result.dietWarnings.isEmpty())
        assertTrue(result.dataWarnings.isNotEmpty())
    }

    @Test
    fun `unknown vegetarian status lowers otherwise complete data to partial`() {
        val product = Product(
            barcode = "123",
            name = "Test",
            ingredients = "Water",
            allergens = emptyList(),
            traces = emptyList(),
            imageUrl = null,
            vegetarianStatus = DietCompatibility.UNKNOWN,
            allergenDataAvailable = true,
            traceDataAvailable = true,
            proteins = 1.0,
            carbohydrates = 2.0,
            fats = 3.0,
            kcal = 40.0
        )

        val result = analyzeProductUseCase(product, UserProfile(diet = Diet.VEGETARIAN))

        assertEquals(SafetyStatus.UNKNOWN, result.status)
        assertEquals(ProductDataCompleteness.PARTIAL, result.dataCompleteness)
        assertTrue(
            result.dataWarnings.contains(
                "Brak wiarygodnej informacji, czy produkt jest wegetariański."
            )
        )
    }

    @Test
    fun `glued trace tags from a real product still raise a WARNING`() {
        // traces_tags dla kodu 4008400402222 przychodzi jako jeden ciag z separatorami U+001F.
        val us = 31.toChar().toString()
        val product = Product(
            barcode = "4008400402222",
            name = "Nutella",
            ingredients = "Cukier, olej palmowy, orzechy laskowe",
            allergens = listOf("en:milk", "en:nuts", "en:soybeans"),
            traces = listOf("en:${us}en:${us}en:milk$us  ${us}en:nuts$us  ${us}en:soybeans$us"),
            imageUrl = null,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )
        val profile = UserProfile(allergens = listOf(Allergen.MILK), diet = Diet.NONE)

        val result = analyzeProductUseCase(product, profile)

        assertEquals(SafetyStatus.DANGER, result.status)
        assertTrue(result.matchedTraces.contains(Allergen.MILK))
    }

    @Test
    fun `unrecognized allergen tag downgrades the result to UNKNOWN instead of SAFE`() {
        val product = Product(
            barcode = "123",
            name = "Test",
            ingredients = "Platki zbozowe",
            allergens = listOf("xx:nieznany-alergen"),
            traces = emptyList(),
            imageUrl = null,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )
        val profile = UserProfile(allergens = listOf(Allergen.MILK), diet = Diet.NONE)

        val result = analyzeProductUseCase(product, profile)

        assertEquals(SafetyStatus.UNKNOWN, result.status)
        assertTrue(result.matchedAllergens.isEmpty())
        assertTrue(result.dataWarnings.any { it.contains("nieznany-alergen") })
    }

    @Test
    fun `when gluten free diet and product contains gluten, return DANGER`() {
        val product = Product(
            barcode = "123",
            name = "Test",
            ingredients = "Wheat flour",
            allergens = listOf("en:gluten"),
            traces = emptyList(),
            imageUrl = null,
            glutenFreeStatus = DietCompatibility.INCOMPATIBLE,
            allergenDataAvailable = true,
            traceDataAvailable = true
        )

        val result = analyzeProductUseCase(product, UserProfile(diet = Diet.GLUTEN_FREE))

        assertEquals(SafetyStatus.DANGER, result.status)
        assertTrue(result.dietWarnings.isNotEmpty())
    }
}
