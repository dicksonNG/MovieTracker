package com.example.movietracker.domain.repository

import com.example.movietracker.domain.model.Movie
import kotlinx.coroutines.flow.Flow

interface WishlistRepository {
    /** Wishlisted movies, newest first, each with `isWishlisted = true`. Fully offline. */
    fun observeWishlist(): Flow<List<Movie>>

    fun observeWishlistedIds(): Flow<Set<Int>>

    fun observeIsWishlisted(movieId: Int): Flow<Boolean>

    /** Adds or removes [movieId]. Success value: the new wishlisted state. */
    suspend fun toggle(movieId: Int): Result<Boolean>
}
