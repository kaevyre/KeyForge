package ua.chnu.kmp.data.saved

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ua.chnu.kmp.data.local.dao.BrandDao
import ua.chnu.kmp.data.local.dao.ProductNoteDao
import ua.chnu.kmp.data.local.dao.SavedProductDao
import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.domain.saved.SavedProductsRepository
import ua.chnu.kmp.domain.saved.model.SavedBrand
import ua.chnu.kmp.domain.saved.model.SavedProduct

internal class RoomSavedProductsRepository(
    private val brandDao: BrandDao,
    private val productDao: SavedProductDao,
    private val noteDao: ProductNoteDao,
) : SavedProductsRepository {

    override fun observeSavedIds(): Flow<Set<Long>> =
        productDao.observeSavedIds().map { it.toSet() }

    override fun observeSavedProducts(): Flow<List<SavedProduct>> =
        combine(productDao.observeSavedWithNote(), brandDao.observeAll()) { saved, brands ->
            val brandNames = brands.associate { it.id to it.name }
            saved.map { it.toDomain(brandName = brandNames[it.product.brandId] ?: UNKNOWN_BRAND) }
        }

    override fun observeBrands(): Flow<List<SavedBrand>> =
        brandDao.observeBrandsWithProducts().map { list ->
            list.filter { it.products.isNotEmpty() }.map { it.toDomain() }
        }

    override suspend fun toggle(product: CatalogProduct): Boolean =
        if (productDao.exists(product.id)) {
            remove(product.id)
            false
        } else {
            // Спочатку батьківський запис (brands), потім дочірній (saved_products) — через FK.
            brandDao.insert(product.toBrandEntity())
            productDao.insert(product.toEntity(savedAt = now()))
            true
        }

    override suspend fun remove(productId: Long) {
        // Порядок важливий через зовнішні ключі: нотатка -> товар -> «осиротілі» бренди.
        noteDao.deleteById(productId)
        productDao.deleteById(productId)
        brandDao.deleteOrphans()
    }

    override suspend fun updateNote(productId: Long, text: String) {
        val note = text.toNoteEntity(productId = productId, updatedAt = now())
        if (note == null) noteDao.deleteById(productId) else noteDao.insert(note)
    }

    @OptIn(ExperimentalTime::class)
    private fun now(): Long = Clock.System.now().toEpochMilliseconds()
}
