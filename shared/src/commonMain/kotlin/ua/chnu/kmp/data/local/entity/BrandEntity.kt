package ua.chnu.kmp.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Бренд товару. Id береться з API (поле `brandId` у ProductDto), тому не autoGenerate.
 */
@Entity(tableName = "brands")
data class BrandEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
)
