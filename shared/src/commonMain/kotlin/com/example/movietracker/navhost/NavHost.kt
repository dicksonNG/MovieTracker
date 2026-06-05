package com.example.movietracker.navhost

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable

@Serializable
object Main

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    isBottomBarVisible: Boolean = true
) {
    NavHost(
        navController = navController,
        startDestination = Main
    ) {
        mainGraph(navController)
    }
}