package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow

class ObserveIsWishlistedUseCase(private val repository: WishlistRepository) {
    operator fun invoke(movieId: Int): Flow<Boolean> = repository.observeIsWishlisted(movieId)
}
