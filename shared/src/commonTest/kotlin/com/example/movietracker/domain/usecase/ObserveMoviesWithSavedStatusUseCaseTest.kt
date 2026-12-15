package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.testing.FakeMovieRepository
import com.example.movietracker.testing.FakeSavedMoviesRepository
import com.example.movietracker.testing.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveMoviesWithSavedStatusUseCaseTest {

    private val movieRepo = FakeMovieRepository()

    private fun List<Movie>.statuses() = associate { it.id to it.savedStatus }

    @Test
    fun `each movie gets its own saved status`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        val saved = FakeSavedMoviesRepository(
            mapOf(1 to SavedState(SavedStatus.WATCHED), 2 to SavedState(SavedStatus.TO_WATCH)),
        )
        val useCase = ObserveMoviesWithSavedStatusUseCase(movieRepo, saved)

        val movies = useCase(MovieCategory.POPULAR).first()

        assertEquals(listOf(1, 2, 3), movies.map { it.id })
        assertEquals(mapOf(1 to SavedStatus.WATCHED, 2 to SavedStatus.TO_WATCH, 3 to null), movies.statuses())
    }

    @Test
    fun `saved movies outside this list do not leak into it`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        val useCase = ObserveMoviesWithSavedStatusUseCase(
            movieRepo,
            FakeSavedMoviesRepository(mapOf(99 to SavedState(SavedStatus.TO_WATCH))),
        )

        val movies = useCase(MovieCategory.POPULAR).first()

        assertEquals(listOf(1, 2, 3), movies.map { it.id })
        assertEquals(emptyList(), movies.filter { it.isSaved })
    }

    @Test
    fun `changing the list emits updated statuses without refreshing`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        val saved = FakeSavedMoviesRepository()
        val useCase = ObserveMoviesWithSavedStatusUseCase(movieRepo, saved)
        val emissions = mutableListOf<List<Movie>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            useCase(MovieCategory.POPULAR).toList(emissions)
        }

        saved.toggleToWatch(3)
        saved.markWatched(3)
        saved.remove(3)

        assertEquals(
            listOf(null, SavedStatus.TO_WATCH, SavedStatus.WATCHED, null),
            emissions.map { list -> list.single { it.id == 3 }.savedStatus },
        )
    }
}
