package com.example.allergenguard.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Przypadki oparte na odpowiedziach produkcyjnego API Open Food Facts.
 * Każdy z nich powodował wcześniej fałszywy negatyw przy dosłownym porównaniu tagów.
 */
class AllergenTagMatcherTest {

    @Test
    fun `canonical tags are matched`() {
        val result = AllergenTagMatcher.match(
            rawTags = listOf("en:milk", "en:nuts", "en:soybeans"),
            userAllergens = listOf(Allergen.MILK, Allergen.NUTS)
        )

        assertEquals(listOf(Allergen.MILK, Allergen.NUTS), result.matched)
        assertTrue(result.unrecognized.isEmpty())
    }

    @Test
    fun `glued traces string from barcode 4008400402222 is split and matched`() {
        // Prawdziwa wartość traces_tags dla tego produktu: jeden ciąg z separatorami U+001F.
        val us = 31.toChar().toString() // separator jednostki, dokładnie jak w odpowiedzi API
        val glued = "en:${us}en:${us}en:milk$us  ${us}en:nuts$us  ${us}en:soybeans$us"

        val result = AllergenTagMatcher.match(
            rawTags = listOf(glued),
            userAllergens = listOf(Allergen.MILK, Allergen.NUTS, Allergen.SOYBEANS)
        )

        assertEquals(
            listOf(Allergen.MILK, Allergen.NUTS, Allergen.SOYBEANS),
            result.matched
        )
        assertTrue(result.unrecognized.isEmpty())
    }

    @Test
    fun `localized tag fr avoine from barcode 3168930010265 is matched as gluten`() {
        val result = AllergenTagMatcher.match(
            rawTags = listOf("en:gluten", "en:nuts", "fr:avoine"),
            userAllergens = listOf(Allergen.GLUTEN)
        )

        assertEquals(listOf(Allergen.GLUTEN), result.matched)
        assertTrue(result.unrecognized.isEmpty())
    }

    @Test
    fun `taxonomy children are matched to their parent allergen`() {
        val result = AllergenTagMatcher.match(
            rawTags = listOf("en:hazelnut", "en:wheat", "en:cream", "en:shrimp"),
            userAllergens = listOf(
                Allergen.NUTS,
                Allergen.GLUTEN,
                Allergen.MILK,
                Allergen.CRUSTACEANS
            )
        )

        assertEquals(
            listOf(Allergen.NUTS, Allergen.GLUTEN, Allergen.MILK, Allergen.CRUSTACEANS),
            result.matched
        )
    }

    @Test
    fun `polish and diacritic tags are matched`() {
        val result = AllergenTagMatcher.match(
            rawTags = listOf("pl:mleko", "fr:céleri", "pl:łubin"),
            userAllergens = listOf(Allergen.MILK, Allergen.CELERY, Allergen.LUPIN)
        )

        assertEquals(
            listOf(Allergen.MILK, Allergen.CELERY, Allergen.LUPIN),
            result.matched
        )
    }

    @Test
    fun `allergens outside the profile are not reported as matches`() {
        val result = AllergenTagMatcher.match(
            rawTags = listOf("en:milk", "en:gluten"),
            userAllergens = listOf(Allergen.PEANUTS)
        )

        assertTrue(result.matched.isEmpty())
        assertTrue(result.unrecognized.isEmpty())
    }

    @Test
    fun `unknown tag is reported as unrecognized instead of being ignored`() {
        val result = AllergenTagMatcher.match(
            rawTags = listOf("en:milk", "xx:zupelnie-nowy-alergen"),
            userAllergens = listOf(Allergen.MILK)
        )

        assertEquals(listOf(Allergen.MILK), result.matched)
        assertEquals(listOf("zupelnie-nowy-alergen"), result.unrecognized)
    }

    @Test
    fun `empty and separator-only input yields nothing`() {
        val result = AllergenTagMatcher.match(
            rawTags = listOf("", "   ", "en:", ""),
            userAllergens = listOf(Allergen.MILK)
        )

        assertTrue(result.matched.isEmpty())
        assertTrue(result.unrecognized.isEmpty())
    }

    @Test
    fun `duplicate tags are reported once`() {
        val result = AllergenTagMatcher.match(
            rawTags = listOf("en:milk", "en:lait", "pl:mleko", "en:cream"),
            userAllergens = listOf(Allergen.MILK)
        )

        assertEquals(listOf(Allergen.MILK), result.matched)
    }
}
