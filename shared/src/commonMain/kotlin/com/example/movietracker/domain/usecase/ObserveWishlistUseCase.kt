package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ObserveWishlistUseCase(private val repository: WishlistRepository) {
    operator fun invoke(): Flow<List<Movie>> =
        repository.observeWishlist().map { movies -> movies.map { it.copy(isWishlisted = true) } }
}
