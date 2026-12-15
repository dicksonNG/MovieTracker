package com.example.movietracker.presentation.moviedetail

import com.example.movietracker.domain.model.MovieDetail
import com.example.movietracker.domain.model.RegionalWatchProviders
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.presentation.common.UiError

data class MovieDetailUiState(
    val movieId: Int,
    /** Cached movie from Room; `null` only when it was never cached. */
    val movie: MovieDetail? = null,
    /** The user's list entry; `null` = not saved. */
    val saved: SavedState? = null,
    val isRefreshing: Boolean = false,
    val error: UiError? = null,
    val showtimes: ShowtimesUiState = ShowtimesUiState.Idle,
    val watchProviders: WatchProvidersUiState = WatchProvidersUiState.Loading,
) {
    val savedStatus: SavedStatus? get() = saved?.status
    val showFullScreenLoading: Boolean get() = movie == null && isRefreshing
    val showFullScreenError: Boolean get() = movie == null && !isRefreshing && error != null
    val showNotFound: Boolean get() = movie == null && !isRefreshing && error == null
    val showErrorBanner: Boolean get() = movie != null && error != null
    /** Base fields are on screen; extended fields are still on their way. */
    val isLoadingExtendedInfo: Boolean get() = movie != null && !movie.hasExtendedInfo && isRefreshing

    /** With no cinema showing it nearby, streaming is the more useful answer, so it moves up. */
    val showWatchProvidersFirst: Boolean
        get() = showtimes is ShowtimesUiState.Empty && watchProviders is WatchProvidersUiState.Content
}

sealed interface WatchProvidersUiState {
    /** Never fetched, and the detail request is on its way. */
    data object Loading : WatchProvidersUiState

    /** Never fetched, and the last request failed (usually offline). */
    data class Unavailable(val error: UiError) : WatchProvidersUiState

    /** Fetched: nothing streams, rents or sells it in [region]. */
    data class Empty(val region: String) : WatchProvidersUiState

    data class Content(val providers: RegionalWatchProviders) : WatchProvidersUiState
}
