package ua.chnu.kmp.data.local

import androidx.room3.RenameColumn
import androidx.room3.migration.AutoMigrationSpec
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * 2 -> 3: без підказки Room бачить перейменування як «видалити стовпець + додати стовпець»
 * (дані було б втрачено), тому збірка без цього spec падає з вимогою AutoMigrationSpec.
 * Room сам згенерує SQL: перестворить таблицю й скопіює дані зі `stock` у `stock_quantity`.
 */
@RenameColumn(tableName = "saved_products", fromColumnName = "stock", toColumnName = "stock_quantity")
class Migration2To3 : AutoMigrationSpec

/**
 * 3 -> 4: product_notes.text -> title (перший рядок) + body (решта, NULL якщо порожньо).
 * Room не вміє сам перетворювати дані, тому міграція ручна:
 * нова таблиця (SQL з 4.json) -> INSERT … SELECT з перетворенням -> DROP старої -> RENAME -> індекси.
 * product_id (він же PK і FK на saved_products) копіюється як є, тож id та зв'язки не змінюються.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        // createSql з schemas/.../4.json, ${TABLE_NAME} -> _new_product_notes
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `_new_product_notes` (`product_id` INTEGER NOT NULL, " +
                "`title` TEXT NOT NULL, `body` TEXT, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`product_id`), " +
                "FOREIGN KEY(`product_id`) REFERENCES `saved_products`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION )"
        )
        // char(10) = '\n'; trim(x, char(32,9,10,13)) прибирає пробіли, таби й переноси рядків
        connection.execSQL(
            """
            INSERT INTO `_new_product_notes` (`product_id`, `title`, `body`, `updated_at`)
            SELECT `product_id`,
                   CASE WHEN instr(`text`, char(10)) > 0
                        THEN trim(substr(`text`, 1, instr(`text`, char(10)) - 1), char(32, 9, 13))
                        ELSE trim(`text`, char(32, 9, 10, 13)) END,
                   CASE WHEN instr(`text`, char(10)) > 0
                        THEN nullif(trim(substr(`text`, instr(`text`, char(10)) + 1), char(32, 9, 10, 13)), '')
                        ELSE NULL END,
                   `updated_at`
            FROM `product_notes`
            """.trimIndent()
        )
        connection.execSQL("DROP TABLE `product_notes`")
        connection.execSQL("ALTER TABLE `_new_product_notes` RENAME TO `product_notes`")
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_product_notes_updated_at` ON `product_notes` (`updated_at`)"
        )
    }
}
