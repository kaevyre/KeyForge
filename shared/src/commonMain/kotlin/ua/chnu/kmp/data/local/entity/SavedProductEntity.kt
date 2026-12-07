package ua.chnu.kmp.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Товар, збережений користувачем із каталогу (JSON `/api/products`).
 *
 * Lab 10, версія 2: додано обов'язковий стовпець `is_active` (DEFAULT 1) —
 * автоматична міграція 1 → 2, старі рядки отримують значення за замовчуванням.
 * Lab 10, версія 3: `stock` перейменовано на `stock_quantity` (AutoMigrationSpec, див. Migrations.kt).
 */
@Entity(
    tableName = "saved_products",
    foreignKeys = [
        ForeignKey(
            entity = BrandEntity::class,
            parentColumns = ["id"],
            childColumns = ["brand_id"],
        ),
    ],
    indices = [Index(value = ["brand_id"])],
)
data class SavedProductEntity(
    @PrimaryKey
    val id: Long,

    val sku: String,

    val name: String,

    @ColumnInfo(name = "product_type")
    val productType: String,

    @ColumnInfo(name = "brand_id")
    val brandId: Long,

    @ColumnInfo(name = "base_price")
    val basePrice: Double,

    @ColumnInfo(name = "stock_quantity")
    val stockQuantity: Int,

    @ColumnInfo(name = "is_customizable")
    val isCustomizable: Boolean,

    @ColumnInfo(name = "saved_at")
    val savedAt: Long,

    /** v2: NOT NULL + defaultValue — тому Room може додати стовпець через ALTER TABLE без втрати рядків. */
    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,
)
