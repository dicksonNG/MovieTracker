package com.example.movietracker.presentation.movielist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.MovieSearchFilter
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.repository.MovieRepository
import com.example.movietracker.domain.repository.SavedMoviesRepository
import com.example.movietracker.domain.usecase.ObserveMoviesWithSavedStatusUseCase
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.common.toUiError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The list comes only from Room ([ObserveMoviesWithSavedStatusUseCase]); network refreshes just
 * update Room and report success/failure into [SyncState], so an offline failure never interrupts it.
 *
 * Search is a reactive Room query too: typing is debounced by [SEARCH_DEBOUNCE_MS], chip taps
 * apply at once, and every change re-runs the SQL (`flatMapLatest` drops the previous query).
 * No network is involved, so it behaves the same offline.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MovieListViewModel(
    private val observeMoviesWithSavedStatus: ObserveMoviesWithSavedStatusUseCase,
    private val movieRepository: MovieRepository,
    private val savedMoviesRepository: SavedMoviesRepository,
) : ViewModel() {

    private data class SyncState(
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val canLoadMore: Boolean = false,
        val error: UiError? = null,
    )

    private data class SearchChips(val genreId: Int? = null, val status: SavedStatus? = null)

    private val selectedCategory = MutableStateFlow(MovieCategory.POPULAR)
    private val syncState = MutableStateFlow(SyncState(isRefreshing = true))
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null

    private val searchQuery = MutableStateFlow("")
    private val searchChips = MutableStateFlow(SearchChips())

    /** Category and its movies travel together so a switch never shows the old list under the new tab. */
    private val categoryMovies = selectedCategory.flatMapLatest { category ->
        observeMoviesWithSavedStatus(category).map { movies -> category to movies }
    }

    /** What the user has entered right now (not debounced), for the text field and chips. */
    private val searchInput: Flow<MovieSearchFilter> = combine(searchQuery, searchChips) { query, chips ->
        MovieSearchFilter(query = query.trim(), genreId = chips.genreId, status = chips.status)
    }

    /** The filter actually sent to Room: the query waits until typing pauses; clearing it doesn't wait. */
    private val appliedFilter: Flow<MovieSearchFilter> = combine(
        searchQuery
            .map { it.trim() }
            .debounce { query -> if (query.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
            .distinctUntilChanged(),
        searchChips,
    ) { query, chips -> MovieSearchFilter(query = query, genreId = chips.genreId, status = chips.status) }
        .distinctUntilChanged()

    /** Results tagged with the filter that produced them, so the UI can tell when they are stale. */
    private val searchResults: Flow<Pair<MovieSearchFilter, List<Movie>>> = appliedFilter.flatMapLatest { filter ->
        movieRepository.searchCachedMovies(filter).map { filter to it }
    }

    val uiState: StateFlow<MovieListUiState> = combine(
        categoryMovies,
        syncState,
        searchInput,
        searchResults,
        movieRepository.observeGenres(),
    ) { (category, movies), sync, input, (resultFilter, results), genres ->
        MovieListUiState(
            selectedCategory = category,
            movies = movies,
            isRefreshing = sync.isRefreshing,
            isLoadingMore = sync.isLoadingMore,
            canLoadMore = sync.canLoadMore,
            error = sync.error,
            search = MovieSearchUiState(
                query = searchQuery.value,
                selectedGenreId = input.genreId,
                statusFilter = input.status,
                genres = genres,
                results = if (input.isActive) results else emptyList(),
                isSearching = input.isActive && resultFilter != input,
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MovieListUiState(isRefreshing = true),
    )

    init {
        refresh()
        // Genre names for the filter chips. Cached for a week; a failure just leaves the old names.
        viewModelScope.launch { movieRepository.refreshGenres() }
    }

    fun onAction(action: MovieListAction) {
        when (action) {
            is MovieListAction.SelectCategory -> selectCategory(action.category)
            MovieListAction.Refresh -> refresh()
            MovieListAction.LoadMore -> loadMore()
            is MovieListAction.ToggleToWatch -> toggleToWatch(action.movieId)
            MovieListAction.DismissError -> syncState.update { it.copy(error = null) }

            is MovieListAction.SearchQueryChanged -> searchQuery.value = action.query
            is MovieListAction.SelectGenre -> searchChips.update {
                it.copy(genreId = action.genreId.takeUnless { id -> id == it.genreId })
            }
            is MovieListAction.SelectStatusFilter -> searchChips.update {
                it.copy(status = action.status.takeUnless { status -> status == it.status })
            }
            MovieListAction.ClearSearch -> {
                searchQuery.value = ""
                searchChips.value = SearchChips()
            }
        }
    }

    private fun selectCategory(category: MovieCategory) {
        if (category == selectedCategory.value) return
        selectedCategory.value = category
        syncState.value = SyncState()
        refresh()
    }

    private fun refresh() {
        refreshJob?.cancel()
        loadMoreJob?.cancel()
        val category = selectedCategory.value
        syncState.update { it.copy(isRefreshing = true, isLoadingMore = false, error = null) }
        refreshJob = viewModelScope.launch {
            movieRepository.refreshMovies(category)
                .onSuccess { hasMore ->
                    syncState.update { it.copy(isRefreshing = false, canLoadMore = hasMore) }
                }
                .onFailure { error ->
                    syncState.update { it.copy(isRefreshing = false, error = error.toUiError()) }
                }
        }
    }

    private fun loadMore() {
        val state = syncState.value
        if (state.isRefreshing || state.isLoadingMore || !state.canLoadMore || state.error != null) return
        val category = selectedCategory.value
        syncState.update { it.copy(isLoadingMore = true) }
        loadMoreJob = viewModelScope.launch {
            movieRepository.loadNextPage(category)
                .onSuccess { hasMore ->
                    syncState.update { it.copy(isLoadingMore = false, canLoadMore = hasMore) }
                }
                .onFailure { error ->
                    syncState.update { it.copy(isLoadingMore = false, error = error.toUiError()) }
                }
        }
    }

    private fun toggleToWatch(movieId: Int) {
        viewModelScope.launch {
            savedMoviesRepository.toggleToWatch(movieId).onFailure { error ->
                syncState.update { it.copy(error = error.toUiError()) }
            }
        }
    }

    internal companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
