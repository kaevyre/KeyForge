package ua.chnu.kmp.data.products

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.Serializable
import ua.chnu.kmp.data.common.ApiConfig
import ua.chnu.kmp.data.common.NetworkResult
import ua.chnu.kmp.data.common.safeRequest

@Serializable
internal data class ProductDto(
    val id: Long,
    val sku: String = "",
    val name: String = "",
    val productType: String = "",
    val brandId: Long = 0,
    val brandName: String? = null,
    val basePrice: Double = 0.0,
    val stock: Int = 0,
    val isCustomizable: Boolean = false,
    val isActive: Boolean = true,
)

@Serializable
internal data class PagedProductsDto(
    val items: List<ProductDto> = emptyList(),
    val totalCount: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 20,
    val totalPages: Int = 0,
    val hasNext: Boolean = false,
)

internal class ProductsApi(
    private val client: HttpClient,
) {

    suspend fun getItems(page: Int, size: Int): NetworkResult<PagedProductsDto> =
        client.safeRequest<PagedProductsDto> {
            get("${ApiConfig.baseUrl}/api/products") {
                parameter("page", page)
                parameter("pageSize", size)
                parameter("sortBy", "name")
            }
        }
}
