package ua.chnu.kmp.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Update
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import ua.chnu.kmp.data.local.entity.ProductNoteEntity

@Dao
interface ProductNoteDao {

    @Upsert
    suspend fun insert(note: ProductNoteEntity)

    @Update
    suspend fun update(note: ProductNoteEntity): Int

    @Query("DELETE FROM product_notes WHERE product_id = :productId")
    suspend fun deleteById(productId: Long): Int

    @Query("SELECT * FROM product_notes ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<ProductNoteEntity>>
}
