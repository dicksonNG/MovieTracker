package com.example.movietracker.presentation.movielist

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.presentation.common.UiError

data class MovieListUiState(
    val selectedCategory: MovieCategory = MovieCategory.POPULAR,
    val categories: List<MovieCategory> = MovieCategory.entries,
    val movies: List<Movie> = emptyList(),
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val error: UiError? = null,
) {
    val showFullScreenLoading: Boolean get() = isRefreshing && movies.isEmpty()
    val showFullScreenError: Boolean get() = movies.isEmpty() && !isRefreshing && error != null
    val showEmpty: Boolean get() = movies.isEmpty() && !isRefreshing && error == null
    /** Refresh failed but cached movies are still visible. */
    val showErrorBanner: Boolean get() = movies.isNotEmpty() && error != null
}
