package com.example.movietracker.presentation.movielist

import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.testing.TestData
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * LEVEL 1 — UI state "derived flags". The screen just reads these booleans, so testing them
 * here means the stateless Compose code needs no logic tests of its own.
 */
class MovieListUiStateTest {

    @Test
    fun `first load with no cache shows the full screen spinner`() {
        val state = MovieListUiState(isRefreshing = true, movies = emptyList())

        assertTrue(state.showFullScreenLoading)
        assertFalse(state.showErrorBanner)
    }

    @Test
    fun `offline with cached movies shows a banner instead of a full screen error`() {
        val state = MovieListUiState(movies = TestData.movies, error = UiError.Offline)

        assertTrue(state.showErrorBanner)
        assertFalse(state.showFullScreenError)
    }

    @Test
    fun `offline with nothing cached shows a full screen error`() {
        val state = MovieListUiState(movies = emptyList(), error = UiError.Offline)

        assertTrue(state.showFullScreenError)
        assertFalse(state.showErrorBanner)
        assertFalse(state.showEmpty)
    }

    @Test
    fun `refreshing with cached movies keeps the list visible`() {
        val state = MovieListUiState(movies = TestData.movies, isRefreshing = true)

        assertFalse(state.showFullScreenLoading)
    }
}
