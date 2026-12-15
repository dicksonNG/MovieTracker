package com.example.movietracker.presentation.moviedetail

sealed interface MovieDetailAction {
    data object ToggleWishlist : MovieDetailAction
    data object Retry : MovieDetailAction
    data object DismissError : MovieDetailAction

    // Showtimes. The first two need the platform UI (permission prompt, Settings app), so the
    // Route handles them; the ViewModel only receives the outcome.
    data object FindShowtimes : MovieDetailAction
    data object OpenLocationSettings : MovieDetailAction
    data class LocationPermissionResult(val granted: Boolean) : MovieDetailAction
    /** Screen came back to the foreground, e.g. from Settings. */
    data object ScreenResumed : MovieDetailAction
    data object RefreshShowtimes : MovieDetailAction
    data class SelectShowtimeDay(val index: Int) : MovieDetailAction
}
