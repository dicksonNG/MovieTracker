package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.repository.MovieRepository
import com.example.movietracker.domain.repository.SavedMoviesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Business rule: a card's To Watch / Watched badge comes from the user's list, not from the
 * movie list itself.
 *
 * This is a use case (and not just a call to the repository) because it merges two repositories.
 * (Search does not need it: its SQL query joins the saved status in directly.)
 */
class ObserveMoviesWithSavedStatusUseCase(
    private val movieRepository: MovieRepository,
    private val savedMoviesRepository: SavedMoviesRepository,
) {
    operator fun invoke(category: MovieCategory): Flow<List<Movie>> =
        combine(
            movieRepository.observeMovies(category),
            savedMoviesRepository.observeSavedStatuses(),
        ) { movies, statuses ->
            movies.map { it.copy(savedStatus = statuses[it.id]) }
        }
}
