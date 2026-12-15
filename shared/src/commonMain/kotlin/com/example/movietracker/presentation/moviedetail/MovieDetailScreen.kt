package com.example.movietracker.presentation.moviedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.movietracker.domain.model.MovieDetail
import com.example.movietracker.presentation.common.FullScreenLoading
import com.example.movietracker.presentation.common.FullScreenMessage
import com.example.movietracker.presentation.common.StatusBanner
import com.example.movietracker.presentation.common.SavedStatusIconButton
import com.example.movietracker.presentation.common.fullScreenMessage
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.maps.MapDestination
import com.example.movietracker.presentation.maps.rememberMapLauncher
import com.example.movietracker.presentation.movielist.formatRating
import com.example.movietracker.presentation.permission.rememberLocationPermissionRequester
import com.example.movietracker.presentation.permission.rememberOpenAppSettings
import com.example.movietracker.presentation.preview.PreviewData
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Stateful entry point for the `MovieDetail(movieId)` route. */
@Composable
fun MovieDetailRoute(
    movieId: Int,
    onBack: () -> Unit,
    viewModel: MovieDetailViewModel = koinViewModel(key = "movie-detail-$movieId") { parametersOf(movieId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val requestLocationPermission = rememberLocationPermissionRequester { granted ->
        viewModel.onAction(MovieDetailAction.LocationPermissionResult(granted))
    }
    val openAppSettings = rememberOpenAppSettings()
    val mapLauncher = rememberMapLauncher()
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(MovieDetailAction.ScreenResumed)
        onPauseOrDispose { }
    }
    MovieDetailContent(
        uiState = uiState,
        onAction = { action ->
            when (action) {
                // Platform UI side effects stay here, so MovieDetailContent remains stateless.
                MovieDetailAction.FindShowtimes -> requestLocationPermission.request()
                MovieDetailAction.OpenLocationSettings -> openAppSettings()
                is MovieDetailAction.OpenDirections ->
                    mapLauncher.openDirections(MapDestination(action.cinema.name, action.cinema.address))
                else -> viewModel.onAction(action)
            }
        },
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailContent(
    uiState: MovieDetailUiState,
    onAction: (MovieDetailAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(text = uiState.movie?.title.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (uiState.movie != null) {
                        SavedStatusIconButton(
                            status = uiState.savedStatus,
                            onClick = { onAction(MovieDetailAction.ToggleToWatch) },
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                uiState.showFullScreenLoading -> FullScreenLoading()
                uiState.showFullScreenError -> FullScreenMessage(
                    title = "Couldn't load this movie",
                    message = uiState.error!!.fullScreenMessage,
                    actionLabel = "Try again",
                    onAction = { onAction(MovieDetailAction.Retry) },
                )
                uiState.showNotFound -> FullScreenMessage(
                    title = "Movie not found",
                    message = "This movie isn't available.",
                )
                else -> MovieDetailBody(
                    movie = uiState.movie!!,
                    uiState = uiState,
                    onAction = onAction,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MovieDetailBody(
    movie: MovieDetail,
    uiState: MovieDetailUiState,
    onAction: (MovieDetailAction) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (uiState.showErrorBanner) {
            StatusBanner(
                message = if (uiState.error == UiError.Offline) {
                    "You're offline. Showing saved details."
                } else {
                    "Couldn't update details. Showing saved info."
                },
                actionLabel = "Retry",
                onAction = { onAction(MovieDetailAction.Retry) },
            )
        }
        if (uiState.isLoadingExtendedInfo) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AsyncImage(
                model = movie.backdropUrl ?: movie.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Row(modifier = Modifier.padding(horizontal = 16.dp)) {
            Box(
                modifier = Modifier
                    .offset(y = (-40).dp)
                    .width(110.dp)
                    .aspectRatio(0.67f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = movie.posterUrl,
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp).weight(1f)) {
                Text(text = movie.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (movie.originalTitle.isNotBlank() && movie.originalTitle != movie.title) {
                    Text(
                        text = movie.originalTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = listOfNotNull(movie.releaseYear, movie.runtimeMinutes?.formatRuntime(), movie.status)
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                    Text(
                        text = " ${movie.voteAverage.formatRating()} (${movie.voteCount} votes)",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-24).dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (movie.genres.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    movie.genres.forEach { genre -> AssistChip(onClick = {}, label = { Text(genre) }) }
                }
            }
            movie.tagline?.let {
                Text(text = "“$it”", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic)
            }
            SavedStatusSection(saved = uiState.saved, onAction = onAction)
            Text(text = "Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = movie.overview.ifBlank { "No overview available." },
                style = MaterialTheme.typography.bodyMedium,
            )
            // No cinema shows it nearby? Then streaming is the better answer, so it goes first.
            if (uiState.showWatchProvidersFirst) {
                WatchProvidersSection(state = uiState.watchProviders, modifier = Modifier.padding(top = 8.dp))
                ShowtimesSection(state = uiState.showtimes, onAction = onAction, modifier = Modifier.padding(top = 8.dp))
            } else {
                ShowtimesSection(state = uiState.showtimes, onAction = onAction, modifier = Modifier.padding(top = 8.dp))
                WatchProvidersSection(state = uiState.watchProviders, modifier = Modifier.padding(top = 8.dp))
            }
            Box(modifier = Modifier.height(16.dp))
        }
    }
}

private fun Int.formatRuntime(): String {
    val hours = this / 60
    val minutes = this % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

// region Previews

@Preview
@Composable
fun MovieDetailContentPreview() {
    MaterialTheme { MovieDetailContent(uiState = PreviewData.detailContent, onAction = {}, onBack = {}) }
}

@Preview
@Composable
private fun MovieDetailCachedOfflinePreview() {
    MaterialTheme { MovieDetailContent(uiState = PreviewData.detailCachedOffline, onAction = {}, onBack = {}) }
}

@Preview
@Composable
private fun MovieDetailErrorPreview() {
    MaterialTheme { MovieDetailContent(uiState = PreviewData.detailError, onAction = {}, onBack = {}) }
}

@Preview
@Composable
private fun MovieDetailWatchedNoShowtimesPreview() {
    MaterialTheme { MovieDetailContent(uiState = PreviewData.detailWatchedNoShowtimes, onAction = {}, onBack = {}) }
}

@Preview
@Composable
private fun MovieDetailWithShowtimesPreview() {
    MaterialTheme { MovieDetailContent(uiState = PreviewData.detailWithShowtimes, onAction = {}, onBack = {}) }
}

// endregion
