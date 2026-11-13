package com.example.movietracker.presentation.movielist

import com.example.movietracker.domain.model.MovieCategory

sealed interface MovieListAction {
    data class SelectCategory(val category: MovieCategory) : MovieListAction
    data object Refresh : MovieListAction
    data object LoadMore : MovieListAction
    data class ToggleWishlist(val movieId: Int) : MovieListAction
    data object DismissError : MovieListAction
}
