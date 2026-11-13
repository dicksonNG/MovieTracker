package com.example.movietracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.movietracker.presentation.moviedetail.MovieDetailContent
import com.example.movietracker.presentation.movielist.MovieListContent
import com.example.movietracker.presentation.preview.PreviewData

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            App()
        }
    }
}

/** Stateless: renders the Discover screen from fake data (no Koin, Room or Ktor). */
@Preview(showBackground = true)
@Composable
fun AppAndroidPreview() {
    MovieListContent(uiState = PreviewData.listContent, onAction = {}, onMovieClick = {})
}

@Preview(showBackground = true)
@Composable
fun MovieDetailPreview() {
    MovieDetailContent(uiState = PreviewData.detailContent, onAction = {}, onBack = {})
}
