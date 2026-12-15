package com.example.movietracker.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.example.movietracker.data.local.entity.ShowtimeCacheEntity

@Dao
interface ShowtimeDao {

    @Query("SELECT * FROM showtime_cache WHERE movieId = :movieId AND areaKey = :areaKey")
    suspend fun get(movieId: Int, areaKey: String): ShowtimeCacheEntity?

    @Upsert
    suspend fun upsert(entity: ShowtimeCacheEntity)

    /** The FK needs the parent row; it can be missing if cache eviction just removed the movie. */
    @Query("SELECT EXISTS(SELECT 1 FROM movies WHERE id = :movieId)")
    suspend fun movieExists(movieId: Int): Boolean
}
