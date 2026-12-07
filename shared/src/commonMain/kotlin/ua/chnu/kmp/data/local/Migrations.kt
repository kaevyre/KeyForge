package ua.chnu.kmp.data.local

import androidx.room3.RenameColumn
import androidx.room3.migration.AutoMigrationSpec

/**
 * 2 -> 3: без підказки Room бачить перейменування як «видалити стовпець + додати стовпець»
 * (дані було б втрачено), тому збірка без цього spec падає з вимогою AutoMigrationSpec.
 * Room сам згенерує SQL: перестворить таблицю й скопіює дані зі `stock` у `stock_quantity`.
 */
@RenameColumn(tableName = "saved_products", fromColumnName = "stock", toColumnName = "stock_quantity")
class Migration2To3 : AutoMigrationSpec
