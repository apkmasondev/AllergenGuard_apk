package com.example.allergenguard.domain.model

data class Product(
    val barcode: String,
    val name: String,
    val ingredients: String,
    val allergens: List<String>,
    val traces: List<String>,
    val imageUrl: String?,
    val veganStatus: DietCompatibility = DietCompatibility.UNKNOWN,
    val vegetarianStatus: DietCompatibility = DietCompatibility.UNKNOWN,
    val glutenFreeStatus: DietCompatibility = DietCompatibility.UNKNOWN,
    val allergenDataAvailable: Boolean = false,
    val traceDataAvailable: Boolean = false,
    val proteins: Double? = null,
    val carbohydrates: Double? = null,
    val fats: Double? = null,
    val kcal: Double? = null,
    val lastUpdated: Long? = null,
    val isFavorite: Boolean = false
)

enum class ProductDataCompleteness {
    COMPLETE,
    PARTIAL,
    LIMITED
}

fun Product.dataCompleteness(requiredDiet: Diet = Diet.NONE): ProductDataCompleteness {
    val availableProductSections = listOf(
        ingredients.isNotBlank(),
        allergenDataAvailable,
        traceDataAvailable,
        listOf(proteins, carbohydrates, fats, kcal).all { it != null }
    ).count { it }

    val productCompleteness = when (availableProductSections) {
        4 -> ProductDataCompleteness.COMPLETE
        2, 3 -> ProductDataCompleteness.PARTIAL
        else -> ProductDataCompleteness.LIMITED
    }
    val selectedDietIsUnknown =
        requiredDiet.compatibilityFrom(this) == DietCompatibility.UNKNOWN

    return if (productCompleteness == ProductDataCompleteness.COMPLETE && selectedDietIsUnknown) {
        ProductDataCompleteness.PARTIAL
    } else {
        productCompleteness
    }
}

private fun Diet.compatibilityFrom(product: Product): DietCompatibility? = when (this) {
    Diet.NONE -> null
    Diet.VEGAN -> product.veganStatus
    Diet.VEGETARIAN -> product.vegetarianStatus
    Diet.GLUTEN_FREE -> product.glutenFreeStatus
}
