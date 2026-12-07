package ua.chnu.kmp.domain.saved

import kotlinx.coroutines.flow.Flow
import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.domain.saved.model.SavedBrand
import ua.chnu.kmp.domain.saved.model.SavedProduct

class ObserveSavedIdsUseCase(private val repository: SavedProductsRepository) {
    operator fun invoke(): Flow<Set<Long>> = repository.observeSavedIds()
}

class ObserveSavedProductsUseCase(private val repository: SavedProductsRepository) {
    operator fun invoke(): Flow<List<SavedProduct>> = repository.observeSavedProducts()
}

class ObserveSavedBrandsUseCase(private val repository: SavedProductsRepository) {
    operator fun invoke(): Flow<List<SavedBrand>> = repository.observeBrands()
}

class ToggleSavedProductUseCase(private val repository: SavedProductsRepository) {
    suspend operator fun invoke(product: CatalogProduct): Boolean = repository.toggle(product)
}

class RemoveSavedProductUseCase(private val repository: SavedProductsRepository) {
    suspend operator fun invoke(productId: Long) = repository.remove(productId)
}

class UpdateProductNoteUseCase(private val repository: SavedProductsRepository) {
    suspend operator fun invoke(productId: Long, text: String) = repository.updateNote(productId, text)
}
