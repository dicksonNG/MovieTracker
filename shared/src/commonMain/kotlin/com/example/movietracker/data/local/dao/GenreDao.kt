package com.example.movietracker.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.example.movietracker.data.local.entity.GenreEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class GenreDao {
    @Query("SELECT * FROM genres ORDER BY name ASC")
    abstract fun observeAll(): Flow<List<GenreEntity>>

    /** `null` when no genres are cached. */
    @Query("SELECT MIN(fetchedAt) FROM genres")
    abstract suspend fun oldestFetchedAt(): Long?

    @Upsert
    abstract suspend fun upsert(genres: List<GenreEntity>)

    @Query("DELETE FROM genres")
    abstract suspend fun clear()

    @Transaction
    open suspend fun replaceAll(genres: List<GenreEntity>) {
        clear()
        upsert(genres)
    }
}
