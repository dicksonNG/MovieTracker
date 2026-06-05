package com.example.movietracker.ui.state

import androidx.paging.LoadState

data class PagingUiState(
    val isFirstPageLoading: Boolean=false,
    val isPullToRefreshing: Boolean=false,
    val isAppendingNextPage: Boolean=false,
    val error: LoadState.Error?=null
)
