package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.repository.MovieRepository
import com.example.movietracker.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Business rule: a movie's heart comes from the wishlist, not from the movie list itself.
 *
 * This is a use case (and not just a call to the repository) because it merges two repositories,
 * and every screen that shows a movie list (Discover today, Search later) needs the same rule.
 */
class ObserveMoviesWithWishlistUseCase(
    private val movieRepository: MovieRepository,
    private val wishlistRepository: WishlistRepository,
) {
    operator fun invoke(category: MovieCategory): Flow<List<Movie>> =
        combine(
            movieRepository.observeMovies(category),
            wishlistRepository.observeWishlistedIds(),
        ) { movies, wishlistedIds ->
            movies.map { it.copy(isWishlisted = it.id in wishlistedIds) }
        }
}
