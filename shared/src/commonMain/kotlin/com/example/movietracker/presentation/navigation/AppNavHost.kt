package com.example.movietracker.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.movietracker.presentation.moviedetail.MovieDetailRoute
import com.example.movietracker.presentation.movielist.MovieListRoute
import com.example.movietracker.presentation.saved.SavedMoviesRoute

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = TopLevelDestination.entries.any { currentDestination.isTopLevel(it) }

    val openDetail: (Int) -> Unit = { movieId -> navController.navigate(AppRoute.MovieDetail(movieId)) }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                AppBottomBar(
                    currentDestination = currentDestination,
                    onNavigate = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        // Each screen draws its own top bar (status-bar insets); only the bottom is padded here.
        NavHost(
            navController = navController,
            startDestination = AppRoute.Discover,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            composable<AppRoute.Discover> {
                MovieListRoute(onMovieClick = openDetail)
            }
            composable<AppRoute.MyList> {
                SavedMoviesRoute(onMovieClick = openDetail)
            }
            composable<AppRoute.MovieDetail> { entry ->
                val route = entry.toRoute<AppRoute.MovieDetail>()
                MovieDetailRoute(movieId = route.movieId, onBack = { navController.navigateUp() })
            }
        }
    }
}
