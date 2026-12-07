package ua.chnu.kmp.data.products

import ua.chnu.kmp.data.common.NetworkResult
import ua.chnu.kmp.domain.common.ApiException
import ua.chnu.kmp.domain.products.ProductsRepository
import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.domain.products.model.ProductsPage

internal class ProductsRepositoryImpl(
    private val api: ProductsApi,
) : ProductsRepository {

    override suspend fun getProductsPage(page: Int, pageSize: Int): Result<ProductsPage> =
        when (val result = api.getItems(page, pageSize)) {
            is NetworkResult.Success -> Result.success(result.data.toDomain())
            is NetworkResult.Failure -> Result.failure(ApiException(result.errorMessage, result.code))
        }
}

private fun PagedProductsDto.toDomain() = ProductsPage(
    items = items.map { it.toDomain() },
    totalCount = totalCount,
    page = page,
    hasNext = hasNext,
)

private fun ProductDto.toDomain() = CatalogProduct(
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
