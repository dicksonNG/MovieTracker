package com.example.movietracker.presentation.wishlist

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.presentation.common.UiError

data class WishlistUiState(
    val movies: List<Movie> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiError? = null,
) {
    val showEmpty: Boolean get() = !isLoading && movies.isEmpty()
}
