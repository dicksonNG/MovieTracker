package com.example.movietracker.presentation.saved

import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.testing.FakeSavedMoviesRepository
import com.example.movietracker.testing.MainDispatcherTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SavedMoviesViewModelTest : MainDispatcherTest() {

    private val savedRepo = FakeSavedMoviesRepository(
        mapOf(
            1 to SavedState(SavedStatus.TO_WATCH),
            2 to SavedState(SavedStatus.TO_WATCH),
            3 to SavedState(SavedStatus.WATCHED, UserRating.of(5)),
        )
    )

    private fun TestScope.createSubscribedViewModel() = SavedMoviesViewModel(savedRepo).also { viewModel ->
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    private fun SavedMoviesViewModel.ids(status: SavedStatus) =
        (if (status == SavedStatus.TO_WATCH) uiState.value.toWatch else uiState.value.watched).map { it.movie.id }

    @Test
    fun `both tabs are filled and the To Watch tab is shown first`() = runTest {
        val viewModel = createSubscribedViewModel()

        val state = viewModel.uiState.value
        assertEquals(SavedStatus.TO_WATCH, state.selectedTab)
        assertEquals(listOf(1, 2), viewModel.ids(SavedStatus.TO_WATCH))
        assertEquals(listOf(3), viewModel.ids(SavedStatus.WATCHED))
        assertEquals(listOf(1, 2), state.visibleMovies.map { it.movie.id })
    }

    @Test
    fun `marking watched moves the movie to the other tab`() = runTest {
        val viewModel = createSubscribedViewModel()

        viewModel.onAction(SavedMoviesAction.MarkWatched(1))

        assertEquals(listOf(2), viewModel.ids(SavedStatus.TO_WATCH))
        assertEquals(setOf(1, 3), viewModel.ids(SavedStatus.WATCHED).toSet())
    }

    @Test
    fun `rating in the Watched tab updates the stars`() = runTest {
        val viewModel = createSubscribedViewModel()
        viewModel.onAction(SavedMoviesAction.SelectTab(SavedStatus.WATCHED))

        viewModel.onAction(SavedMoviesAction.SetRating(3, 2))

        assertEquals(2, viewModel.uiState.value.visibleMovies.single().state.rating?.stars)

        viewModel.onAction(SavedMoviesAction.SetRating(3, null))
        assertNull(viewModel.uiState.value.visibleMovies.single().state.rating)
    }

    @Test
    fun `moving back and removing update the lists`() = runTest {
        val viewModel = createSubscribedViewModel()

        viewModel.onAction(SavedMoviesAction.MoveToToWatch(3))
        viewModel.onAction(SavedMoviesAction.Remove(1))

        assertEquals(setOf(2, 3), viewModel.ids(SavedStatus.TO_WATCH).toSet())
        assertTrue(viewModel.uiState.value.watched.isEmpty())
        assertTrue(viewModel.uiState.value.copy(selectedTab = SavedStatus.WATCHED).showEmpty)
    }

    @Test
    fun `a failed change shows an error that can be dismissed`() = runTest {
        val viewModel = createSubscribedViewModel()
        savedRepo.writeError = DataError.Unknown()

        viewModel.onAction(SavedMoviesAction.Remove(1))
        assertEquals(UiError.Unknown, viewModel.uiState.value.error)
        assertEquals(listOf(1, 2), viewModel.ids(SavedStatus.TO_WATCH), "nothing was removed")

        viewModel.onAction(SavedMoviesAction.DismissError)
        assertNull(viewModel.uiState.value.error)
    }
}
