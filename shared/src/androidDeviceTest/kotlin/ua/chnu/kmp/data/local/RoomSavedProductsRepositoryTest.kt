package ua.chnu.kmp.data.local

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertEquals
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
import ua.chnu.kmp.data.saved.RoomSavedProductsRepository
import ua.chnu.kmp.domain.products.model.CatalogProduct

/** Lab 11. Репозиторій збережених товарів поверх справжньої Room-бази на пристрої. */
@RunWith(AndroidJUnit4::class)
class RoomSavedProductsRepositoryTest {

    private lateinit var db: KeyForgeDatabase
    private lateinit var repository: RoomSavedProductsRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder<KeyForgeDatabase>(
            context = ApplicationProvider.getApplicationContext(),
            factory = { KeyForgeDatabaseConstructor.initialize() },
        )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        repository = RoomSavedProductsRepository(db.brandDao(), db.savedProductDao(), db.productNoteDao())
    }

    @After
    fun tearDown() = db.close()

    private fun catalogProduct(id: Long, brandId: Long = 1, brandName: String? = "Keychron") = CatalogProduct(
        id = id,
        sku = "SKU-$id",
        name = "Product $id",
        productType = "keyboard",
        brandId = brandId,
        brandName = brandName,
        basePrice = 999.0,
        stock = 3,
        isCustomizable = true,
        isActive = false,
    )

    @Test
    fun toggle_savesProductTogetherWithItsBrand() = runTest {
        assertTrue(repository.toggle(catalogProduct(10)))

        val saved = repository.observeSavedProducts().first().single()
        assertEquals(10, saved.id)
        assertEquals("Keychron", saved.brandName)
        assertEquals(3, saved.stock)
        assertFalse(saved.isActive)
        assertEquals(setOf(10L), repository.observeSavedIds().first())
        assertEquals(listOf("Keychron" to 1), repository.observeBrands().first().map { it.name to it.productCount })
    }

    @Test
    fun toggleTwice_removesProductAndOrphanBrand() = runTest {
        repository.toggle(catalogProduct(10))

        assertFalse(repository.toggle(catalogProduct(10)))

        assertTrue(repository.observeSavedProducts().first().isEmpty())
        assertTrue(db.brandDao().observeAll().first().isEmpty())
    }

    @Test
    fun remove_keepsBrandWhileItHasOtherProducts() = runTest {
        repository.toggle(catalogProduct(10))
        repository.toggle(catalogProduct(11))

        repository.remove(10)

        assertEquals(listOf(11L), repository.observeSavedProducts().first().map { it.id })
        assertEquals(listOf("Keychron"), db.brandDao().observeAll().first().map { it.name })
    }

    @Test
    fun productWithoutBrandName_getsPlaceholderBrand() = runTest {
        repository.toggle(catalogProduct(10, brandId = 7, brandName = null))

        assertEquals("—", repository.observeSavedProducts().first().single().brandName)
    }

    @Test
    fun updateNote_splitsTitleAndBody_blankDeletes() = runTest {
        repository.toggle(catalogProduct(10))

        repository.updateNote(10, "Подарунок\nдо п'ятниці")
        with(repository.observeSavedProducts().first().single()) {
            assertEquals("Подарунок", noteTitle)
            assertEquals("до п'ятниці", noteBody)
        }

        repository.updateNote(10, "   ")
        assertNull(repository.observeSavedProducts().first().single().noteTitle)
    }

    @Test
    fun remove_productWithNote_deletesBoth() = runTest {
        repository.toggle(catalogProduct(10))
        repository.updateNote(10, "Note")

        repository.remove(10)

        assertTrue(repository.observeSavedProducts().first().isEmpty())
        assertTrue(db.productNoteDao().observeAll().first().isEmpty())
    }
}
