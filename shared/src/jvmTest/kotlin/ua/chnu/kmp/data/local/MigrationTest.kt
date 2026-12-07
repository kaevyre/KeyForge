package ua.chnu.kmp.data.local

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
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
