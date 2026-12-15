package com.example.movietracker.presentation.saved

import com.example.movietracker.domain.model.SavedMovie
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.presentation.common.UiError

data class SavedMoviesUiState(
    val selectedTab: SavedStatus = SavedStatus.TO_WATCH,
    val toWatch: List<SavedMovie> = emptyList(),
    val watched: List<SavedMovie> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiError? = null,
) {
    val visibleMovies: List<SavedMovie>
        get() = if (selectedTab == SavedStatus.TO_WATCH) toWatch else watched
    val showEmpty: Boolean get() = !isLoading && visibleMovies.isEmpty()
}
