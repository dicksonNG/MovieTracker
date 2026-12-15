package com.example.movietracker.presentation.moviedetail

import com.example.movietracker.domain.model.CinemaShowtime

sealed interface MovieDetailAction {
    data object Retry : MovieDetailAction
    data object DismissError : MovieDetailAction

    // The user's list (all offline)
    /** Heart: not saved -> To Watch -> removed. Does nothing on a watched movie. */
    data object ToggleToWatch : MovieDetailAction
    data object MarkWatched : MovieDetailAction
    /** 1–5, or `null` to clear the rating. */
    data class SetRating(val stars: Int?) : MovieDetailAction
    data object MoveToToWatch : MovieDetailAction
    data object RemoveFromList : MovieDetailAction

    // Showtimes. FindShowtimes, OpenLocationSettings and OpenDirections need the platform
    // (permission prompt, Settings app, map app), so the Route handles them; the ViewModel only
    // receives outcomes.
    data object FindShowtimes : MovieDetailAction
    data object OpenLocationSettings : MovieDetailAction
    data class OpenDirections(val cinema: CinemaShowtime) : MovieDetailAction
    data class LocationPermissionResult(val granted: Boolean) : MovieDetailAction
    /** Screen came back to the foreground, e.g. from Settings. */
    data object ScreenResumed : MovieDetailAction
    data object RefreshShowtimes : MovieDetailAction
    data class SelectShowtimeDay(val index: Int) : MovieDetailAction
}
