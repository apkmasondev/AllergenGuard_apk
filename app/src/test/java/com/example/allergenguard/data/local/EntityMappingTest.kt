package com.example.allergenguard.data.local

import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.Diet
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntityMappingTest {
    @Test
    fun `user profile completion flag survives entity mapping`() {
        val profile = UserProfile(
            allergens = listOf(Allergen.MILK),
            diet = Diet.VEGAN,
            onboardingCompleted = true,
            dailyCalories = 2_400
        )

        val restored = profile.toEntity().toDomainModel()

        assertEquals(profile, restored)
    }

    @Test
    fun `invalid calorie target is normalized while reading entity`() {
        val entity = UserProfileEntity(
            allergens = "",
            diet = Diet.NONE.name,
            dailyCalories = 0
        )

        assertEquals(UserProfile.MIN_DAILY_CALORIES, entity.toDomainModel().dailyCalories)
    }

    @Test
    fun `invalid history status maps to UNKNOWN`() {
        val entry = ScanHistoryEntity(
            barcode = "123",
            productName = "Test",
            imageUrl = null,
            status = "INVALID",
            scannedAt = 1L
        ).toDomainModel()

        assertEquals(SafetyStatus.UNKNOWN, entry.status)
        assertTrue(entry.id == 0L)
    }

    @Test
    fun `favorite flag survives product entity mapping`() {
        val product = com.example.allergenguard.domain.model.Product(
            barcode = "123",
            name = "Test",
            ingredients = "Water",
            allergens = emptyList(),
            traces = emptyList(),
            imageUrl = null,
            isFavorite = true
        )

        val restored = product.toEntity(timestamp = 10L).toDomainModel()

        assertTrue(restored.isFavorite)
    }
}
