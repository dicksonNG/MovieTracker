package com.example.movietracker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHost
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.example.movietracker.di.allModules
import com.example.movietracker.navhost.AppNavHost
import com.example.movietracker.ui.MovieMainScreen
import com.example.movietracker.ui.MovieMainScreenRoute
import com.example.movietracker.viewmodel.MainScreenViewModel
import org.jetbrains.compose.resources.painterResource

import movietracker.shared.generated.resources.Res
import movietracker.shared.generated.resources.compose_multiplatform
import org.koin.compose.viewmodel.koinViewModel
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import com.example.movietracker.di.allModules

@Composable
@Preview
fun App() {
    MaterialTheme {
        var showContent by remember { mutableStateOf(false) }
        val movieViewModel: MainScreenViewModel = koinViewModel()
        AppNavHost(isBottomBarVisible = true)
    }
}