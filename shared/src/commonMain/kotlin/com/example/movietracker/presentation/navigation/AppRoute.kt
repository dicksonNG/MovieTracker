package com.example.movietracker.presentation.navigation

import kotlinx.serialization.Serializable

/** Type-safe routes. Only primitive IDs are passed between destinations. */
@Serializable
sealed interface AppRoute {
    @Serializable
    data object Discover : AppRoute

    @Serializable
    data object Wishlist : AppRoute

    @Serializable
    data class MovieDetail(val movieId: Int) : AppRoute
}
