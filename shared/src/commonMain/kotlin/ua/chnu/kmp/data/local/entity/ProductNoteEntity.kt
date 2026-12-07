package ua.chnu.kmp.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey

/**
 * Нотатка користувача до збереженого товару. Зв'язок 1:1 — первинний ключ
 * є одночасно зовнішнім ключем на saved_products.id.
 */
@Entity(
    tableName = "product_notes",
    foreignKeys = [
        ForeignKey(
            entity = SavedProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
        ),
    ],
)
data class ProductNoteEntity(
    @PrimaryKey
    @ColumnInfo(name = "product_id")
    val productId: Long,

    val text: String,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
