package ua.chnu.kmp.data.products

import ua.chnu.kmp.data.common.NetworkResult
import ua.chnu.kmp.domain.common.ApiException
import ua.chnu.kmp.domain.products.ProductsRepository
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
