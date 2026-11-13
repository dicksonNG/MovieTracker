package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.repository.MovieRepository

/** Success value: whether more pages can be loaded. */
class LoadNextMoviesPageUseCase(private val repository: MovieRepository) {
    suspend operator fun invoke(category: MovieCategory): Result<Boolean> = repository.loadNextPage(category)
}
