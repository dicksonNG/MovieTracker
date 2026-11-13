package com.example.movietracker.data.repository

import com.example.movietracker.data.local.dao.MovieDao
import com.example.movietracker.data.local.entity.CategorySyncEntity
import com.example.movietracker.data.mapper.apiPath
import com.example.movietracker.data.mapper.toDetailEntity
import com.example.movietracker.data.mapper.toDomain
import com.example.movietracker.data.mapper.toEntity
import com.example.movietracker.data.remote.MovieApiService
import com.example.movietracker.data.remote.TmdbConfig
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.MovieDetail
import com.example.movietracker.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/**
 * Room is the single source of truth: UI streams come only from [MovieDao]; the network is used
 * solely to update Room. Network failures are returned as [Result.failure] and never break the
 * observed streams, so cached data stays on screen while offline.
 */
class OfflineFirstMovieRepository(
    private val api: MovieApiService,
    private val movieDao: MovieDao,
    private val config: TmdbConfig,
    private val clock: Clock,
) : MovieRepository {

    /** Serialises list writes so a refresh and a page-append never interleave. */
    private val listWriteMutex = Mutex()

    override fun observeMovies(category: MovieCategory): Flow<List<Movie>> =
        movieDao.observeMoviesByCategory(category.apiPath)
            .distinctUntilChanged()
            .map { entities -> entities.map { it.toDomain(config.imageBaseUrl) } }

    override suspend fun refreshMovies(category: MovieCategory): Result<Boolean> = safeCall {
        val key = category.apiPath
        val response = api.getMovies(key, page = FIRST_PAGE)
        val now = clock.now().toEpochMilliseconds()
        listWriteMutex.withLock {
            movieDao.replaceCategory(
                category = key,
                movies = response.results.orEmpty().map { it.toEntity(now) },
                sync = CategorySyncEntity(key, FIRST_PAGE, response.totalPages, now),
            )
        }
        hasMorePages(FIRST_PAGE, response.totalPages)
    }

    override suspend fun loadNextPage(category: MovieCategory): Result<Boolean> {
        val key = category.apiPath
        val sync = safeCall { movieDao.getCategorySync(key) }
            .getOrElse { return Result.failure(it) }
            ?: return refreshMovies(category)
        if (!hasMorePages(sync.lastPage, sync.totalPages)) return Result.success(false)

        return safeCall {
            val nextPage = sync.lastPage + 1
            val response = api.getMovies(key, page = nextPage)
            val now = clock.now().toEpochMilliseconds()
            listWriteMutex.withLock {
                // A refresh may have reset the category while we were fetching; drop stale pages.
                if (movieDao.getCategorySync(key)?.lastPage != sync.lastPage) return@withLock
                movieDao.appendToCategory(
                    category = key,
                    movies = response.results.orEmpty().map { it.toEntity(now) },
                    sync = sync.copy(lastPage = nextPage, totalPages = response.totalPages),
                )
            }
            hasMorePages(nextPage, response.totalPages)
        }
    }

    override fun observeMovieDetail(movieId: Int): Flow<MovieDetail?> =
        movieDao.observeMovieWithDetail(movieId)
            .distinctUntilChanged()
            .map { it?.toDomain(config.imageBaseUrl) }

    override suspend fun refreshMovieDetail(movieId: Int): Result<Unit> = safeCall {
        val dto = api.getMovieDetail(movieId)
        val now = clock.now().toEpochMilliseconds()
        movieDao.saveMovieWithDetail(dto.toEntity(now), dto.toDetailEntity(now))
    }

    private fun hasMorePages(currentPage: Int, totalPages: Int): Boolean =
        currentPage < minOf(totalPages, MAX_CACHED_PAGES)

    private companion object {
        const val FIRST_PAGE = 1

        /** Caps each cached category at 5 x 20 = 100 movies to bound database size. */
        const val MAX_CACHED_PAGES = 5
    }
}
