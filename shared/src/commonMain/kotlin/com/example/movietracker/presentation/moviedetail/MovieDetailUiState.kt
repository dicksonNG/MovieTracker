package com.example.movietracker.presentation.moviedetail

import com.example.movietracker.domain.model.MovieDetail
import com.example.movietracker.presentation.common.UiError

data class MovieDetailUiState(
    val movieId: Int,
    /** Cached movie from Room; `null` only when it was never cached. */
    val movie: MovieDetail? = null,
    val isWishlisted: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: UiError? = null,
    val showtimes: ShowtimesUiState = ShowtimesUiState.Idle,
) {
    val showFullScreenLoading: Boolean get() = movie == null && isRefreshing
    val showFullScreenError: Boolean get() = movie == null && !isRefreshing && error != null
    val showNotFound: Boolean get() = movie == null && !isRefreshing && error == null
    val showErrorBanner: Boolean get() = movie != null && error != null
    /** Base fields are on screen; extended fields are still on their way. */
    val isLoadingExtendedInfo: Boolean get() = movie != null && !movie.hasExtendedInfo && isRefreshing
}
