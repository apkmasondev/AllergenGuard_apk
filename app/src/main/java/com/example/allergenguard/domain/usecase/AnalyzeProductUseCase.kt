package com.example.allergenguard.domain.usecase

import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.AllergenTagMatcher
import com.example.allergenguard.domain.model.Diet
import com.example.allergenguard.domain.model.DietCompatibility
import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.ProductDataCompleteness
import com.example.allergenguard.domain.model.SafetyStatus
import com.example.allergenguard.domain.model.UserProfile
import com.example.allergenguard.domain.model.dataCompleteness
import javax.inject.Inject

class AnalyzeProductUseCase @Inject constructor() {
    operator fun invoke(product: Product, userProfile: UserProfile): AnalysisResult {
        // Zderzenie alergenów produktu z profilem użytkownika.
        // Tagi z Open Food Facts bywają zlepione lub podane w innym języku, więc
        // dopasowanie idzie przez normalizujący matcher, a nie przez porównanie ciągów.
        val allergenMatch = AllergenTagMatcher.match(product.allergens, userProfile.allergens)
        val traceMatch = AllergenTagMatcher.match(product.traces, userProfile.allergens)
        val matchedAllergens = allergenMatch.matched
        val matchedTraces = traceMatch.matched

        val dietWarnings = mutableListOf<String>()
        val dataWarnings = mutableListOf<String>()

        if (userProfile.allergens.isNotEmpty() &&
            (!product.allergenDataAvailable || !product.traceDataAvailable)
        ) {
            dataWarnings += "Baza produktu nie zawiera kompletnej informacji o alergenach i ich śladach."
        }

        // Tag, którego nie potrafimy przypisać do żadnego alergenu, to nadal deklarowany
        // alergen — milczące potraktowanie go jako nieszkodliwego byłoby fałszywym negatywem.
        val unrecognizedTags = (allergenMatch.unrecognized + traceMatch.unrecognized).distinct()
        if (userProfile.allergens.isNotEmpty() && unrecognizedTags.isNotEmpty()) {
            dataWarnings += "Produkt zawiera oznaczenia alergenów, których nie udało się " +
                "jednoznacznie rozpoznać: ${unrecognizedTags.joinToString()}. Sprawdź etykietę."
        }

        when (userProfile.diet) {
            Diet.VEGAN -> product.veganStatus.addDietResult(
                dietWarnings,
                dataWarnings,
                "Produkt jest oznaczony jako niewegański.",
                "Brak wiarygodnej informacji, czy produkt jest wegański."
            )
            Diet.VEGETARIAN -> product.vegetarianStatus.addDietResult(
                dietWarnings,
                dataWarnings,
                "Produkt jest oznaczony jako niewegetariański.",
                "Brak wiarygodnej informacji, czy produkt jest wegetariański."
            )
            Diet.GLUTEN_FREE -> product.glutenFreeStatus.addDietResult(
                dietWarnings,
                dataWarnings,
                "Produkt nie jest zgodny z dietą bezglutenową.",
                "Brak wiarygodnej informacji, czy produkt jest bezglutenowy."
            )
            Diet.NONE -> Unit
        }

        // Evaluate overall status
        val status = when {
            matchedAllergens.isNotEmpty() || dietWarnings.isNotEmpty() -> SafetyStatus.DANGER
            matchedTraces.isNotEmpty() -> SafetyStatus.WARNING
            dataWarnings.isNotEmpty() ||
                (product.ingredients.isBlank() &&
                    product.allergens.isEmpty() &&
                    product.traces.isEmpty()) -> SafetyStatus.UNKNOWN
            else -> SafetyStatus.SAFE
        }

        val message = when (status) {
            SafetyStatus.DANGER -> "Wykryto składnik niezgodny z Twoim profilem."
            SafetyStatus.WARNING -> "Produkt może zawierać śladowe ilości wskazanego alergenu."
            SafetyStatus.SAFE -> "Nie wykryto zagrożeń wskazanych w profilu. Zawsze sprawdź etykietę produktu."
            SafetyStatus.UNKNOWN -> "Dane są zbyt niepełne, aby rzetelnie ocenić produkt."
        }

        return AnalysisResult(
            status = status,
            message = message,
            matchedAllergens = matchedAllergens,
            matchedTraces = matchedTraces,
            dietWarnings = dietWarnings,
            dataWarnings = dataWarnings.distinct(),
            dataCompleteness = product.dataCompleteness(userProfile.diet)
        )
    }
}

data class AnalysisResult(
    val status: SafetyStatus,
    val message: String,
    val matchedAllergens: List<Allergen>,
    val matchedTraces: List<Allergen>,
    val dietWarnings: List<String> = emptyList(),
    val dataWarnings: List<String> = emptyList(),
    val dataCompleteness: ProductDataCompleteness
)

private fun DietCompatibility.addDietResult(
    dietWarnings: MutableList<String>,
    dataWarnings: MutableList<String>,
    incompatibleMessage: String,
    unknownMessage: String
) {
    when (this) {
        DietCompatibility.COMPATIBLE -> Unit
        DietCompatibility.INCOMPATIBLE -> dietWarnings += incompatibleMessage
        DietCompatibility.UNKNOWN -> dataWarnings += unknownMessage
    }
}
