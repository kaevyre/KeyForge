package ua.chnu.kmp.data.saved

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ua.chnu.kmp.data.local.dao.BrandDao
import ua.chnu.kmp.data.local.dao.ProductNoteDao
import ua.chnu.kmp.data.local.dao.SavedProductDao
import ua.chnu.kmp.data.local.entity.BrandEntity
import ua.chnu.kmp.data.local.entity.ProductNoteEntity
import ua.chnu.kmp.data.local.entity.SavedProductEntity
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
            saved.map { (product, note) ->
                SavedProduct(
                    id = product.id,
                    sku = product.sku,
                    name = product.name,
                    productType = product.productType,
                    brandName = brandNames[product.brandId] ?: UNKNOWN_BRAND,
                    basePrice = product.basePrice,
                    stock = product.stockQuantity,
                    isCustomizable = product.isCustomizable,
                    isActive = product.isActive,
                    savedAt = product.savedAt,
                    noteTitle = note?.title,
                    noteBody = note?.body,
                )
            }
        }

    override fun observeBrands(): Flow<List<SavedBrand>> =
        brandDao.observeBrandsWithProducts().map { list ->
            list.filter { it.products.isNotEmpty() }
                .map { SavedBrand(id = it.brand.id, name = it.brand.name, productCount = it.products.size) }
        }

    override suspend fun toggle(product: CatalogProduct): Boolean =
        if (productDao.exists(product.id)) {
            remove(product.id)
            false
        } else {
            // Спочатку батьківський запис (brands), потім дочірній (saved_products) — через FK.
            brandDao.insert(BrandEntity(id = product.brandId, name = product.brandName ?: UNKNOWN_BRAND))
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
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            noteDao.deleteById(productId)
        } else {
            // Те саме правило, що й у MIGRATION_3_4: перший рядок — заголовок, решта — текст
            val title = trimmed.substringBefore('\n').trim()
            val body = trimmed.substringAfter('\n', missingDelimiterValue = "").trim().ifEmpty { null }
            noteDao.insert(ProductNoteEntity(productId = productId, title = title, body = body, updatedAt = now()))
        }
    }

    private fun CatalogProduct.toEntity(savedAt: Long) = SavedProductEntity(
        id = id,
        sku = sku,
        name = name,
        productType = productType,
        brandId = brandId,
        basePrice = basePrice,
        stockQuantity = stock,
        isCustomizable = isCustomizable,
        savedAt = savedAt,
        isActive = isActive,
    )

    @OptIn(ExperimentalTime::class)
    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val UNKNOWN_BRAND = "—"
    }
}
