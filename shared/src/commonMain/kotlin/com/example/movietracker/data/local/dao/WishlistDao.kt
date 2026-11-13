package com.example.movietracker.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.example.movietracker.data.local.entity.MovieEntity
import com.example.movietracker.data.local.entity.WishlistEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WishlistDao {

    @Query(
        """
        SELECT m.* FROM movies AS m
        INNER JOIN wishlist AS w ON w.movieId = m.id
        ORDER BY w.addedAt DESC
        """
    )
    abstract fun observeWishlistMovies(): Flow<List<MovieEntity>>

    @Query("SELECT movieId FROM wishlist")
    abstract fun observeWishlistedIds(): Flow<List<Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM wishlist WHERE movieId = :movieId)")
    abstract fun observeIsWishlisted(movieId: Int): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM wishlist WHERE movieId = :movieId)")
    abstract suspend fun isWishlisted(movieId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(entry: WishlistEntity)

    @Query("DELETE FROM wishlist WHERE movieId = :movieId")
    abstract suspend fun delete(movieId: Int)

    /** Returns the new wishlisted state. */
    @Transaction
    open suspend fun toggle(movieId: Int, now: Long): Boolean =
        if (isWishlisted(movieId)) {
            delete(movieId)
            false
        } else {
            insert(WishlistEntity(movieId = movieId, addedAt = now))
            true
        }
}
