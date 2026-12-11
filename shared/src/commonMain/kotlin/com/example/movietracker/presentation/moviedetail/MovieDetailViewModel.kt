package com.example.movietracker.presentation.moviedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.movietracker.domain.repository.MovieRepository
import com.example.movietracker.domain.repository.WishlistRepository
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
 *
 * No use case here: every call is a plain repository call, and the detail + wishlist merge is only
 * needed by this screen. Extract one if another screen starts needing the same logic.
 */
class MovieDetailViewModel(
    private val movieId: Int,
    private val movieRepository: MovieRepository,
    private val wishlistRepository: WishlistRepository,
) : ViewModel() {

    private data class RefreshState(val isRefreshing: Boolean = false, val error: UiError? = null)

    private val refreshState = MutableStateFlow(RefreshState(isRefreshing = true))
    private var refreshJob: Job? = null

    val uiState: StateFlow<MovieDetailUiState> = combine(
        movieRepository.observeMovieDetail(movieId),
        wishlistRepository.observeIsWishlisted(movieId),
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
            val result = movieRepository.refreshMovieDetail(movieId)
            refreshState.value = RefreshState(isRefreshing = false, error = result.exceptionOrNull()?.toUiError())
        }
    }

    private fun toggle() {
        if (uiState.value.movie == null) return
        viewModelScope.launch {
            wishlistRepository.toggle(movieId).onFailure { error ->
                refreshState.update { it.copy(error = error.toUiError()) }
            }
        }
    }
}
