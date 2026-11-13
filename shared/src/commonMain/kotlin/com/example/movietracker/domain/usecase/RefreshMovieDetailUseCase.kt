package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.repository.MovieRepository

class RefreshMovieDetailUseCase(private val repository: MovieRepository) {
    suspend operator fun invoke(movieId: Int): Result<Unit> = repository.refreshMovieDetail(movieId)
}
