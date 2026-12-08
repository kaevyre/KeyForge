package ua.chnu.kmp.data.products

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.domain.products.model.ProductsPage

class ProductMappersTest {

    @Test
    fun productDto_mapsEveryField() {
        val dto = ProductDto(
            id = 7,
            sku = "KC-Q1",
            name = "Keychron Q1",
            productType = "keyboard",
            brandId = 3,
            brandName = "Keychron",
            basePrice = 7999.5,
            stock = 4,
            isCustomizable = true,
            isActive = false,
        )

        assertEquals(
            CatalogProduct(
                id = 7,
                sku = "KC-Q1",
                name = "Keychron Q1",
                productType = "keyboard",
                brandId = 3,
                brandName = "Keychron",
                basePrice = 7999.5,
                stock = 4,
                isCustomizable = true,
                isActive = false,
            ),
            dto.toDomain(),
        )
    }

    @Test
    fun productDto_withDefaults_keepsDefaultsAndNullBrand() {
        val product = ProductDto(id = 1).toDomain()

        assertEquals("", product.name)
        assertEquals(0.0, product.basePrice)
        assertNull(product.brandName)
        assertTrue(product.isActive)
    }

    @Test
    fun pagedDto_mapsPageInfoAndAllItems() {
        val dto = PagedProductsDto(
            items = listOf(ProductDto(id = 1, name = "A"), ProductDto(id = 2, name = "B")),
            totalCount = 42,
            page = 3,
            pageSize = 2,
            totalPages = 21,
            hasNext = true,
        )

        val page: ProductsPage = dto.toDomain()

        assertEquals(listOf(1L, 2L), page.items.map { it.id })
        assertEquals(listOf("A", "B"), page.items.map { it.name })
        assertEquals(42, page.totalCount)
        assertEquals(3, page.page)
        assertTrue(page.hasNext)
    }

    @Test
    fun pagedDto_empty_givesEmptyPage() {
        val page = PagedProductsDto().toDomain()

        assertTrue(page.items.isEmpty())
        assertEquals(false, page.hasNext)
    }
}
