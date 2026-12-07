package ua.chnu.kmp.data.local

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule

/**
 * Lab 10. Створює БД старої версії зі схеми `shared/schemas/<N>.json`, виконує міграції
 * і дає Room перевірити, що отримана схема збігається з очікуваною.
 * Рядки вставляються сирим SQL: DAO завжди працюють лише з останньою схемою.
 */
class MigrationTest {

    private val databasePath = Files.createTempDirectory("keyforge-migration").resolve("test.db")

    @get:Rule
    val helper = MigrationTestHelper(
        schemaDirectoryPath = Path.of("schemas"),
        databasePath = databasePath,
        driver = BundledSQLiteDriver(),
        databaseClass = KeyForgeDatabase::class,
        databaseFactory = { KeyForgeDatabaseConstructor.initialize() },
    )

    /** 1 -> 2: старі рядки отримали значення за замовчуванням is_active = 1. */
    @Test
    fun migrate1To2_oldRowsGetDefaultIsActive() = runTest {
        helper.createDatabase(1).apply {
            insertV1Data()
            close()
        }

        val connection = helper.runMigrationsAndValidate(2)

        connection.querySingleRow("SELECT name, stock, is_active FROM saved_products WHERE id = 10") {
            assertEquals("Keychron Q1", getText(0))
            assertEquals(5, getLong(1))
            assertEquals(1, getLong(2))
        }
        connection.querySingleRow("SELECT COUNT(*) FROM saved_products WHERE is_active = 1") {
            assertEquals(2, getLong(0))
        }
        connection.close()
    }

    /** 2 -> 3: дані збереглися в перейменованому стовпці, нотатки (FK на saved_products) не зникли. */
    @Test
    fun migrate2To3_keepsDataInRenamedColumn() = runTest {
        helper.createDatabase(2).apply {
            insertV1Data()
            execSQL("UPDATE saved_products SET is_active = 0 WHERE id = 20")
            close()
        }

        val connection = helper.runMigrationsAndValidate(3)

        connection.querySingleRow("SELECT stock_quantity, is_active FROM saved_products WHERE id = 10") {
            assertEquals(5, getLong(0))
            assertEquals(1, getLong(1))
        }
        connection.querySingleRow("SELECT stock_quantity, is_active FROM saved_products WHERE id = 20") {
            assertEquals(0, getLong(0))
            assertEquals(0, getLong(1))
        }
        // Room перестворює saved_products — дочірні рядки product_notes мають залишитися
        connection.querySingleRow("SELECT COUNT(*) FROM product_notes") { assertEquals(2, getLong(0)) }
        connection.close()
    }

