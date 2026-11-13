package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.model.MovieDetail
import com.example.movietracker.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow

/** Observes the cached detail for [movieId]; emits `null` while nothing is cached. */
class GetMovieDetailUseCase(private val repository: MovieRepository) {
    operator fun invoke(movieId: Int): Flow<MovieDetail?> = repository.observeMovieDetail(movieId)
}
