package com.example.movietracker.presentation.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.movietracker.domain.model.SavedMovie
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.presentation.common.FullScreenLoading
import com.example.movietracker.presentation.common.FullScreenMessage
import com.example.movietracker.presentation.common.RatingBar
import com.example.movietracker.presentation.common.StatusBanner
import com.example.movietracker.presentation.preview.PreviewData
import org.koin.compose.viewmodel.koinViewModel

/** Stateful entry point for the My List tab. */
@Composable
fun SavedMoviesRoute(
    onMovieClick: (movieId: Int) -> Unit,
    viewModel: SavedMoviesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SavedMoviesContent(uiState = uiState, onAction = viewModel::onAction, onMovieClick = onMovieClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedMoviesContent(
    uiState: SavedMoviesUiState,
    onAction: (SavedMoviesAction) -> Unit,
    onMovieClick: (movieId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TopAppBar(title = { Text("My List", fontWeight = FontWeight.Bold) }) },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = uiState.selectedTab.ordinal) {
                Tab(
                    selected = uiState.selectedTab == SavedStatus.TO_WATCH,
                    onClick = { onAction(SavedMoviesAction.SelectTab(SavedStatus.TO_WATCH)) },
                    text = { Text("To Watch (${uiState.toWatch.size})") },
                )
                Tab(
                    selected = uiState.selectedTab == SavedStatus.WATCHED,
                    onClick = { onAction(SavedMoviesAction.SelectTab(SavedStatus.WATCHED)) },
                    text = { Text("Watched (${uiState.watched.size})") },
                )
            }
            if (uiState.error != null) {
                StatusBanner(
                    message = "Couldn't update your list. Please try again.",
                    actionLabel = "OK",
                    onAction = { onAction(SavedMoviesAction.DismissError) },
                )
            }
            when {
                uiState.isLoading -> FullScreenLoading()
                uiState.showEmpty && uiState.selectedTab == SavedStatus.TO_WATCH -> FullScreenMessage(
                    title = "Nothing to watch yet",
                    message = "Tap the heart on any movie to add it here. Your list works offline.",
                )
                uiState.showEmpty -> FullScreenMessage(
                    title = "No watched movies yet",
                    message = "Mark a movie as watched to rate it and keep it here.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(uiState.visibleMovies, key = { it.movie.id }) { saved ->
                        SavedMovieRow(saved = saved, onAction = onAction, onClick = { onMovieClick(saved.movie.id) })
                        HorizontalDivider(modifier = Modifier.padding(start = 96.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedMovieRow(saved: SavedMovie, onAction: (SavedMoviesAction) -> Unit, onClick: () -> Unit) {
    val movie = saved.movie
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .aspectRatio(0.67f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AsyncImage(
                model = movie.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = movie.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = movie.releaseYear,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (saved.state.status) {
                SavedStatus.TO_WATCH -> FilledTonalButton(
                    onClick = { onAction(SavedMoviesAction.MarkWatched(movie.id)) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("  Watched")
                }
                SavedStatus.WATCHED -> {
                    RatingBar(
                        rating = saved.state.rating?.stars,
                        onRate = { onAction(SavedMoviesAction.SetRating(movie.id, it)) },
                        starSize = 22.dp,
                    )
                    TextButton(
                        onClick = { onAction(SavedMoviesAction.MoveToToWatch(movie.id)) },
                        contentPadding = PaddingValues(horizontal = 4.dp),
                    ) { Text("Move back to To Watch") }
                }
            }
        }
        IconButton(onClick = { onAction(SavedMoviesAction.Remove(movie.id)) }) {
            Icon(Icons.Outlined.Delete, contentDescription = "Remove ${movie.title} from my list")
        }
    }
}

// region Previews

@Preview
@Composable
private fun SavedMoviesToWatchPreview() {
    MaterialTheme { SavedMoviesContent(uiState = PreviewData.savedToWatch, onAction = {}, onMovieClick = {}) }
}

@Preview
@Composable
private fun SavedMoviesWatchedPreview() {
    MaterialTheme { SavedMoviesContent(uiState = PreviewData.savedWatched, onAction = {}, onMovieClick = {}) }
}

@Preview
@Composable
private fun SavedMoviesEmptyPreview() {
    MaterialTheme { SavedMoviesContent(uiState = PreviewData.savedEmpty, onAction = {}, onMovieClick = {}) }
}

// endregion
