package com.example.service.local.room.dao

import androidx.paging.PagingSource
import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverter
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.example.service.local.room.table.MovieEntity
import com.example.service.local.room.table.MovieRemoteKeysEntity
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter

@Dao
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
interface MovieDao {
    @Query("SELECT * FROM movies WHERE category = :category ORDER BY cachedAt ASC")
    fun getMoviesPagingSource(category: String): PagingSource<Int, MovieEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMovies(movies: List<MovieEntity>)

    @Query("DELETE FROM movies WHERE category = :category")
    suspend fun clearMoviesByCategory(category: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllKeys(remoteKeys: List<MovieRemoteKeysEntity>)

    @Query("SELECT * FROM movie_remote_keys WHERE movieId = :movieId")
    suspend fun getRemoteKeyByMovieId(movieId: Int): MovieRemoteKeysEntity?

    @Query("DELETE FROM movie_remote_keys")
    suspend fun clearRemoteKeys()

    @Query(
        """
    DELETE FROM movies 
    WHERE category = :category 
    AND id NOT IN (
        SELECT id FROM movies 
        WHERE category = :category 
        ORDER BY cachedAt DESC 
        LIMIT 60
    )
"""
    )
    suspend fun trimOldMovies(category: String)

    @Query(
        """
    DELETE FROM movie_remote_keys 
    WHERE movieId NOT IN (SELECT id FROM movies)
"""
    )
    suspend fun trimRemoteKeys()
}