package com.example.allergenguard.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.Diet
import com.example.allergenguard.domain.model.UserProfile

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val allergens: String, // Comma-separated Allergen.name
    val diet: String, // Diet.name
    val onboardingCompleted: Boolean = false,
    val dailyCalories: Int = 2000
) {
    fun toDomainModel(): UserProfile {
        val parsedAllergens = if (allergens.isBlank()) {
            emptyList()
        } else {
            allergens.split(",").mapNotNull { name ->
                try { Allergen.valueOf(name) } catch (e: Exception) { null }
            }
        }

        val parsedDiet = try {
            Diet.valueOf(diet)
        } catch (e: Exception) {
            Diet.NONE
        }

        return UserProfile(
            allergens = parsedAllergens,
            diet = parsedDiet,
            onboardingCompleted = onboardingCompleted,
            dailyCalories = UserProfile.normalizeDailyCalories(dailyCalories)
        )
    }
}

fun UserProfile.toEntity(): UserProfileEntity {
    return UserProfileEntity(
        id = 1,
        allergens = allergens.joinToString(",") { it.name },
        diet = diet.name,
        onboardingCompleted = onboardingCompleted,
        dailyCalories = dailyCalories
    )
}
