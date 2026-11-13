package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.repository.WishlistRepository

/** Success value: the new wishlisted state. */
class ToggleWishlistUseCase(private val repository: WishlistRepository) {
    suspend operator fun invoke(movieId: Int): Result<Boolean> = repository.toggle(movieId)
}
