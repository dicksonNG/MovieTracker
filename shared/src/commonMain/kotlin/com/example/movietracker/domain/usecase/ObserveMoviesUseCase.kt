package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow

class ObserveMoviesUseCase(private val repository: MovieRepository) {
    operator fun invoke(category: MovieCategory): Flow<List<Movie>> = repository.observeMovies(category)
}
