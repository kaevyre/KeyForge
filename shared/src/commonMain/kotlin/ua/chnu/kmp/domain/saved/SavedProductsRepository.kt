package ua.chnu.kmp.domain.saved

import kotlinx.coroutines.flow.Flow
import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.domain.saved.model.SavedBrand
import ua.chnu.kmp.domain.saved.model.SavedProduct

interface SavedProductsRepository {
    fun observeSavedIds(): Flow<Set<Long>>
    fun observeSavedProducts(): Flow<List<SavedProduct>>
    fun observeBrands(): Flow<List<SavedBrand>>

    /** Зберігає товар, якщо його ще немає, інакше — видаляє. Повертає `true`, якщо товар тепер збережено. */
    suspend fun toggle(product: CatalogProduct): Boolean
    suspend fun remove(productId: Long)
    suspend fun updateNote(productId: Long, text: String)
}
