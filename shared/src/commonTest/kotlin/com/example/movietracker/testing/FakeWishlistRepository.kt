package com.example.movietracker.testing

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory wishlist. `toggle` updates the flows, so observers react like they would with Room. */
class FakeWishlistRepository(initialIds: Set<Int> = emptySet()) : WishlistRepository {

    private val ids = MutableStateFlow(initialIds)

    /** Set this to make the next toggles fail, e.g. `DataError.Unknown()`. */
    var toggleError: Throwable? = null

    override fun observeWishlist(): Flow<List<Movie>> =
        ids.map { set -> set.map { TestData.movie(it).copy(isWishlisted = true) } }

    override fun observeWishlistedIds(): Flow<Set<Int>> = ids

    override fun observeIsWishlisted(movieId: Int): Flow<Boolean> = ids.map { movieId in it }

    override suspend fun toggle(movieId: Int): Result<Boolean> {
        toggleError?.let { return Result.failure(it) }
        val nowWishlisted = movieId !in ids.value
        ids.value = if (nowWishlisted) ids.value + movieId else ids.value - movieId
        return Result.success(nowWishlisted)
    }
}
