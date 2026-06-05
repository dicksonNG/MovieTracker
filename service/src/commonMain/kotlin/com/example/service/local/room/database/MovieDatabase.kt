package com.example.service.local.room.database

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.TypeConverter
import androidx.room3.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.service.local.room.converter.RoomConverters
import com.example.service.local.room.dao.MovieDao
import com.example.service.local.room.table.MovieEntity
import com.example.service.local.room.table.MovieRemoteKeysEntity

@Database(
    entities = [MovieEntity::class, MovieRemoteKeysEntity::class],
    version = 1
)
@TypeConverters(RoomConverters::class)
@ConstructedBy(MovieDatabaseConstructor::class)
abstract class MovieDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
}
expect fun getDatabaseBuilder(): RoomDatabase.Builder<MovieDatabase>

fun getRoomDatabase(builder: RoomDatabase.Builder<MovieDatabase>): MovieDatabase {
    return builder
        .fallbackToDestructiveMigration(dropAllTables = true)
        .setDriver(BundledSQLiteDriver())
        .build()
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object MovieDatabaseConstructor : RoomDatabaseConstructor<MovieDatabase> {
    override fun initialize(): MovieDatabase
}