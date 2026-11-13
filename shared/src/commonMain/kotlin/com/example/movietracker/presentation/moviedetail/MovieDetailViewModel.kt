package com.example.movietracker.presentation.moviedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.movietracker.domain.usecase.GetMovieDetailUseCase
import com.example.movietracker.domain.usecase.ObserveIsWishlistedUseCase
import com.example.movietracker.domain.usecase.RefreshMovieDetailUseCase
import com.example.movietracker.domain.usecase.ToggleWishlistUseCase
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.common.toUiError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Cached detail (Room) + wishlist state (Room) + network refresh status are merged with `combine`.
 * The cached movie renders immediately; the API refresh only fills in extended fields when online.
 */
class MovieDetailViewModel(
    private val movieId: Int,
    getMovieDetail: GetMovieDetailUseCase,
    observeIsWishlisted: ObserveIsWishlistedUseCase,
    private val refreshMovieDetail: RefreshMovieDetailUseCase,
    private val toggleWishlist: ToggleWishlistUseCase,
) : ViewModel() {

    private data class RefreshState(val isRefreshing: Boolean = false, val error: UiError? = null)

    private val refreshState = MutableStateFlow(RefreshState(isRefreshing = true))
    private var refreshJob: Job? = null

    val uiState: StateFlow<MovieDetailUiState> = combine(
        getMovieDetail(movieId),
        observeIsWishlisted(movieId),
        refreshState,
    ) { movie, isWishlisted, refresh ->
        MovieDetailUiState(
            movieId = movieId,
            movie = movie?.copy(isWishlisted = isWishlisted),
            isWishlisted = isWishlisted,
            isRefreshing = refresh.isRefreshing,
            error = refresh.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MovieDetailUiState(movieId = movieId, isRefreshing = true),
    )

    init {
        refresh()
    }

    fun onAction(action: MovieDetailAction) {
        when (action) {
            MovieDetailAction.ToggleWishlist -> toggle()
            MovieDetailAction.Retry -> refresh()
            MovieDetailAction.DismissError -> refreshState.update { it.copy(error = null) }
        }
    }

    private fun refresh() {
        refreshJob?.cancel()
        refreshState.value = RefreshState(isRefreshing = true)
        refreshJob = viewModelScope.launch {
            val result = refreshMovieDetail(movieId)
            refreshState.value = RefreshState(isRefreshing = false, error = result.exceptionOrNull()?.toUiError())
        }
    }

    private fun toggle() {
        if (uiState.value.movie == null) return
        viewModelScope.launch {
            toggleWishlist(movieId).onFailure { error ->
                refreshState.update { it.copy(error = error.toUiError()) }
            }
        }
    }
}
