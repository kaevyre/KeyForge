package ua.chnu.kmp.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import ua.chnu.kmp.data.local.entity.SavedProductEntity
import ua.chnu.kmp.data.local.relation.SavedProductWithNote

@Dao
interface SavedProductDao {

    @Upsert
    suspend fun insert(product: SavedProductEntity)

    @Update
    suspend fun update(product: SavedProductEntity): Int

    @Query("DELETE FROM saved_products WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM saved_products WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    @Query("SELECT * FROM saved_products ORDER BY saved_at DESC")
    fun observeAll(): Flow<List<SavedProductEntity>>

    /** Лише id — щоб каталог з мережі знав, яку іконку показати (контурна / заповнена). */
    @Query("SELECT id FROM saved_products")
    fun observeSavedIds(): Flow<List<Long>>

    /** 1:1 — товар + його нотатка. */
    @Transaction
    @Query("SELECT * FROM saved_products ORDER BY saved_at DESC")
    fun observeSavedWithNote(): Flow<List<SavedProductWithNote>>
}
