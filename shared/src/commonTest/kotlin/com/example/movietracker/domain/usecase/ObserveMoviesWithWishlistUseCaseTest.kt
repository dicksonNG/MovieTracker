package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.testing.FakeMovieRepository
import com.example.movietracker.testing.FakeWishlistRepository
import com.example.movietracker.testing.TestData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A use case with real logic is easy to test on its own: two fakes in, one Flow out.
 * No ViewModel, no dispatcher setup, no UI.
 */
class ObserveMoviesWithWishlistUseCaseTest {

    private val movieRepo = FakeMovieRepository()

    private fun List<Movie>.wishlistedIds() = filter { it.isWishlisted }.map { it.id }

    @Test
    fun `only movies in the wishlist get a heart`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        val useCase = ObserveMoviesWithWishlistUseCase(movieRepo, FakeWishlistRepository(setOf(2)))

        val movies = useCase(MovieCategory.POPULAR).first()

        assertEquals(listOf(1, 2, 3), movies.map { it.id })
        assertEquals(listOf(2), movies.wishlistedIds())
    }

    @Test
    fun `wishlisted movies outside this list do not leak into it`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        val useCase = ObserveMoviesWithWishlistUseCase(movieRepo, FakeWishlistRepository(setOf(99)))

        val movies = useCase(MovieCategory.POPULAR).first()

        assertEquals(listOf(1, 2, 3), movies.map { it.id })
        assertEquals(emptyList(), movies.wishlistedIds())
    }

    @Test
    fun `toggling the wishlist emits an updated list without refreshing`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        val wishlistRepo = FakeWishlistRepository()
        val useCase = ObserveMoviesWithWishlistUseCase(movieRepo, wishlistRepo)
        val emissions = mutableListOf<List<Movie>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            useCase(MovieCategory.POPULAR).toList(emissions)
        }

        wishlistRepo.toggle(3)
        wishlistRepo.toggle(3)

        assertEquals(
            listOf(emptyList(), listOf(3), emptyList()),
            emissions.map { it.wishlistedIds() },
        )
    }
}
