package ua.chnu.kmp.data.local.relation

import androidx.room3.Embedded
import androidx.room3.Relation
import ua.chnu.kmp.data.local.entity.BrandEntity
import ua.chnu.kmp.data.local.entity.ProductNoteEntity
import ua.chnu.kmp.data.local.entity.SavedProductEntity

/** 1:1 — збережений товар + його нотатка (може бути відсутня). */
data class SavedProductWithNote(
    @Embedded
    val product: SavedProductEntity,

    @Relation(parentColumns = ["id"], entityColumns = ["product_id"])
    val note: ProductNoteEntity?,
)

/** 1:N — бренд + усі збережені товари цього бренду. */
data class BrandWithProducts(
    @Embedded
    val brand: BrandEntity,

    @Relation(parentColumns = ["id"], entityColumns = ["brand_id"])
    val products: List<SavedProductEntity>,
)
