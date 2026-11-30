package ua.chnu.kmp.domain.products

import ua.chnu.kmp.domain.products.model.ProductsPage

class GetProductsPageUseCase(
    private val repository: ProductsRepository,
) {
    suspend operator fun invoke(page: Int, pageSize: Int): Result<ProductsPage> =
        repository.getProductsPage(page, pageSize)
}
