package com.example.movietracker.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.example.movietracker.ui.state.MainScreenUiState
import com.example.service.displaymodel.MovieDisplayModel
import com.example.service.local.room.table.MovieEntity
import com.example.service.remote.client.MovieHttpClient
import com.example.service.remote.paging.MoviePagingSource
import com.example.service.remote.response.MovieResponse
import com.example.service.remote.serivce.MovieService
import com.example.service.repo.MovieRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.io.IOException

sealed interface MainScreenIntent {
    data object Refresh : MainScreenIntent
    data class ChangeCategory(val category: String) : MainScreenIntent
}

class MainScreenViewModel(private val movieRepository: MovieRepository) : BaseViewModel() {
    private val _uiState = MutableStateFlow(MainScreenUiState())
    val uiState = _uiState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val moviePagingFlow: Flow<PagingData<MovieDisplayModel>> = _uiState
        .flatMapLatest { state ->
            movieRepository.getMoviesNetworkFlow(state.currentCategory)
        }.map { pagingData ->
            pagingData.map { item ->
                MovieDisplayModel(
                    id = item.id,
                    title = item.title,
                    overview = item.overview,
                    adult = item.adult,
                    posterPath = if (item.posterPath?.startsWith("/") == true) {
                        "$POST_PATH_DOMAIN${item.posterPath}"
                    } else {
                        "$POST_PATH_DOMAIN/${item.posterPath}"
                    },
                    voteCount = item.voteCount,
                    voteAverage = item.voteAverage,
                    popularity = item.popularity,
                    video = item.video,
                    releasedDate = item.releaseDate?.take(4) ?: "----"
                )
            }
        }
        .cachedIn(viewModelScope)

    companion object {
        const val POST_PATH_DOMAIN = "https://media.themoviedb.org/t/p/w440_and_h660_face"
    }

    fun handleIntent(intent: MainScreenIntent) {
        when (intent) {
            is MainScreenIntent.Refresh -> {
            }

            is MainScreenIntent.ChangeCategory -> {
                _uiState.update { it.copy(currentCategory = intent.category) }
            }
        }
    }
}