package com.example.movietracker.presentation.wishlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.movietracker.presentation.common.FullScreenLoading
import com.example.movietracker.presentation.common.FullScreenMessage
import com.example.movietracker.presentation.movielist.MovieCard
import com.example.movietracker.presentation.preview.PreviewData
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WishlistRoute(
    onMovieClick: (movieId: Int) -> Unit,
    viewModel: WishlistViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WishlistContent(uiState = uiState, onAction = viewModel::onAction, onMovieClick = onMovieClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistContent(
    uiState: WishlistUiState,
    onAction: (WishlistAction) -> Unit,
    onMovieClick: (movieId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(title = { Text("Wishlist", fontWeight = FontWeight.Bold) })
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                uiState.isLoading -> FullScreenLoading()
                uiState.showEmpty -> FullScreenMessage(
                    title = "Your wishlist is empty",
                    message = "Tap the heart on any movie to save it here. Saved movies are available offline.",
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(uiState.movies, key = { it.id }) { movie ->
                        MovieCard(
                            movie = movie,
                            onClick = { onMovieClick(movie.id) },
                            onToggleWishlist = { onAction(WishlistAction.ToggleWishlist(movie.id)) },
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WishlistContentPreview() {
    MaterialTheme { WishlistContent(uiState = PreviewData.wishlistContent, onAction = {}, onMovieClick = {}) }
}

@Preview
@Composable
private fun WishlistEmptyPreview() {
    MaterialTheme { WishlistContent(uiState = PreviewData.wishlistEmpty, onAction = {}, onMovieClick = {}) }
}
