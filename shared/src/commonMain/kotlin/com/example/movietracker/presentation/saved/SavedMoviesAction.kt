package com.example.movietracker.presentation.saved

import com.example.movietracker.domain.model.SavedStatus

sealed interface SavedMoviesAction {
    data class SelectTab(val tab: SavedStatus) : SavedMoviesAction
    data class MarkWatched(val movieId: Int) : SavedMoviesAction
    /** 1–5, or `null` to clear. */
    data class SetRating(val movieId: Int, val stars: Int?) : SavedMoviesAction
    data class MoveToToWatch(val movieId: Int) : SavedMoviesAction
    data class Remove(val movieId: Int) : SavedMoviesAction
    data object DismissError : SavedMoviesAction
}
