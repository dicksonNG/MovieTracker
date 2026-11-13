package com.example.movietracker.presentation.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.movietracker.domain.usecase.ObserveWishlistUseCase
import com.example.movietracker.domain.usecase.ToggleWishlistUseCase
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.common.toUiError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Wishlist is purely local, so it works fully offline. */
class WishlistViewModel(
    observeWishlist: ObserveWishlistUseCase,
    private val toggleWishlist: ToggleWishlistUseCase,
) : ViewModel() {

    private val error = MutableStateFlow<UiError?>(null)

    val uiState: StateFlow<WishlistUiState> = combine(observeWishlist(), error) { movies, error ->
        WishlistUiState(movies = movies, isLoading = false, error = error)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WishlistUiState(isLoading = true),
    )

    fun onAction(action: WishlistAction) {
        when (action) {
            is WishlistAction.ToggleWishlist -> viewModelScope.launch {
                toggleWishlist(action.movieId).onFailure { error.value = it.toUiError() }
            }
            WishlistAction.DismissError -> error.value = null
        }
    }
}
