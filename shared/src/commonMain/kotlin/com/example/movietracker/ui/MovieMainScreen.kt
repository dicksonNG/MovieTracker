package com.example.movietracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.example.movietracker.ui.state.MainScreenUiState
import com.example.movietracker.viewmodel.MainScreenIntent
import com.example.movietracker.viewmodel.MainScreenViewModel
import com.example.service.displaymodel.MovieDisplayModel
import io.ktor.websocket.Frame

@Composable
fun MovieMainScreen(
    moviesItem: LazyPagingItems<MovieDisplayModel>,
    uiState: MainScreenUiState,
    onIntent: (MainScreenIntent) -> Unit,
    onMovieClick: (id: Int) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var retryCount by rememberSaveable { mutableStateOf(0) }
    PullToRefreshBox(
        isRefreshing = uiState.pagingState.isPullToRefreshing,
        onRefresh = {
            onIntent(MainScreenIntent.Refresh)
            moviesItem.refresh()
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                LargeTopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Discover",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Movies & Anime",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            }
        ) { innerPadding ->
            if (uiState.pagingState.isFirstPageLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        start = 16.dp,
                        end = 16.dp,
                        bottom = innerPadding.calculateBottomPadding() + 16.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        count = moviesItem.itemCount,
                        key = { index -> index }
                    ) { index ->
                        val movie = moviesItem[index]
                        if (movie != null) {
                            MovieCard(
                                movie = movie,
                                modifier = Modifier,
                                onClick = {
                                    onMovieClick(movie.id)
                                    println("Clicked ${movie.title}")
                                }
                            )
                        }
                    }
                    if (uiState.pagingState.isAppendingNextPage) {
                        item(span = { GridItemSpan(this.maxLineSpan) }) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                uiState.pagingState.error?.let { errorState ->
                    if (retryCount < 3) {
                        retryCount++
                        moviesItem.retry()
                    } else {
                        println("已經連續失敗 3 次，暫停點擊")
                    }
                }
            }
        }
    }
}