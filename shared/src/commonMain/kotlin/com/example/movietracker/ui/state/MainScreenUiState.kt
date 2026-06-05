package com.example.movietracker.ui.state

import androidx.paging.LoadState

data class MainScreenUiState(
    val currentCategory: String = "popular",
    val isRefreshing: Boolean = false,
    val pagingState: PagingUiState = PagingUiState()
)
