package ua.chnu.kmp.data.saved

import ua.chnu.kmp.data.local.entity.BrandEntity
import ua.chnu.kmp.data.local.entity.ProductNoteEntity
import ua.chnu.kmp.data.local.entity.SavedProductEntity
import ua.chnu.kmp.data.local.relation.BrandWithProducts
import ua.chnu.kmp.data.local.relation.SavedProductWithNote
import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.domain.saved.model.SavedBrand
import ua.chnu.kmp.domain.saved.model.SavedProduct

/** Назва, яку показуємо, якщо API не повернув бренд. */
internal const val UNKNOWN_BRAND = "—"

/** Товар із каталогу (мережа) -> рядок saved_products. */
internal fun CatalogProduct.toEntity(savedAt: Long): SavedProductEntity = SavedProductEntity(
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

/** Товар із каталогу -> рядок brands (батьківський запис для FK). */
internal fun CatalogProduct.toBrandEntity(): BrandEntity =
    BrandEntity(id = brandId, name = brandName?.takeIf { it.isNotBlank() } ?: UNKNOWN_BRAND)

/** Результат 1:1 запиту (товар + нотатка) -> доменна модель. */
internal fun SavedProductWithNote.toDomain(brandName: String): SavedProduct = SavedProduct(
    id = product.id,
    sku = product.sku,
    name = product.name,
    productType = product.productType,
    brandName = brandName,
    basePrice = product.basePrice,
    stock = product.stockQuantity,
    isCustomizable = product.isCustomizable,
    isActive = product.isActive,
    savedAt = product.savedAt,
    noteTitle = note?.title,
    noteBody = note?.body,
)

/** Результат 1:N запиту (бренд + товари) -> доменна модель. */
internal fun BrandWithProducts.toDomain(): SavedBrand =
    SavedBrand(id = brand.id, name = brand.name, productCount = products.size)

/**
 * Текст із діалогу -> рядок product_notes. Те саме правило, що й у MIGRATION_3_4:
 * перший рядок — заголовок, решта — текст (null, якщо порожньо). Порожній текст -> null (нотатку видалити).
 */
internal fun String.toNoteEntity(productId: Long, updatedAt: Long): ProductNoteEntity? {
    val trimmed = trim()
    if (trimmed.isEmpty()) return null
    val title = trimmed.substringBefore('\n').trim()
    val body = trimmed.substringAfter('\n', missingDelimiterValue = "").trim().ifEmpty { null }
    return ProductNoteEntity(productId = productId, title = title, body = body, updatedAt = updatedAt)
}
