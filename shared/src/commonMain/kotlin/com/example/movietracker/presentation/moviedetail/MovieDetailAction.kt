package com.example.movietracker.presentation.moviedetail

sealed interface MovieDetailAction {
    data object ToggleWishlist : MovieDetailAction
    data object Retry : MovieDetailAction
    data object DismissError : MovieDetailAction
}
