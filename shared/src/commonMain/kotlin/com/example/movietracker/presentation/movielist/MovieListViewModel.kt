package com.example.movietracker.presentation.movielist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.usecase.LoadNextMoviesPageUseCase
import com.example.movietracker.domain.usecase.ObserveMoviesUseCase
import com.example.movietracker.domain.usecase.ObserveWishlistedIdsUseCase
import com.example.movietracker.domain.usecase.RefreshMoviesUseCase
import com.example.movietracker.domain.usecase.ToggleWishlistUseCase
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.common.toUiError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The list comes only from Room ([ObserveMoviesUseCase]); network refreshes just update Room and
 * report success/failure into [SyncState], so an offline failure never interrupts the list stream.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MovieListViewModel(
    private val observeMovies: ObserveMoviesUseCase,
    observeWishlistedIds: ObserveWishlistedIdsUseCase,
    private val refreshMovies: RefreshMoviesUseCase,
    private val loadNextMoviesPage: LoadNextMoviesPageUseCase,
    private val toggleWishlist: ToggleWishlistUseCase,
) : ViewModel() {

    private data class SyncState(
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val canLoadMore: Boolean = false,
        val error: UiError? = null,
    )

    private val selectedCategory = MutableStateFlow(MovieCategory.POPULAR)
    private val syncState = MutableStateFlow(SyncState(isRefreshing = true))
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null

    /** Category and its movies travel together so a switch never shows the old list under the new tab. */
    private val categoryMovies = selectedCategory.flatMapLatest { category ->
        observeMovies(category).map { movies -> category to movies }
    }

    val uiState: StateFlow<MovieListUiState> = combine(
        categoryMovies,
        observeWishlistedIds(),
        syncState,
    ) { (category, movies), wishlistedIds, sync ->
        MovieListUiState(
            selectedCategory = category,
            movies = movies.map { it.copy(isWishlisted = it.id in wishlistedIds) },
            isRefreshing = sync.isRefreshing,
            isLoadingMore = sync.isLoadingMore,
            canLoadMore = sync.canLoadMore,
            error = sync.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MovieListUiState(isRefreshing = true),
    )

    init {
        refresh()
    }

    fun onAction(action: MovieListAction) {
        when (action) {
            is MovieListAction.SelectCategory -> selectCategory(action.category)
            MovieListAction.Refresh -> refresh()
            MovieListAction.LoadMore -> loadMore()
            is MovieListAction.ToggleWishlist -> toggle(action.movieId)
            MovieListAction.DismissError -> syncState.update { it.copy(error = null) }
        }
    }

    private fun selectCategory(category: MovieCategory) {
        if (category == selectedCategory.value) return
        selectedCategory.value = category
        syncState.value = SyncState()
        refresh()
    }

    private fun refresh() {
        refreshJob?.cancel()
        loadMoreJob?.cancel()
        val category = selectedCategory.value
        syncState.update { it.copy(isRefreshing = true, isLoadingMore = false, error = null) }
        refreshJob = viewModelScope.launch {
            refreshMovies(category)
                .onSuccess { hasMore ->
                    syncState.update { it.copy(isRefreshing = false, canLoadMore = hasMore) }
                }
                .onFailure { error ->
                    syncState.update { it.copy(isRefreshing = false, error = error.toUiError()) }
                }
        }
    }

    private fun loadMore() {
        val state = syncState.value
        if (state.isRefreshing || state.isLoadingMore || !state.canLoadMore || state.error != null) return
        val category = selectedCategory.value
        syncState.update { it.copy(isLoadingMore = true) }
        loadMoreJob = viewModelScope.launch {
            loadNextMoviesPage(category)
                .onSuccess { hasMore ->
                    syncState.update { it.copy(isLoadingMore = false, canLoadMore = hasMore) }
                }
                .onFailure { error ->
                    syncState.update { it.copy(isLoadingMore = false, error = error.toUiError()) }
                }
        }
    }

    private fun toggle(movieId: Int) {
        viewModelScope.launch {
            toggleWishlist(movieId).onFailure { error ->
                syncState.update { it.copy(error = error.toUiError()) }
            }
        }
    }
}
