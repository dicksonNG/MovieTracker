package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow

class ObserveWishlistedIdsUseCase(private val repository: WishlistRepository) {
    operator fun invoke(): Flow<Set<Int>> = repository.observeWishlistedIds()
}
