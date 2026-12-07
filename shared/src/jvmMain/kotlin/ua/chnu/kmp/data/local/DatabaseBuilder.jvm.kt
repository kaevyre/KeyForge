package ua.chnu.kmp.data.local

import androidx.room3.Room
import androidx.room3.RoomDatabase
import java.io.File

internal actual fun getDatabaseBuilder(): RoomDatabase.Builder<KeyForgeDatabase> {
    val dbFile = File(appDataDir(), DATABASE_FILE_NAME)
    return Room.databaseBuilder<KeyForgeDatabase>(name = dbFile.absolutePath)
}

// Постійна тека користувача (java.io.tmpdir може очищатися після перезавантаження)
private fun appDataDir(): File {
    val os = System.getProperty("os.name").lowercase()
    val home = System.getProperty("user.home")
    val dir = when {
        "win" in os -> File(System.getenv("APPDATA") ?: home, "KeyForge")
        "mac" in os -> File(home, "Library/Application Support/KeyForge")
        else -> File(home, ".local/share/KeyForge")
    }
    return dir.apply { mkdirs() }
}
