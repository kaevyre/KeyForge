package ua.chnu.kmp.data.products

import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.domain.products.model.ProductsPage

/** DTO з `/api/products` -> доменна модель. Винесено окремо, щоб покрити unit-тестами (lab 11). */
internal fun PagedProductsDto.toDomain(): ProductsPage = ProductsPage(
    items = items.map { it.toDomain() },
    totalCount = totalCount,
    page = page,
    hasNext = hasNext,
)

internal fun ProductDto.toDomain(): CatalogProduct = CatalogProduct(
    id = id,
    sku = sku,
    name = name,
    productType = productType,
    brandId = brandId,
    brandName = brandName,
    basePrice = basePrice,
    stock = stock,
    isCustomizable = isCustomizable,
    isActive = isActive,
)
