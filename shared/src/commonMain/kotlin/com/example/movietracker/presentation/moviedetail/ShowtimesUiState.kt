package com.example.movietracker.presentation.moviedetail

import com.example.movietracker.domain.model.ShowtimeDay
import com.example.movietracker.presentation.common.UiError

/** The "Showtimes near you" section of the detail screen. */
sealed interface ShowtimesUiState {
    /** Nothing requested yet: the user taps a button first, so the permission prompt has context. */
    data object Idle : ShowtimesUiState
    data object Loading : ShowtimesUiState
    data object PermissionDenied : ShowtimesUiState
    data class LocationUnavailable(val servicesDisabled: Boolean) : ShowtimesUiState
    /** Offline and nothing cached for this area. */
    data object Offline : ShowtimesUiState
    /** The search worked but nothing is showing nearby. */
    data object Empty : ShowtimesUiState
    data class Error(val error: UiError) : ShowtimesUiState

    data class Success(
        val days: List<ShowtimeDay>,
        val selectedDayIndex: Int = 0,
        /** Set when these are cached times because a refresh failed. */
        val staleError: UiError? = null,
    ) : ShowtimesUiState {
        val selectedDay: ShowtimeDay get() = days[selectedDayIndex.coerceIn(days.indices)]
    }
}
