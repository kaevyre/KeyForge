package ua.chnu.kmp.domain.products

import ua.chnu.kmp.domain.products.model.ProductsPage

interface ProductsRepository {
    suspend fun getProductsPage(page: Int, pageSize: Int): Result<ProductsPage>
}
