package com.example.movietracker

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.example.movietracker.presentation.navigation.AppNavHost

/** Root composable. Requires Koin to be started (`initKoin`); previews use the stateless `*Content` screens instead. */
@Composable
fun App() {
    MaterialTheme {
        AppNavHost()
    }
}
