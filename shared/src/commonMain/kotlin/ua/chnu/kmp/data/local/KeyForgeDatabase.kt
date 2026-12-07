package ua.chnu.kmp.data.local

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import ua.chnu.kmp.data.local.dao.BrandDao
import ua.chnu.kmp.data.local.dao.ProductNoteDao
import ua.chnu.kmp.data.local.dao.SavedProductDao
import ua.chnu.kmp.data.local.entity.BrandEntity
import ua.chnu.kmp.data.local.entity.ProductNoteEntity
import ua.chnu.kmp.data.local.entity.SavedProductEntity

const val DATABASE_FILE_NAME = "keyforge.db"

@Database(
    entities = [
        BrandEntity::class,
        SavedProductEntity::class,
        ProductNoteEntity::class,
    ],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        // 1 -> 2: saved_products.is_active (NOT NULL DEFAULT 1)
        AutoMigration(from = 1, to = 2),
        // 2 -> 3: saved_products.stock -> stock_quantity (перейменування потребує spec)
        AutoMigration(from = 2, to = 3, spec = Migration2To3::class),
        // 3 -> 4: ручна міграція MIGRATION_3_4 (реєструється в getRoomDatabase)
    ],
)
@ConstructedBy(KeyForgeDatabaseConstructor::class)
abstract class KeyForgeDatabase : RoomDatabase() {
    abstract fun brandDao(): BrandDao
    abstract fun savedProductDao(): SavedProductDao
    abstract fun productNoteDao(): ProductNoteDao
}

// Room compiler генерує `actual` реалізацію для кожної платформи.
@Suppress("KotlinNoActualForExpect")
expect object KeyForgeDatabaseConstructor : RoomDatabaseConstructor<KeyForgeDatabase> {
    override fun initialize(): KeyForgeDatabase
}

/** Платформна частина — лише розташування файлу БД (androidMain / iosMain / jvmMain). */
internal expect fun getDatabaseBuilder(): RoomDatabase.Builder<KeyForgeDatabase>

/** Спільна конфігурація: ручні міграції + bundled SQLite драйвер + запити на Dispatchers.IO. */
internal fun getRoomDatabase(builder: RoomDatabase.Builder<KeyForgeDatabase>): KeyForgeDatabase =
    builder
        .addMigrations(MIGRATION_3_4)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
