package com.example.movietracker.navhost

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.example.movietracker.ui.MovieMainScreenRoute
import kotlinx.serialization.Serializable

@Serializable
sealed class MainRoute() {
    @Serializable
    data object HomeLanding : MainRoute()
}

fun NavGraphBuilder.mainGraph(
    navController: NavHostController
) {
    val modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
    navigation<Main>(
        startDestination = MainRoute.HomeLanding
    ) {
        composable<MainRoute.HomeLanding> {back->
            MovieMainScreenRoute(back)
        }
    }
}