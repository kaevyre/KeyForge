package ua.chnu.kmp.data.saved

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import ua.chnu.kmp.data.local.entity.BrandEntity
import ua.chnu.kmp.data.local.entity.ProductNoteEntity
import ua.chnu.kmp.data.local.entity.SavedProductEntity
import ua.chnu.kmp.data.local.relation.BrandWithProducts
import ua.chnu.kmp.data.local.relation.SavedProductWithNote
import ua.chnu.kmp.domain.saved.model.SavedBrand
import ua.chnu.kmp.testutil.catalogProduct

class SavedProductMappersTest {

    private val entity = SavedProductEntity(
        id = 10,
        sku = "KC-Q1",
        name = "Keychron Q1",
        productType = "keyboard",
        brandId = 1,
        basePrice = 7999.0,
        stockQuantity = 5,
        isCustomizable = true,
        savedAt = 100,
        isActive = false,
    )

    @Test
    fun catalogProduct_toEntity_copiesFieldsAndSavedAt() {
        val product = catalogProduct(id = 10, name = "Keychron Q1", brandId = 1, stock = 5, isActive = false)
            .copy(sku = "KC-Q1", productType = "keyboard", basePrice = 7999.0, isCustomizable = true)

        assertEquals(entity, product.toEntity(savedAt = 100))
    }

    @Test
    fun catalogProduct_toBrandEntity_usesBrandName() {
        assertEquals(BrandEntity(id = 3, name = "Razer"), catalogProduct(brandId = 3, brandName = "Razer").toBrandEntity())
    }

    @Test
    fun catalogProduct_toBrandEntity_withoutName_usesPlaceholder() {
        assertEquals(UNKNOWN_BRAND, catalogProduct(brandName = null).toBrandEntity().name)
        assertEquals(UNKNOWN_BRAND, catalogProduct(brandName = "  ").toBrandEntity().name)
    }

    @Test
    fun productWithNote_toDomain_mapsProductAndNote() {
        val note = ProductNoteEntity(productId = 10, title = "Подарунок", body = "до п'ятниці", updatedAt = 300)

        val saved = SavedProductWithNote(entity, note).toDomain(brandName = "Keychron")

        assertEquals(10, saved.id)
        assertEquals("Keychron", saved.brandName)
        assertEquals(5, saved.stock)
        assertEquals(false, saved.isActive)
        assertEquals(100, saved.savedAt)
        assertEquals("Подарунок", saved.noteTitle)
        assertEquals("до п'ятниці", saved.noteBody)
        assertEquals("Подарунок\nдо п'ятниці", saved.note)
    }

    @Test
    fun productWithoutNote_toDomain_hasNullNote() {
        val saved = SavedProductWithNote(entity, note = null).toDomain(brandName = "Keychron")

        assertNull(saved.noteTitle)
        assertNull(saved.noteBody)
        assertNull(saved.note)
    }

    @Test
    fun brandWithProducts_toDomain_countsProducts() {
        val relation = BrandWithProducts(
            brand = BrandEntity(id = 1, name = "Keychron"),
            products = listOf(entity, entity.copy(id = 11)),
        )

        assertEquals(SavedBrand(id = 1, name = "Keychron", productCount = 2), relation.toDomain())
    }

    @Test
    fun noteText_singleLine_becomesTitleOnly() {
        assertEquals(
            ProductNoteEntity(productId = 10, title = "Без підсвітки", body = null, updatedAt = 5),
            "  Без підсвітки  ".toNoteEntity(productId = 10, updatedAt = 5),
        )
    }

    @Test
    fun noteText_multiLine_splitsIntoTitleAndBody() {
        val note = "Подарунок\n  взяти з box\nдо п'ятниці \n".toNoteEntity(productId = 10, updatedAt = 5)

        assertEquals("Подарунок", note?.title)
        assertEquals("взяти з box\nдо п'ятниці", note?.body)
    }

    @Test
    fun noteText_blank_meansDelete() {
        assertNull("   \n ".toNoteEntity(productId = 10, updatedAt = 5))
    }
}
