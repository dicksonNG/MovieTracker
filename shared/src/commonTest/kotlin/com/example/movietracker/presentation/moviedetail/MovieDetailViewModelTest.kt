package com.example.movietracker.presentation.moviedetail

import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.usecase.GetMovieDetailUseCase
import com.example.movietracker.domain.usecase.ObserveIsWishlistedUseCase
import com.example.movietracker.domain.usecase.RefreshMovieDetailUseCase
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MovieDetailViewModelTest : MainDispatcherTest() {

    private val movieId = 7
    private val movieRepo = FakeMovieRepository()
    private val wishlistRepo = FakeWishlistRepository()

    private fun createViewModel() = MovieDetailViewModel(
        movieId = movieId,
        getMovieDetail = GetMovieDetailUseCase(movieRepo),
        observeIsWishlisted = ObserveIsWishlistedUseCase(wishlistRepo),
        refreshMovieDetail = RefreshMovieDetailUseCase(movieRepo),
        toggleWishlist = ToggleWishlistUseCase(wishlistRepo),
    )

    private fun TestScope.subscribe(viewModel: MovieDetailViewModel) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    @Test
    fun `cached movie is shown immediately while extended details are still loading`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId, hasExtendedInfo = false))
        movieRepo.refreshDetailGate = CompletableDeferred() // network never answers in this test

        val viewModel = createViewModel()
        subscribe(viewModel)

        val state = viewModel.uiState.value
        assertNotNull(state.movie, "the cached base fields render without waiting for the API")
        assertTrue(state.isLoadingExtendedInfo)
        assertFalse(state.showFullScreenLoading)
        assertEquals(listOf(movieId), movieRepo.refreshDetailCalls)
    }

    @Test
    fun `offline with a cached movie shows the movie plus a banner`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        movieRepo.refreshDetailResult = Result.failure(DataError.NoConnection())

        val viewModel = createViewModel()
        subscribe(viewModel)

        val state = viewModel.uiState.value
        assertNotNull(state.movie)
        assertEquals(UiError.Offline, state.error)
        assertTrue(state.showErrorBanner)
        assertFalse(state.showFullScreenError)
    }

    @Test
    fun `offline with nothing cached shows a full screen error`() = runTest {
        movieRepo.refreshDetailResult = Result.failure(DataError.NoConnection())

        val viewModel = createViewModel()
        subscribe(viewModel)

        assertNull(viewModel.uiState.value.movie)
        assertTrue(viewModel.uiState.value.showFullScreenError)
    }

    @Test
    fun `retry fetches again and clears the error on success`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        movieRepo.refreshDetailResult = Result.failure(DataError.NoConnection())
        val viewModel = createViewModel()
        subscribe(viewModel)

        movieRepo.refreshDetailResult = Result.success(Unit)
        viewModel.onAction(MovieDetailAction.Retry)

        assertEquals(2, movieRepo.refreshDetailCalls.size)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `toggling the wishlist flips isWishlisted on the movie and the screen`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertFalse(viewModel.uiState.value.isWishlisted)

        viewModel.onAction(MovieDetailAction.ToggleWishlist)

        assertTrue(viewModel.uiState.value.isWishlisted)
        assertTrue(viewModel.uiState.value.movie!!.isWishlisted)

        viewModel.onAction(MovieDetailAction.ToggleWishlist)

        assertFalse(viewModel.uiState.value.isWishlisted)
    }

    @Test
    fun `toggle is ignored when the movie is not loaded`() = runTest {
        movieRepo.refreshDetailGate = CompletableDeferred()
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieDetailAction.ToggleWishlist)

        assertFalse(viewModel.uiState.value.isWishlisted)
    }
}
