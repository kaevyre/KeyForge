package ua.chnu.kmp.data.local

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ua.chnu.kmp.data.local.entity.BrandEntity
import ua.chnu.kmp.data.local.entity.ProductNoteEntity
import ua.chnu.kmp.data.local.entity.SavedProductEntity

/**
 * Lab 11. Instrumental-тести бази даних: виконуються на Android-емуляторі/пристрої
 * зі справжнім SQLite (BundledSQLiteDriver), як у застосунку. БД — у пам'яті, для кожного тесту нова.
 */
@RunWith(AndroidJUnit4::class)
class KeyForgeDatabaseTest {

    private lateinit var db: KeyForgeDatabase

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder<KeyForgeDatabase>(
            context = ApplicationProvider.getApplicationContext(),
            factory = { KeyForgeDatabaseConstructor.initialize() },
        )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }

    @After
    fun closeDb() = db.close()

    private val keychron = BrandEntity(id = 1, name = "Keychron")
    private val razer = BrandEntity(id = 2, name = "Razer")

    private fun product(id: Long, brandId: Long = 1, savedAt: Long = id) = SavedProductEntity(
        id = id,
        sku = "SKU-$id",
        name = "Product $id",
        productType = "keyboard",
        brandId = brandId,
        basePrice = 1000.0 + id,
        stockQuantity = id.toInt(),
        isCustomizable = false,
        savedAt = savedAt,
    )

    @Test
    fun insertAndReadProduct_allColumnsRoundTrip() = runTest {
        db.brandDao().insert(keychron)
        val entity = product(10).copy(isCustomizable = true, isActive = false)

        db.savedProductDao().insert(entity)

        assertEquals(listOf(entity), db.savedProductDao().observeAll().first())
        assertTrue(db.savedProductDao().exists(10))
        assertFalse(db.savedProductDao().exists(11))
    }

    @Test
    fun isActive_defaultsToTrue() = runTest {
        db.brandDao().insert(keychron)
        db.savedProductDao().insert(product(10))

        assertTrue(db.savedProductDao().observeAll().first().single().isActive)
    }

    @Test
    fun upsert_updatesExistingRows() = runTest {
        db.brandDao().insert(keychron)
        db.brandDao().insert(keychron.copy(name = "Keychron Inc."))
        db.savedProductDao().insert(product(10))
        db.savedProductDao().insert(product(10).copy(stockQuantity = 99))

        assertEquals(listOf("Keychron Inc."), db.brandDao().observeAll().first().map { it.name })
        assertEquals(99, db.savedProductDao().observeAll().first().single().stockQuantity)
    }

    @Test
    fun productsAreOrderedBySavedAtDesc() = runTest {
        db.brandDao().insert(keychron)
        db.savedProductDao().insert(product(1, savedAt = 100))
        db.savedProductDao().insert(product(2, savedAt = 300))
        db.savedProductDao().insert(product(3, savedAt = 200))

        assertEquals(listOf(2L, 3L, 1L), db.savedProductDao().observeAll().first().map { it.id })
        assertEquals(setOf(1L, 2L, 3L), db.savedProductDao().observeSavedIds().first().toSet())
    }

    @Test
    fun foreignKey_productWithoutBrand_isRejected() = runTest {
        assertFailsWith<Exception> { db.savedProductDao().insert(product(10, brandId = 42)) }
        assertTrue(db.savedProductDao().observeAll().first().isEmpty())
    }

    @Test
    fun foreignKey_noteWithoutProduct_isRejected() = runTest {
        assertFailsWith<Exception> {
            db.productNoteDao().insert(ProductNoteEntity(productId = 10, title = "Orphan", updatedAt = 1))
        }
    }

    @Test
    fun foreignKey_productWithNote_cannotBeDeletedFirst() = runTest {
        db.brandDao().insert(keychron)
        db.savedProductDao().insert(product(10))
        db.productNoteDao().insert(ProductNoteEntity(productId = 10, title = "Note", updatedAt = 1))

        // ON DELETE NO ACTION: спочатку треба прибрати нотатку
        assertFailsWith<Exception> { db.savedProductDao().deleteById(10) }

        assertEquals(1, db.productNoteDao().deleteById(10))
        assertEquals(1, db.savedProductDao().deleteById(10))
        assertTrue(db.savedProductDao().observeAll().first().isEmpty())
    }

    @Test
    fun oneToOne_productWithNote() = runTest {
        db.brandDao().insert(keychron)
        db.savedProductDao().insert(product(10, savedAt = 2))
        db.savedProductDao().insert(product(20, savedAt = 1))
        db.productNoteDao().insert(
            ProductNoteEntity(productId = 10, title = "Подарунок", body = "до п'ятниці", updatedAt = 5)
        )

        val result = db.savedProductDao().observeSavedWithNote().first()

        assertEquals(listOf(10L, 20L), result.map { it.product.id })
        assertEquals("Подарунок", result[0].note?.title)
        assertEquals("до п'ятниці", result[0].note?.body)
        assertNull(result[1].note)
    }

    @Test
    fun noteUpsert_replacesExistingNote() = runTest {
        db.brandDao().insert(keychron)
        db.savedProductDao().insert(product(10))
        db.productNoteDao().insert(ProductNoteEntity(productId = 10, title = "Old", updatedAt = 1))
        db.productNoteDao().insert(ProductNoteEntity(productId = 10, title = "New", body = "text", updatedAt = 2))

        val notes = db.productNoteDao().observeAll().first()
        assertEquals(listOf("New"), notes.map { it.title })
        assertEquals("text", notes.single().body)
    }

    @Test
    fun oneToMany_brandsWithProducts() = runTest {
        db.brandDao().insert(keychron)
        db.brandDao().insert(razer)
        db.savedProductDao().insert(product(1, brandId = 1))
        db.savedProductDao().insert(product(2, brandId = 1))
        db.savedProductDao().insert(product(3, brandId = 2))

        val result = db.brandDao().observeBrandsWithProducts().first()

        assertEquals(listOf("Keychron", "Razer"), result.map { it.brand.name })
        assertEquals(setOf(1L, 2L), result[0].products.map { it.id }.toSet())
        assertEquals(listOf(3L), result[1].products.map { it.id })
    }

    @Test
    fun deleteOrphans_removesOnlyBrandsWithoutProducts() = runTest {
        db.brandDao().insert(keychron)
        db.brandDao().insert(razer)
        db.savedProductDao().insert(product(1, brandId = 1))

        assertEquals(1, db.brandDao().deleteOrphans())
        assertEquals(listOf("Keychron"), db.brandDao().observeAll().first().map { it.name })
    }

    @Test
    fun flow_emitsNewDataAfterInsert() = runTest {
        db.brandDao().insert(keychron)
        assertTrue(db.savedProductDao().observeSavedIds().first().isEmpty())

        db.savedProductDao().insert(product(10))

        // Room-запит із Flow перезапускається після зміни таблиці
        assertEquals(listOf(10L), db.savedProductDao().observeSavedIds().first { it.isNotEmpty() })
    }
}
