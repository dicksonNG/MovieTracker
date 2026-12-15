package com.example.movietracker.presentation.movielist

import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.SavedStatus

sealed interface MovieListAction {
    data class SelectCategory(val category: MovieCategory) : MovieListAction
    data object Refresh : MovieListAction
    data object LoadMore : MovieListAction
    /** The card's heart: add to / remove from To Watch. */
    data class ToggleToWatch(val movieId: Int) : MovieListAction
    data object DismissError : MovieListAction

    // Search & filters (all offline, straight from Room)
    data class SearchQueryChanged(val query: String) : MovieListAction
    /** Selecting the selected genre again clears it. */
    data class SelectGenre(val genreId: Int) : MovieListAction
    /** Selecting the selected status again clears it. */
    data class SelectStatusFilter(val status: SavedStatus) : MovieListAction
    data object ClearSearch : MovieListAction
}
