package com.example.movietracker.presentation.wishlist

sealed interface WishlistAction {
    data class ToggleWishlist(val movieId: Int) : WishlistAction
    data object DismissError : WishlistAction
}
