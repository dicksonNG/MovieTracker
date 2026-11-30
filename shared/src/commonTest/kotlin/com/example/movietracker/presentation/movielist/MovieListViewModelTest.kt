package com.example.movietracker.presentation.movielist

import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.usecase.LoadNextMoviesPageUseCase
import com.example.movietracker.domain.usecase.ObserveMoviesUseCase
import com.example.movietracker.domain.usecase.ObserveWishlistedIdsUseCase
import com.example.movietracker.domain.usecase.RefreshMoviesUseCase
import com.example.movietracker.domain.usecase.ToggleWishlistUseCase
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.testing.FakeMovieRepository
import com.example.movietracker.testing.FakeWishlistRepository
import com.example.movietracker.testing.MainDispatcherTest
import com.example.movietracker.testing.TestData
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * LEVEL 2 — ViewModel tests with fakes.
 *
 * Pattern used in every test:
 *   1. Arrange the fakes (what's cached, what the network will return).
 *   2. Create the ViewModel (its init{} starts a refresh).
 *   3. Subscribe to `uiState` (it uses WhileSubscribed, so it only computes while observed).
 *   4. Send actions with `onAction(...)`, then assert on `uiState.value`.
 */
class MovieListViewModelTest : MainDispatcherTest() {

    private val movieRepo = FakeMovieRepository()
    private val wishlistRepo = FakeWishlistRepository()

    private fun createViewModel() = MovieListViewModel(
        observeMovies = ObserveMoviesUseCase(movieRepo),
        observeWishlistedIds = ObserveWishlistedIdsUseCase(wishlistRepo),
        refreshMovies = RefreshMoviesUseCase(movieRepo),
        loadNextMoviesPage = LoadNextMoviesPageUseCase(movieRepo),
        toggleWishlist = ToggleWishlistUseCase(wishlistRepo),
    )

    /**
     * Starts collecting `uiState` for the rest of the test. `backgroundScope` is cancelled
     * automatically when the test ends, so this never leaks or hangs.
     */
    private fun TestScope.subscribe(viewModel: MovieListViewModel) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    @Test
    fun `on start it refreshes Popular and shows the cached movies`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)

        val viewModel = createViewModel()
        subscribe(viewModel)

        val state = viewModel.uiState.value
        assertEquals(listOf(MovieCategory.POPULAR), movieRepo.refreshCalls)
        assertEquals(TestData.movies.map { it.id }, state.movies.map { it.id })
        assertFalse(state.isRefreshing)
        assertTrue(state.canLoadMore)
        assertNull(state.error)
    }

    @Test
    fun `shows refreshing while the network call is in flight`() = runTest {
        val gate = CompletableDeferred<Unit>()
        movieRepo.refreshGate = gate

        val viewModel = createViewModel()
        subscribe(viewModel)

        // The fake is paused at gate.await(): the refresh has started but not finished.
        assertTrue(viewModel.uiState.value.isRefreshing)
        assertTrue(viewModel.uiState.value.showFullScreenLoading, "nothing cached yet")

        gate.complete(Unit) // let the "network" answer

        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun `offline refresh keeps cached movies on screen and reports Offline`() = runTest {
        // This is the core offline-first promise, so it deserves its own test.
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        movieRepo.refreshResult = Result.failure(DataError.NoConnection())

        val viewModel = createViewModel()
        subscribe(viewModel)

        val state = viewModel.uiState.value
        assertEquals(3, state.movies.size, "cached list must survive a failed refresh")
        assertEquals(UiError.Offline, state.error)
        assertTrue(state.showErrorBanner)
        assertFalse(state.showFullScreenError)
    }

    @Test
    fun `wishlist state is merged into movies and updates reactively`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertTrue(viewModel.uiState.value.movies.none { it.isWishlisted })

        viewModel.onAction(MovieListAction.ToggleWishlist(movieId = 2))

        // No manual refresh needed: `combine` re-emits when the wishlist flow changes.
        val wishlisted = viewModel.uiState.value.movies.filter { it.isWishlisted }.map { it.id }
        assertEquals(listOf(2), wishlisted)
    }

    @Test
    fun `selecting a category shows its list and refreshes it`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, listOf(TestData.movie(1)))
        movieRepo.setCachedMovies(MovieCategory.TOP_RATED, listOf(TestData.movie(9)))
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieListAction.SelectCategory(MovieCategory.TOP_RATED))

        val state = viewModel.uiState.value
        assertEquals(MovieCategory.TOP_RATED, state.selectedCategory)
        assertEquals(listOf(9), state.movies.map { it.id })
        assertEquals(listOf(MovieCategory.POPULAR, MovieCategory.TOP_RATED), movieRepo.refreshCalls)
    }

    @Test
    fun `load more is requested only once while a page is already loading`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        val gate = CompletableDeferred<Unit>()
        movieRepo.loadNextPageGate = gate
        val viewModel = createViewModel()
        subscribe(viewModel)

        // The grid can fire LoadMore many times while scrolling; the ViewModel must dedupe.
        viewModel.onAction(MovieListAction.LoadMore)
        viewModel.onAction(MovieListAction.LoadMore)
        viewModel.onAction(MovieListAction.LoadMore)

        assertEquals(1, movieRepo.loadNextPageCalls.size)
        assertTrue(viewModel.uiState.value.isLoadingMore)

        gate.complete(Unit)
        assertFalse(viewModel.uiState.value.isLoadingMore)
    }

    @Test
    fun `load more is not attempted again while an error is showing`() = runTest {
        // Arrange: refresh succeeds (so canLoadMore = true), but loading page 2 fails offline.
        // NOTE: an earlier version of this test made the *refresh* fail instead. It passed even
        // with the error guard deleted, because canLoadMore was still false and blocked the call
        // for a different reason. Deliberately breaking the code ("mutation check") exposed that.
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        movieRepo.loadNextPageResult = Result.failure(DataError.NoConnection())
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertTrue(viewModel.uiState.value.canLoadMore)

        viewModel.onAction(MovieListAction.LoadMore) // fails -> error is now shown
        assertEquals(UiError.Offline, viewModel.uiState.value.error)

        viewModel.onAction(MovieListAction.LoadMore) // scrolling again while offline

        // Otherwise an offline user scrolling to the bottom would trigger request after request.
        assertEquals(1, movieRepo.loadNextPageCalls.size)
    }

    @Test
    fun `retry after reconnecting clears the error`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        movieRepo.refreshResult = Result.failure(DataError.NoConnection())
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertEquals(UiError.Offline, viewModel.uiState.value.error)

        movieRepo.refreshResult = Result.success(true) // "network is back"
        viewModel.onAction(MovieListAction.Refresh)

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `a failed wishlist toggle is reported as an error`() = runTest {
        movieRepo.setCachedMovies(MovieCategory.POPULAR, TestData.movies)
        wishlistRepo.toggleError = DataError.Unknown()
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieListAction.ToggleWishlist(movieId = 1))

        assertEquals(UiError.Unknown, viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.movies.none { it.isWishlisted })
    }
}
