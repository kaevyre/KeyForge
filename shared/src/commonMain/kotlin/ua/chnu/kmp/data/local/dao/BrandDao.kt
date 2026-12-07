package ua.chnu.kmp.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import ua.chnu.kmp.data.local.entity.BrandEntity
import ua.chnu.kmp.data.local.relation.BrandWithProducts

@Dao
interface BrandDao {

    /** Insert-or-update: той самий бренд може прийти з кількома товарами. */
    @Upsert
    suspend fun insert(brand: BrandEntity)

    @Delete
    suspend fun delete(brand: BrandEntity): Int

    @Query("SELECT * FROM brands ORDER BY name")
    fun observeAll(): Flow<List<BrandEntity>>

    /** Прибирає бренди, для яких не залишилось жодного збереженого товару. */
    @Query("DELETE FROM brands WHERE id NOT IN (SELECT DISTINCT brand_id FROM saved_products)")
    suspend fun deleteOrphans(): Int

    /** 1:N — бренди разом зі списками збережених товарів. */
    @Transaction
    @Query("SELECT * FROM brands ORDER BY name")
    fun observeBrandsWithProducts(): Flow<List<BrandWithProducts>>
}
