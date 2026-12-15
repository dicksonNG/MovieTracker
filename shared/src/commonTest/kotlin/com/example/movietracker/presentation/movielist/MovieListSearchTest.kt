package com.example.movietracker.presentation.movielist

import com.example.movietracker.domain.model.Genre
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.MovieSearchFilter
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.usecase.ObserveMoviesWithSavedStatusUseCase
import com.example.movietracker.testing.FakeMovieRepository
import com.example.movietracker.testing.FakeSavedMoviesRepository
import com.example.movietracker.testing.MainDispatcherTest
import com.example.movietracker.testing.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Search on the Discover screen. The interesting part is TIME: typing is debounced by 300 ms.
 *
 * `runTest` runs on virtual time (the test scheduler), so `advanceTimeBy(299)` jumps 299 ms
 * forward instantly. That lets a test prove "nothing was queried yet" and then "exactly one query
 * was sent" without really waiting. The fake repository records every filter it receives
 * ([FakeMovieRepository.searchCalls]), which is what "a query was sent to Room" means here.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MovieListSearchTest : MainDispatcherTest() {

    private val movieRepo = FakeMovieRepository().apply {
        searchableMovies = listOf(
            TestData.movie(1, "Paper Lanterns"),
            TestData.movie(2, "Paper Moon").copy(savedStatus = SavedStatus.TO_WATCH),
            TestData.movie(3, "Undertow").copy(savedStatus = SavedStatus.WATCHED),
        )
        movieGenres = mapOf(1 to setOf(18), 2 to setOf(35), 3 to setOf(18))
        genres.value = listOf(Genre(18, "Drama"), Genre(35, "Comedy"))
    }
    private val savedRepo = FakeSavedMoviesRepository()

    private fun createViewModel() = MovieListViewModel(
        observeMoviesWithSavedStatus = ObserveMoviesWithSavedStatusUseCase(movieRepo, savedRepo),
        movieRepository = movieRepo,
        savedMoviesRepository = savedRepo,
    )

    private fun TestScope.subscribe(viewModel: MovieListViewModel) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    /** The filters actually sent, ignoring the "no search" one sent at start. */
    private fun sentQueries() = movieRepo.searchCalls.filter { it.isActive }

    private fun MovieListViewModel.search() = uiState.value.search

    @Test
    fun `typing quickly sends one query after the user pauses for 300 ms`() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        listOf("p", "pa", "pap", "paper").forEach {
            viewModel.onAction(MovieListAction.SearchQueryChanged(it))
            advanceTimeBy(100) // faster than the debounce
        }
        assertEquals(emptyList(), sentQueries(), "still typing: nothing sent")
        assertEquals("paper", viewModel.search().query, "but the text field updates at once")
        assertTrue(viewModel.search().isSearching)

        advanceTimeBy(201)

        assertEquals(listOf(MovieSearchFilter(query = "paper")), sentQueries())
        assertEquals(listOf(1, 2), viewModel.search().results.map { it.id })
        assertFalse(viewModel.search().isSearching)
    }

    @Test
    fun `chips apply immediately without waiting for the debounce`() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieListAction.SelectGenre(18))
        runCurrent()

        assertEquals(listOf(MovieSearchFilter(genreId = 18)), sentQueries())
        assertEquals(listOf(1, 3), viewModel.search().results.map { it.id })

        viewModel.onAction(MovieListAction.SelectStatusFilter(SavedStatus.WATCHED))
        runCurrent()

        assertEquals(listOf(3), viewModel.search().results.map { it.id })
    }

    @Test
    fun `selecting the selected chip again turns it off`() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieListAction.SelectGenre(18))
        viewModel.onAction(MovieListAction.SelectGenre(18))
        viewModel.onAction(MovieListAction.SelectStatusFilter(SavedStatus.TO_WATCH))
        viewModel.onAction(MovieListAction.SelectStatusFilter(SavedStatus.TO_WATCH))
        runCurrent()

        assertEquals(null, viewModel.search().selectedGenreId)
        assertEquals(null, viewModel.search().statusFilter)
        assertFalse(viewModel.search().isActive)
    }

    @Test
    fun `clearing returns to the category list at once`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        val viewModel = createViewModel()
        subscribe(viewModel)
        viewModel.onAction(MovieListAction.SearchQueryChanged("paper"))
        viewModel.onAction(MovieListAction.SelectGenre(35))
        advanceTimeBy(301)
        assertTrue(viewModel.search().isActive)

        viewModel.onAction(MovieListAction.ClearSearch)
        runCurrent()

        assertFalse(viewModel.search().isActive)
        assertEquals(emptyList(), viewModel.search().results)
        assertEquals(TestData.movies.map { it.id }, viewModel.uiState.value.movies.map { it.id })
    }

    @Test
    fun `no matches is shown only once the query has really run`() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieListAction.SearchQueryChanged("zzz"))
        assertFalse(viewModel.search().showNoResults, "still debouncing: don't flash 'No matches'")

        advanceTimeBy(301)

        assertTrue(viewModel.search().showNoResults)
    }

    @Test
    fun `results keep their saved status and genres load for the chips`() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieListAction.SearchQueryChanged("paper"))
        advanceTimeBy(301)

        assertEquals(listOf(null, SavedStatus.TO_WATCH), viewModel.search().results.map { it.savedStatus })
        assertEquals(listOf("Drama", "Comedy"), viewModel.search().genres.map { it.name })
        assertEquals(1, movieRepo.refreshGenresCalls)
    }

    @Test
    fun `a failed genre refresh does not show an error`() = runTest {
        movieRepo.refreshGenresResult = Result.failure(IllegalStateException("offline"))
        val viewModel = createViewModel()
        subscribe(viewModel)

        assertEquals(null, viewModel.uiState.value.error)
    }
}
