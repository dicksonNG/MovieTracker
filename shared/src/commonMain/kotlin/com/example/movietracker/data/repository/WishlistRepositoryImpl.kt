package com.example.movietracker.data.repository

import com.example.movietracker.data.local.dao.WishlistDao
import com.example.movietracker.data.mapper.toDomain
import com.example.movietracker.data.remote.TmdbConfig
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class WishlistRepositoryImpl(
    private val wishlistDao: WishlistDao,
    private val config: TmdbConfig,
    private val clock: Clock,
) : WishlistRepository {

    override fun observeWishlist(): Flow<List<Movie>> =
        wishlistDao.observeWishlistMovies()
            .distinctUntilChanged()
            .map { entities -> entities.map { it.toDomain(config.imageBaseUrl).copy(isWishlisted = true) } }

    override fun observeWishlistedIds(): Flow<Set<Int>> =
        wishlistDao.observeWishlistedIds().map { it.toSet() }.distinctUntilChanged()

    override fun observeIsWishlisted(movieId: Int): Flow<Boolean> =
        wishlistDao.observeIsWishlisted(movieId).distinctUntilChanged()

    override suspend fun toggle(movieId: Int): Result<Boolean> = safeCall {
        wishlistDao.toggle(movieId, clock.now().toEpochMilliseconds())
    }
}
