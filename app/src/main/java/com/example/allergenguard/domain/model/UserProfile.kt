package com.example.allergenguard.domain.model

data class UserProfile(
    val allergens: List<Allergen> = emptyList(),
    val diet: Diet = Diet.NONE,
    val onboardingCompleted: Boolean = false,
    val dailyCalories: Int = DEFAULT_DAILY_CALORIES
) {
    companion object {
        const val MIN_DAILY_CALORIES = 1_000
        const val MAX_DAILY_CALORIES = 4_000
        const val DEFAULT_DAILY_CALORIES = 2_000

        fun normalizeDailyCalories(value: Int): Int = value.coerceIn(
            MIN_DAILY_CALORIES,
            MAX_DAILY_CALORIES
        )
    }
}
