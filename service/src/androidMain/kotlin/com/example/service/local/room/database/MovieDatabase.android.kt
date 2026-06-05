package com.example.service.local.room.database
import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import org.koin.mp.KoinPlatformTools

actual fun getDatabaseBuilder(): RoomDatabase.Builder<MovieDatabase> {
    val context = KoinPlatformTools.defaultContext().get().get<Context>()

    val dbFile = context.getDatabasePath("movie_tracker.db")
    return Room.databaseBuilder<MovieDatabase>(
        context = context,
        name = dbFile.absolutePath
    )
}