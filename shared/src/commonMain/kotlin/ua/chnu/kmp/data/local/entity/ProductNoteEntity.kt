package ua.chnu.kmp.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Нотатка користувача до збереженого товару. Зв'язок 1:1 — первинний ключ
 * є одночасно зовнішнім ключем на saved_products.id.
 *
 * Lab 10, версія 4: стовпець `text` розділено на `title` (перший рядок) і `body` (решта),
 * додано індекс на `updated_at` (за ним сортує DAO). Ручна міграція — MIGRATION_3_4.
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
    indices = [Index(value = ["updated_at"])],
)
data class ProductNoteEntity(
    @PrimaryKey
    @ColumnInfo(name = "product_id")
    val productId: Long,

    val title: String,

    val body: String? = null,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
