package com.example.movietracker.presentation.movielist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.movietracker.presentation.common.FullScreenLoading
import com.example.movietracker.presentation.common.FullScreenMessage
import com.example.movietracker.presentation.common.StatusBanner
import com.example.movietracker.presentation.common.bannerMessage
import com.example.movietracker.presentation.common.fullScreenMessage
import com.example.movietracker.presentation.preview.PreviewData
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import org.koin.compose.viewmodel.koinViewModel

/** Stateful entry point: connects Koin/ViewModel to the stateless [MovieListContent]. */
@Composable
fun MovieListRoute(
    onMovieClick: (movieId: Int) -> Unit,
    viewModel: MovieListViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MovieListContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        onMovieClick = onMovieClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieListContent(
    uiState: MovieListUiState,
    onAction: (MovieListAction) -> Unit,
    onMovieClick: (movieId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(text = "Discover", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Movies & Anime",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            MovieSearchBar(query = uiState.search.query, onAction = onAction)
            SearchFilterChips(search = uiState.search, onAction = onAction)

            if (uiState.search.isActive) {
                SearchResults(search = uiState.search, onAction = onAction, onMovieClick = onMovieClick)
            } else {
                CategoryChips(uiState = uiState, onAction = onAction)
                CategoryContent(uiState = uiState, onAction = onAction, onMovieClick = onMovieClick)
            }
        }
    }
}

@Composable
private fun CategoryContent(
    uiState: MovieListUiState,
    onAction: (MovieListAction) -> Unit,
    onMovieClick: (movieId: Int) -> Unit,
) {
    Column {
        if (uiState.showErrorBanner) {
            StatusBanner(
                message = uiState.error!!.bannerMessage,
                actionLabel = "Retry",
                onAction = { onAction(MovieListAction.Refresh) },
            )
        }

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing && uiState.movies.isNotEmpty(),
            onRefresh = { onAction(MovieListAction.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                uiState.showFullScreenLoading -> FullScreenLoading()
                uiState.showFullScreenError -> FullScreenMessage(
                    title = "No movies to show",
                    message = uiState.error!!.fullScreenMessage,
                    actionLabel = "Try again",
                    onAction = { onAction(MovieListAction.Refresh) },
                )
                uiState.showEmpty -> FullScreenMessage(
                    title = "Nothing here yet",
                    message = "Pull down to refresh.",
                )
                // Keyed by category: each list gets its own scroll state, so switching tabs starts at
                // the top instead of inheriting a deep offset (which would auto-trigger load-more).
                else -> key(uiState.selectedCategory) {
                    MovieGrid(uiState = uiState, onAction = onAction, onMovieClick = onMovieClick)
                }
            }
        }
    }
}

/** Results come straight from Room, so this works the same offline. No paging: the query is capped. */
@Composable
private fun SearchResults(
    search: MovieSearchUiState,
    onAction: (MovieListAction) -> Unit,
    onMovieClick: (movieId: Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (search.isSearching) "Searching…" else "${search.results.size} on this device",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { onAction(MovieListAction.ClearSearch) }) { Text("Clear") }
        }
        when {
            search.showNoResults -> FullScreenMessage(
                title = "No matches",
                message = "Search covers movies already on this device (browsed lists and your saved movies). " +
                    "Try another title or filter.",
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(search.results, key = { it.id }) { movie ->
                    MovieCard(
                        movie = movie,
                        onClick = { onMovieClick(movie.id) },
                        onToggleToWatch = { onAction(MovieListAction.ToggleToWatch(movie.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryChips(uiState: MovieListUiState, onAction: (MovieListAction) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(uiState.categories, key = { it.name }) { category ->
            FilterChip(
                selected = category == uiState.selectedCategory,
                onClick = { onAction(MovieListAction.SelectCategory(category)) },
                label = { Text(category.displayName) },
            )
        }
    }
}

@Composable
private fun MovieGrid(
    uiState: MovieListUiState,
    onAction: (MovieListAction) -> Unit,
    onMovieClick: (movieId: Int) -> Unit,
    gridState: LazyGridState = rememberLazyGridState(),
) {
    LoadMoreEffect(gridState = gridState, onLoadMore = { onAction(MovieListAction.LoadMore) })

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(uiState.movies, key = { it.id }) { movie ->
            MovieCard(
                movie = movie,
                onClick = { onMovieClick(movie.id) },
                onToggleToWatch = { onAction(MovieListAction.ToggleToWatch(movie.id)) },
            )
        }
        if (uiState.isLoadingMore) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/** Requests the next page when the user scrolls near the end; the ViewModel dedupes requests. */
@Composable
private fun LoadMoreEffect(gridState: LazyGridState, onLoadMore: () -> Unit, threshold: Int = 6) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(gridState) {
        snapshotFlow {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount to lastVisible
        }
            .distinctUntilChanged()
            .filter { (total, lastVisible) -> total > 0 && lastVisible >= total - threshold }
            .collect { currentOnLoadMore() }
    }
}

// region Previews

@Preview
@Composable
private fun MovieListContentPreview() {
    MaterialTheme { MovieListContent(uiState = PreviewData.listContent, onAction = {}, onMovieClick = {}) }
}

@Preview
@Composable
private fun MovieListOfflineWithCachePreview() {
    MaterialTheme { MovieListContent(uiState = PreviewData.listOfflineWithCache, onAction = {}, onMovieClick = {}) }
}

@Preview
@Composable
private fun MovieListOfflineEmptyPreview() {
    MaterialTheme { MovieListContent(uiState = PreviewData.listOfflineEmpty, onAction = {}, onMovieClick = {}) }
}

@Preview
@Composable
private fun MovieListSearchPreview() {
    MaterialTheme { MovieListContent(uiState = PreviewData.searchActive, onAction = {}, onMovieClick = {}) }
}

@Preview
@Composable
private fun MovieListSearchNoResultsPreview() {
    MaterialTheme { MovieListContent(uiState = PreviewData.searchNoResults, onAction = {}, onMovieClick = {}) }
}

@Preview
@Composable
private fun MovieListLoadingPreview() {
    MaterialTheme { MovieListContent(uiState = PreviewData.listLoading, onAction = {}, onMovieClick = {}) }
}

// endregion
