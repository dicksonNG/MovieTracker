package com.example.movietracker.presentation.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating
import com.example.movietracker.domain.repository.SavedMoviesRepository
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.common.toUiError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * My List: To Watch and Watched tabs. Both lists are observed all the time (not just the open tab),
 * so the tab titles show live counts and switching tabs never flashes a loading state.
 * Everything is local, so it all works offline.
 */
class SavedMoviesViewModel(
    private val savedMoviesRepository: SavedMoviesRepository,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(SavedStatus.TO_WATCH)
    private val error = MutableStateFlow<UiError?>(null)

    val uiState: StateFlow<SavedMoviesUiState> = combine(
        selectedTab,
        savedMoviesRepository.observeSaved(SavedStatus.TO_WATCH),
        savedMoviesRepository.observeSaved(SavedStatus.WATCHED),
        error,
    ) { tab, toWatch, watched, error ->
        SavedMoviesUiState(selectedTab = tab, toWatch = toWatch, watched = watched, isLoading = false, error = error)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedMoviesUiState(isLoading = true),
    )

    fun onAction(action: SavedMoviesAction) {
        when (action) {
            is SavedMoviesAction.SelectTab -> selectedTab.value = action.tab
            is SavedMoviesAction.MarkWatched -> launchChange { savedMoviesRepository.markWatched(action.movieId) }
            is SavedMoviesAction.SetRating -> {
                val rating = action.stars?.let { UserRating.of(it) ?: return }
                launchChange { savedMoviesRepository.setRating(action.movieId, rating) }
            }
            is SavedMoviesAction.MoveToToWatch -> launchChange { savedMoviesRepository.moveToToWatch(action.movieId) }
            is SavedMoviesAction.Remove -> launchChange { savedMoviesRepository.remove(action.movieId) }
            SavedMoviesAction.DismissError -> error.value = null
        }
    }

    private fun launchChange(change: suspend () -> Result<*>) {
        viewModelScope.launch {
            change().onFailure { error.value = it.toUiError() }
        }
    }
}
