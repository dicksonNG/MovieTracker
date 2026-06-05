package com.example.movietracker.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.movietracker.ui.state.MainScreenUiState
import com.example.movietracker.ui.state.PagingUiState
import com.example.movietracker.viewmodel.MainScreenViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MovieMainScreenRoute(backStackEntry: NavBackStackEntry) {
    val viewModel: MainScreenViewModel = koinViewModel(viewModelStoreOwner = backStackEntry)
    val lazyMovieItems = viewModel.moviePagingFlow.collectAsLazyPagingItems()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val completeUiState = remember(uiState, lazyMovieItems.loadState, lazyMovieItems.itemCount) {
        val refreshState = lazyMovieItems.loadState.refresh
        val appendState = lazyMovieItems.loadState.append

        val nestedPagingState = PagingUiState(
            isFirstPageLoading = refreshState is LoadState.Loading && lazyMovieItems.itemCount == 0,
            isPullToRefreshing = refreshState is LoadState.Loading && lazyMovieItems.itemCount > 0,
            isAppendingNextPage = appendState is LoadState.Loading,
            error = (refreshState as? LoadState.Error) ?: (appendState as? LoadState.Error)
        )

        MainScreenUiState(
            currentCategory = uiState.currentCategory,
            isRefreshing = uiState.isRefreshing,
            pagingState = nestedPagingState
        )
    }
    MovieMainScreen(
        moviesItem = lazyMovieItems,
        uiState = completeUiState,
        onIntent = { intent ->
            viewModel.handleIntent(intent)
        },
        onMovieClick = { id -> }
    )
}