package ua.chnu.kmp.domain.products.model

data class CatalogProduct(
    val id: Long,
    val sku: String,
    val name: String,
    val productType: String,
    val brandId: Long,
    val brandName: String?,
    val basePrice: Double,
    val stock: Int,
    val isCustomizable: Boolean,
    val isActive: Boolean,
)

data class ProductsPage(
    val items: List<CatalogProduct>,
    val totalCount: Int,
    val page: Int,
    val hasNext: Boolean,
)
