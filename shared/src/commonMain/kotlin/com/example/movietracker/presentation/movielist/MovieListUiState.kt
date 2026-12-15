package com.example.movietracker.presentation.movielist

import com.example.movietracker.domain.model.Genre
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.presentation.common.UiError

data class MovieListUiState(
    val selectedCategory: MovieCategory = MovieCategory.POPULAR,
    val categories: List<MovieCategory> = MovieCategory.entries,
    val movies: List<Movie> = emptyList(),
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val error: UiError? = null,
    val search: MovieSearchUiState = MovieSearchUiState(),
) {
    val showFullScreenLoading: Boolean get() = isRefreshing && movies.isEmpty()
    val showFullScreenError: Boolean get() = movies.isEmpty() && !isRefreshing && error != null
    val showEmpty: Boolean get() = movies.isEmpty() && !isRefreshing && error == null
    /** Refresh failed but cached movies are still visible. */
    val showErrorBanner: Boolean get() = movies.isNotEmpty() && error != null
}

/** Offline search over cached movies. While [isActive], it replaces the category list. */
data class MovieSearchUiState(
    /** What the user typed, shown immediately (the query itself is debounced). */
    val query: String = "",
    val selectedGenreId: Int? = null,
    /** `null` = any movie, saved or not. */
    val statusFilter: SavedStatus? = null,
    /** Empty until genre names were fetched once; then cached for offline use. */
    val genres: List<Genre> = emptyList(),
    val results: List<Movie> = emptyList(),
    /** The results don't match the current input yet (typing is debounced by 300 ms). */
    val isSearching: Boolean = false,
) {
    val isActive: Boolean get() = query.isNotBlank() || selectedGenreId != null || statusFilter != null
    val showNoResults: Boolean get() = isActive && !isSearching && results.isEmpty()
}
