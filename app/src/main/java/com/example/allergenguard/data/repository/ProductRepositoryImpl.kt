package com.example.allergenguard.data.repository

import com.example.allergenguard.data.local.ProductDao
import com.example.allergenguard.data.local.ProductEntity
import com.example.allergenguard.data.remote.OpenFoodFactsApi
import com.example.allergenguard.data.remote.dto.ProductResponseDto
import com.example.allergenguard.domain.model.Allergen
import com.example.allergenguard.domain.model.AllergenTagMatcher
import com.example.allergenguard.domain.model.Product
import com.example.allergenguard.domain.model.DietCompatibility
import com.example.allergenguard.domain.repository.ProductRepository
import com.example.allergenguard.domain.common.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

class ProductRepositoryImpl @Inject constructor(
    private val api: OpenFoodFactsApi,
    private val dao: ProductDao
) : ProductRepository {

    override fun getProduct(barcode: String): Flow<Resource<Product>> = flow {
        emit(Resource.Loading())

        val localProduct = dao.getProduct(barcode).firstOrNull()
        if (localProduct != null) {
            emit(Resource.Loading(data = localProduct.toDomainModel()))
        }

        try {
            val response = api.getProductByBarcode(barcode)
            if (response.status == 1 && response.product != null) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    dao.insertProduct(
                        response.toEntity(
                            barcode = barcode,
                            timestamp = System.currentTimeMillis(),
                            isFavorite = dao.isFavorite(barcode) == true
                        )
                    )
                }
            } else {
                emit(Resource.Error("Produkt nie został znaleziony w bazie Open Food Facts.", data = localProduct?.toDomainModel()))
                return@flow
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            emit(Resource.Error("Brak połączenia z internetem.", data = localProduct?.toDomainModel()))
            return@flow
        } catch (e: HttpException) {
            emit(Resource.Error("Błąd serwera Open Food Facts.", data = localProduct?.toDomainModel()))
            return@flow
        } catch (e: SerializationException) {
            // Przy ograniczaniu ruchu Open Food Facts odpowiada stroną HTML ze statusem 200.
            // Bez tego przypadku użytkownik zobaczyłby surowy komunikat parsera.
            emit(
                Resource.Error(
                    "Nieoczekiwana odpowiedź serwera Open Food Facts. Spróbuj ponownie za chwilę.",
                    data = localProduct?.toDomainModel()
                )
            )
            return@flow
        } catch (e: Exception) {
            emit(
                Resource.Error(
                    "Wystąpił nieznany błąd podczas pobierania produktu.",
                    data = localProduct?.toDomainModel()
                )
            )
            return@flow
        }

        emitAll(dao.getProduct(barcode).map { entity ->
            if (entity != null) {
                Resource.Success(entity.toDomainModel())
            } else {
                Resource.Error("Błąd odczytu z bazy danych.")
            }
        })
    }

    override suspend fun setFavorite(barcode: String, isFavorite: Boolean) {
        dao.setFavorite(barcode, isFavorite)
    }
}

// Extension to map DTO directly to Entity
fun ProductResponseDto.toEntity(
    barcode: String,
    timestamp: Long,
    isFavorite: Boolean = false
): ProductEntity {
    val product = requireNotNull(product)
    val analysisTags = product.ingredientsAnalysisTags.orEmpty().map(String::lowercase)
    val allergenTags = product.allergensTags.orEmpty()
    val labelTags = product.labelsTags.orEmpty().map(String::lowercase)

    val veganStatus = analysisTags.toCompatibility("en:vegan", "en:non-vegan")
    val vegetarianStatus = analysisTags.toCompatibility("en:vegetarian", "en:non-vegetarian")
    // Gluten bywa opisany tagiem pochodnym (en:wheat, fr:avoine), więc rozpoznanie
    // idzie przez ten sam normalizator co analiza profilu, a nie przez porównanie ciągów.
    val containsGluten = AllergenTagMatcher
        .match(allergenTags, listOf(Allergen.GLUTEN))
        .matched
        .isNotEmpty()
    val glutenFreeStatus = when {
        containsGluten -> DietCompatibility.INCOMPATIBLE
        labelTags.contains("en:gluten-free") -> DietCompatibility.COMPATIBLE
        else -> DietCompatibility.UNKNOWN
    }

    return ProductEntity(
        barcode = barcode,
        name = product.productName ?: "Nieznany produkt",
        ingredients = product.ingredientsText.orEmpty(),
        allergens = allergenTags.joinToString(","),
        traces = product.tracesTags.orEmpty().joinToString(","),
        imageUrl = product.imageUrl,
        legacyIsVegan = veganStatus == DietCompatibility.COMPATIBLE,
        legacyIsVegetarian = vegetarianStatus == DietCompatibility.COMPATIBLE,
        veganStatus = veganStatus.name,
        vegetarianStatus = vegetarianStatus.name,
        glutenFreeStatus = glutenFreeStatus.name,
        allergenDataAvailable = hasAllergenData(product.allergensTags, product.ingredientsText),
        traceDataAvailable = hasAllergenData(product.tracesTags, product.ingredientsText),
        proteins = product.nutriments?.proteins100g,
        carbohydrates = product.nutriments?.carbohydrates100g,
        fats = product.nutriments?.fat100g,
        kcal = product.nutriments?.energyKcal100g,
        lastUpdated = timestamp,
        isFavorite = isFavorite
    )
}

/**
 * Czy lista tagów alergenów niesie realną informację.
 *
 * Open Food Facts prawie zawsze zwraca `allergens_tags`/`traces_tags` jako tablicę —
 * dla produktu bez wpisanych danych jest to pusta tablica, a nie `null`. Sprawdzanie
 * samego `!= null` uznawało więc „brak danych" za „brak alergenów" i pozwalało
 * wystawić status SAFE produktowi, o którym nic nie wiadomo.
 *
 * Pusta lista jest wiarygodna tylko wtedy, gdy rekord ma wpisany skład — bo to z niego
 * OFF wyprowadza alergeny. Bez składu pusta lista oznacza po prostu brak danych.
 */
private fun hasAllergenData(tags: List<String>?, ingredientsText: String?): Boolean {
    if (tags == null) return false
    return tags.isNotEmpty() || !ingredientsText.isNullOrBlank()
}

private fun List<String>.toCompatibility(
    compatibleTag: String,
    incompatibleTag: String
): DietCompatibility = when {
    contains(incompatibleTag) -> DietCompatibility.INCOMPATIBLE
    contains(compatibleTag) -> DietCompatibility.COMPATIBLE
    else -> DietCompatibility.UNKNOWN
}
