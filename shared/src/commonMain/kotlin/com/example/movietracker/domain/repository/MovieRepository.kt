package com.example.movietracker.domain.repository

import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.MovieDetail
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.Genre
import com.example.movietracker.domain.model.MovieSearchFilter
import com.example.movietracker.domain.model.RegionalWatchProviders
import kotlinx.coroutines.flow.Flow

/**
 * Offline-first movie source. Every `observe*` stream reads from the local database (the single
 * source of truth); `refresh*` / `load*` functions only update that database from the network and
 * report the outcome. Failures are reported as [com.example.movietracker.domain.model.DataError].
 */
interface MovieRepository {
    fun observeMovies(category: MovieCategory): Flow<List<Movie>>

    /** Replaces the cached first page of [category]. Success value: whether more pages exist. */
    suspend fun refreshMovies(category: MovieCategory): Result<Boolean>

    /** Appends the next page of [category]. Success value: whether more pages exist. */
    suspend fun loadNextPage(category: MovieCategory): Result<Boolean>

    /** Emits `null` while the movie is not cached at all. */
    fun observeMovieDetail(movieId: Int): Flow<MovieDetail?>

    /**
     * Fetches the detail and the device region's watch providers in one request and saves both
     * in one transaction.
     */
    suspend fun refreshMovieDetail(movieId: Int): Result<Unit>

    /** Watch providers for the device region. Emits `null` until they were fetched once. */
    fun observeWatchProviders(movieId: Int): Flow<RegionalWatchProviders?>

    /**
     * Searches every cached movie (all categories and saved movies) without the network.
     * Each result carries its saved status. Empty while [filter] is not active.
     */
    fun searchCachedMovies(filter: MovieSearchFilter): Flow<List<Movie>>

    /** Genre names, cached so filters work offline. */
    fun observeGenres(): Flow<List<Genre>>

    /** Updates the genre names if the cache is older than a week (or [force]). */
    suspend fun refreshGenres(force: Boolean = false): Result<Unit>
}
