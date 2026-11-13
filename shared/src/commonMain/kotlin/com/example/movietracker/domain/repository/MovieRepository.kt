package com.example.movietracker.domain.repository

import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.MovieDetail
import com.example.movietracker.domain.model.Movie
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

    suspend fun refreshMovieDetail(movieId: Int): Result<Unit>
}