    /** 3 -> 4 (ручна): text розділено на title/body, id не змінились, зв'язки з saved_products збереглися. */
    @Test
    fun migrate3To4_splitsNoteTextIntoTitleAndBody() = runTest {
        helper.createDatabase(3).apply {
            execSQL("INSERT INTO brands (id, name) VALUES (1, 'Keychron')")
            execSQL(
                "INSERT INTO saved_products (id, sku, name, product_type, brand_id, base_price, stock_quantity, is_customizable, saved_at, is_active) " +
                    "VALUES (10, 'KC-Q1', 'Keychron Q1', 'keyboard', 1, 7999.0, 5, 1, 100, 1)"
            )
            execSQL(
                "INSERT INTO saved_products (id, sku, name, product_type, brand_id, base_price, stock_quantity, is_customizable, saved_at, is_active) " +
                    "VALUES (20, 'KC-K2', 'Keychron K2', 'keyboard', 1, 3499.5, 0, 0, 200, 0)"
            )
            execSQL("INSERT INTO product_notes (product_id, text, updated_at) VALUES (10, 'Подарунок\nвзяти з box-перемикачами\nдо п''ятниці', 300)")
            execSQL("INSERT INTO product_notes (product_id, text, updated_at) VALUES (20, 'Без підсвітки', 400)")
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        connection.querySingleRow("SELECT title, body, updated_at FROM product_notes WHERE product_id = 10") {
            assertEquals("Подарунок", getText(0))
            assertEquals("взяти з box-перемикачами\nдо п'ятниці", getText(1))
            assertEquals(300, getLong(2))
        }
        connection.querySingleRow("SELECT title, body FROM product_notes WHERE product_id = 20") {
            assertEquals("Без підсвітки", getText(0))
            assertTrue(isNull(1), "Однорядкова нотатка -> body = NULL")
        }
        // id рядків не змінились, кожна нотатка досі «прив'язана» до свого товару
        connection.querySingleRow(
            "SELECT group_concat(link, ',') FROM (SELECT n.product_id || ':' || p.sku AS link FROM product_notes n " +
                "JOIN saved_products p ON p.id = n.product_id ORDER BY n.product_id)"
        ) { assertEquals("10:KC-Q1,20:KC-K2", getText(0)) }
        connection.querySingleRow("SELECT COUNT(*) FROM saved_products") { assertEquals(2, getLong(0)) }
        connection.prepare("PRAGMA foreign_key_check").use { assertFalse(it.step(), "Порушених FK немає") }
        connection.close()
    }

    /** Наскрізний тест: БД версії 1 з даними -> усі міграції до версії 4. */
    @Test
    fun migrateAll_from1To4() = runTest {
        helper.createDatabase(1).apply {
            insertV1Data()
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        connection.querySingleRow(
            "SELECT p.id, p.name, p.stock_quantity, p.is_active, n.title, n.body, b.name " +
                "FROM saved_products p JOIN brands b ON b.id = p.brand_id " +
                "LEFT JOIN product_notes n ON n.product_id = p.id WHERE p.id = 10"
        ) {
            assertEquals(10, getLong(0))
            assertEquals("Keychron Q1", getText(1))
            assertEquals(5, getLong(2))
            assertEquals(1, getLong(3))
            assertEquals("Подарунок", getText(4))
            assertEquals("взяти з box-перемикачами", getText(5))
            assertEquals("Keychron", getText(6))
        }
        connection.close()
    }

    /**
     * Відкриває файл версії 1 так само, як застосунок (getRoomDatabase).
     * Якщо прибрати `.addMigrations(MIGRATION_3_4)`, тест впаде: «A migration from 3 to 4 was required but not found».
     */
    @Test
    fun appConfiguration_opensVersion1Database() = runTest {
        helper.createDatabase(1).apply {
            insertV1Data()
            close()
        }

        val db = getRoomDatabase(Room.databaseBuilder<KeyForgeDatabase>(name = databasePath.toString()))
        val saved = db.savedProductDao().observeSavedWithNote().first().associateBy { it.product.id }

        assertEquals(setOf(10L, 20L), saved.keys)
        assertEquals(5, saved.getValue(10).product.stockQuantity)
        assertTrue(saved.getValue(10).product.isActive)
        assertEquals("Подарунок", saved.getValue(10).note?.title)
        assertEquals("Без підсвітки", saved.getValue(20).note?.title)
        assertNull(saved.getValue(20).note?.body)
        db.close()
    }
}

/** Дані «версії 1»: бренд, 2 товари, нотатка (одно- і багаторядкова). */
internal fun SQLiteConnection.insertV1Data() {
    execSQL("INSERT INTO brands (id, name) VALUES (1, 'Keychron')")
    execSQL(
        "INSERT INTO saved_products (id, sku, name, product_type, brand_id, base_price, stock, is_customizable, saved_at) " +
            "VALUES (10, 'KC-Q1', 'Keychron Q1', 'keyboard', 1, 7999.0, 5, 1, 100)"
    )
    execSQL(
        "INSERT INTO saved_products (id, sku, name, product_type, brand_id, base_price, stock, is_customizable, saved_at) " +
            "VALUES (20, 'KC-K2', 'Keychron K2', 'keyboard', 1, 3499.5, 0, 0, 200)"
    )
    execSQL("INSERT INTO product_notes (product_id, text, updated_at) VALUES (10, 'Подарунок\nвзяти з box-перемикачами', 300)")
    execSQL("INSERT INTO product_notes (product_id, text, updated_at) VALUES (20, 'Без підсвітки', 400)")
}

internal fun SQLiteConnection.querySingleRow(sql: String, block: SQLiteStatement.() -> Unit) {
    prepare(sql).use { statement ->
        assertTrue(statement.step(), "Expected a row for: $sql")
        statement.block()
    }
}
