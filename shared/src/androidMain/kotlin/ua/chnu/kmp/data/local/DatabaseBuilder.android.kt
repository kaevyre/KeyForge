package ua.chnu.kmp.data.local

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import org.koin.mp.KoinPlatform

internal actual fun getDatabaseBuilder(): RoomDatabase.Builder<KeyForgeDatabase> {
    val appContext = KoinPlatform.getKoin().get<Context>().applicationContext
    val dbFile = appContext.getDatabasePath(DATABASE_FILE_NAME)
    return Room.databaseBuilder<KeyForgeDatabase>(
        context = appContext,
        name = dbFile.absolutePath,
    )
}
