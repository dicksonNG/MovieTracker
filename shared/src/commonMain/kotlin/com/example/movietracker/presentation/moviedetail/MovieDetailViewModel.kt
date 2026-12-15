package com.example.movietracker.presentation.moviedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.model.LocationError
import com.example.movietracker.domain.model.ShowtimesLookup
import com.example.movietracker.domain.repository.MovieRepository
import com.example.movietracker.domain.model.UserRating
import com.example.movietracker.domain.repository.SavedMoviesRepository
import com.example.movietracker.domain.usecase.GetNearbyShowtimesUseCase
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.common.toUiError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Cached detail (Room) + saved state (Room) + watch providers (Room) + network refresh status +
 * nearby showtimes are merged with `combine` into one [uiState]. The cached movie renders
 * immediately; the API refresh only fills in extended fields and providers when online.
 *
 * Detail, saved state and providers are plain repository calls (only this screen merges them).
 * Showtimes go through [GetNearbyShowtimesUseCase] because that joins the device location with a
 * repository.
 */
class MovieDetailViewModel(
    private val movieId: Int,
    private val movieRepository: MovieRepository,
    private val savedMoviesRepository: SavedMoviesRepository,
    private val getNearbyShowtimes: GetNearbyShowtimesUseCase,
) : ViewModel() {

    private data class RefreshState(val isRefreshing: Boolean = false, val error: UiError? = null)

    private val refreshState = MutableStateFlow(RefreshState(isRefreshing = true))
    private val showtimes = MutableStateFlow<ShowtimesUiState>(ShowtimesUiState.Idle)
    private var refreshJob: Job? = null
    private var showtimesJob: Job? = null

    /** Providers only need the refresh status to tell "loading" from "offline" before the first fetch. */
    private val watchProviders = combine(
        movieRepository.observeWatchProviders(movieId),
        refreshState,
    ) { providers, refresh ->
        when {
            providers == null && refresh.isRefreshing -> WatchProvidersUiState.Loading
            providers == null -> WatchProvidersUiState.Unavailable(refresh.error ?: UiError.Unknown)
            providers.isEmpty -> WatchProvidersUiState.Empty(providers.region)
            else -> WatchProvidersUiState.Content(providers)
        }
    }

    val uiState: StateFlow<MovieDetailUiState> = combine(
        movieRepository.observeMovieDetail(movieId),
        savedMoviesRepository.observeSavedState(movieId),
        refreshState,
        showtimes,
        watchProviders,
    ) { movie, saved, refresh, showtimes, providers ->
        MovieDetailUiState(
            movieId = movieId,
            movie = movie,
            saved = saved,
            isRefreshing = refresh.isRefreshing,
            error = refresh.error,
            showtimes = showtimes,
            watchProviders = providers,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MovieDetailUiState(movieId = movieId, isRefreshing = true),
    )

    init {
        refresh()
        // Permission was given before: no need to make the user tap again.
        if (getNearbyShowtimes.hasLocationPermission()) loadShowtimes(forceRefresh = false)
    }

    fun onAction(action: MovieDetailAction) {
        when (action) {
            MovieDetailAction.ToggleToWatch -> updateList { savedMoviesRepository.toggleToWatch(movieId) }
            MovieDetailAction.MarkWatched -> updateList { savedMoviesRepository.markWatched(movieId) }
            is MovieDetailAction.SetRating -> {
                // Anything outside 1–5 is ignored rather than clearing the rating by accident.
                val rating = action.stars?.let { UserRating.of(it) ?: return }
                updateList { savedMoviesRepository.setRating(movieId, rating) }
            }
            MovieDetailAction.MoveToToWatch -> updateList { savedMoviesRepository.moveToToWatch(movieId) }
            MovieDetailAction.RemoveFromList -> updateList { savedMoviesRepository.remove(movieId) }
            MovieDetailAction.Retry -> refresh()
            MovieDetailAction.DismissError -> refreshState.update { it.copy(error = null) }

            is MovieDetailAction.LocationPermissionResult ->
                if (action.granted) loadShowtimes(forceRefresh = false)
                else showtimes.value = ShowtimesUiState.PermissionDenied
            MovieDetailAction.ScreenResumed ->
                // Back from Settings with permission now on: carry on without another tap.
                if (showtimes.value == ShowtimesUiState.PermissionDenied && getNearbyShowtimes.hasLocationPermission()) {
                    loadShowtimes(forceRefresh = false)
                }
            MovieDetailAction.RefreshShowtimes -> loadShowtimes(forceRefresh = true)
            is MovieDetailAction.SelectShowtimeDay -> showtimes.update { state ->
                if (state is ShowtimesUiState.Success && action.index in state.days.indices) {
                    state.copy(selectedDayIndex = action.index)
                } else {
                    state
                }
            }

            // Platform UI work, handled by MovieDetailRoute before it reaches here.
            MovieDetailAction.FindShowtimes,
            MovieDetailAction.OpenLocationSettings,
            is MovieDetailAction.OpenDirections,
            -> Unit
        }
    }

    private fun refresh() {
        refreshJob?.cancel()
        refreshState.value = RefreshState(isRefreshing = true)
        refreshJob = viewModelScope.launch {
            val result = movieRepository.refreshMovieDetail(movieId)
            refreshState.value = RefreshState(isRefreshing = false, error = result.exceptionOrNull()?.toUiError())
        }
    }

    private fun loadShowtimes(forceRefresh: Boolean) {
        showtimesJob?.cancel()
        showtimes.value = ShowtimesUiState.Loading
        showtimesJob = viewModelScope.launch {
            // The search needs the title, which comes from the cached movie.
            val title = movieRepository.observeMovieDetail(movieId).filterNotNull().first().title
            showtimes.value = getNearbyShowtimes(movieId, title, forceRefresh).fold(
                onSuccess = { it.toUiState() },
                onFailure = { it.toLocationUiState() },
            )
        }
    }

    /** List changes need the movie row (foreign key), so they wait until it is cached. */
    private fun updateList(change: suspend () -> Result<*>) {
        if (uiState.value.movie == null) return
        viewModelScope.launch {
            change().onFailure { error ->
                refreshState.update { it.copy(error = error.toUiError()) }
            }
        }
    }
}

internal fun ShowtimesLookup.toUiState(): ShowtimesUiState {
    val result = showtimes
    return when {
        result == null && refreshError is DataError.NoConnection -> ShowtimesUiState.Offline
        result == null -> ShowtimesUiState.Error(refreshError?.toUiError() ?: UiError.Unknown)
        result.days.isEmpty() -> ShowtimesUiState.Empty
        else -> ShowtimesUiState.Success(days = result.days, staleError = refreshError?.toUiError())
    }
}

internal fun Throwable.toLocationUiState(): ShowtimesUiState = when (this) {
    is LocationError.PermissionDenied -> ShowtimesUiState.PermissionDenied
    is LocationError.ServicesDisabled -> ShowtimesUiState.LocationUnavailable(servicesDisabled = true)
    else -> ShowtimesUiState.LocationUnavailable(servicesDisabled = false)
}
