package com.example.movietracker.presentation.moviedetail

import com.example.movietracker.domain.model.DataError
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.domain.model.LocationError
import com.example.movietracker.domain.model.ShowtimesLookup
import com.example.movietracker.domain.usecase.GetNearbyShowtimesUseCase
import com.example.movietracker.testing.FakeLocationProvider
import com.example.movietracker.testing.FakeMovieRepository
import com.example.movietracker.testing.FakeShowtimeRepository
import com.example.movietracker.testing.ShowtimeFixtures
import com.example.movietracker.testing.FakeSavedMoviesRepository
import com.example.movietracker.testing.MainDispatcherTest
import com.example.movietracker.testing.TestData
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MovieDetailViewModelTest : MainDispatcherTest() {

    private val movieId = 7
    private val movieRepo = FakeMovieRepository()
    private val savedRepo = FakeSavedMoviesRepository()
    // Permission starts "not asked yet", like a fresh install.
    private val location = FakeLocationProvider(permissionGranted = false)
    private val showtimeRepo = FakeShowtimeRepository()

    private fun createViewModel() = MovieDetailViewModel(
        movieId = movieId,
        movieRepository = movieRepo,
        savedMoviesRepository = savedRepo,
        getNearbyShowtimes = GetNearbyShowtimesUseCase(location, showtimeRepo),
    )

    private fun showtimes(viewModel: MovieDetailViewModel) = viewModel.uiState.value.showtimes

    private fun TestScope.subscribe(viewModel: MovieDetailViewModel) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    @Test
    fun `cached movie is shown immediately while extended details are still loading`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId, hasExtendedInfo = false))
        movieRepo.refreshDetailGate = CompletableDeferred() // network never answers in this test

        val viewModel = createViewModel()
        subscribe(viewModel)

        val state = viewModel.uiState.value
        assertNotNull(state.movie, "the cached base fields render without waiting for the API")
        assertTrue(state.isLoadingExtendedInfo)
        assertFalse(state.showFullScreenLoading)
        assertEquals(listOf(movieId), movieRepo.refreshDetailCalls)
    }

    @Test
    fun `offline with a cached movie shows the movie plus a banner`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        movieRepo.refreshDetailResult = Result.failure(DataError.NoConnection())

        val viewModel = createViewModel()
        subscribe(viewModel)

        val state = viewModel.uiState.value
        assertNotNull(state.movie)
        assertEquals(UiError.Offline, state.error)
        assertTrue(state.showErrorBanner)
        assertFalse(state.showFullScreenError)
    }

    @Test
    fun `offline with nothing cached shows a full screen error`() = runTest {
        movieRepo.refreshDetailResult = Result.failure(DataError.NoConnection())

        val viewModel = createViewModel()
        subscribe(viewModel)

        assertNull(viewModel.uiState.value.movie)
        assertTrue(viewModel.uiState.value.showFullScreenError)
    }

    @Test
    fun `retry fetches again and clears the error on success`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        movieRepo.refreshDetailResult = Result.failure(DataError.NoConnection())
        val viewModel = createViewModel()
        subscribe(viewModel)

        movieRepo.refreshDetailResult = Result.success(Unit)
        viewModel.onAction(MovieDetailAction.Retry)

        assertEquals(2, movieRepo.refreshDetailCalls.size)
        assertNull(viewModel.uiState.value.error)
    }

    // region The user's list (To Watch / Watched / rating)

    @Test
    fun `the heart adds to To Watch and a second tap removes it`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertNull(viewModel.uiState.value.savedStatus)

        viewModel.onAction(MovieDetailAction.ToggleToWatch)
        assertEquals(SavedStatus.TO_WATCH, viewModel.uiState.value.savedStatus)

        viewModel.onAction(MovieDetailAction.ToggleToWatch)
        assertNull(viewModel.uiState.value.savedStatus)
    }

    @Test
    fun `list changes are ignored when the movie is not loaded`() = runTest {
        movieRepo.refreshDetailGate = CompletableDeferred()
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieDetailAction.ToggleToWatch)
        viewModel.onAction(MovieDetailAction.MarkWatched)

        assertNull(viewModel.uiState.value.saved)
        assertTrue(savedRepo.entries.value.isEmpty())
    }

    @Test
    fun `marking watched then rating shows the stars and the heart cannot undo it`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieDetailAction.MarkWatched)
        viewModel.onAction(MovieDetailAction.SetRating(4))
        // A stray tap on the heart must not throw away a rating.
        viewModel.onAction(MovieDetailAction.ToggleToWatch)

        assertEquals(SavedState(SavedStatus.WATCHED, UserRating.of(4)), viewModel.uiState.value.saved)
    }

    @Test
    fun `an out of range rating is ignored instead of clearing the stars`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        savedRepo.entries.value = mapOf(movieId to SavedState(SavedStatus.WATCHED, UserRating.of(3)))
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieDetailAction.SetRating(6))
        assertEquals(3, viewModel.uiState.value.saved?.rating?.stars)

        viewModel.onAction(MovieDetailAction.SetRating(null))
        assertNull(viewModel.uiState.value.saved?.rating)
    }

    @Test
    fun `moving back to To Watch clears the rating`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        savedRepo.entries.value = mapOf(movieId to SavedState(SavedStatus.WATCHED, UserRating.of(5)))
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieDetailAction.MoveToToWatch)

        assertEquals(SavedState(SavedStatus.TO_WATCH), viewModel.uiState.value.saved)
    }

    @Test
    fun `a failed list change is reported as an error`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        savedRepo.writeError = DataError.Unknown()
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieDetailAction.MarkWatched)

        assertEquals(UiError.Unknown, viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.saved)
    }

    // endregion

    // region Where to Stream

    @Test
    fun `providers show loading until the first fetch and then the cached answer`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        movieRepo.refreshDetailGate = CompletableDeferred()
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertEquals(WatchProvidersUiState.Loading, viewModel.uiState.value.watchProviders)

        movieRepo.setWatchProviders(movieId, TestData.providers)
        movieRepo.refreshDetailGate!!.complete(Unit)

        assertEquals(WatchProvidersUiState.Content(TestData.providers), viewModel.uiState.value.watchProviders)
    }

    @Test
    fun `offline with no cached providers says so but cached providers stay visible offline`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        movieRepo.refreshDetailResult = Result.failure(DataError.NoConnection())
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertEquals(WatchProvidersUiState.Unavailable(UiError.Offline), viewModel.uiState.value.watchProviders)

        // Saved by an earlier online visit: Room still has them.
        movieRepo.setWatchProviders(movieId, TestData.providers)

        assertEquals(WatchProvidersUiState.Content(TestData.providers), viewModel.uiState.value.watchProviders)
        assertEquals(UiError.Offline, viewModel.uiState.value.error)
    }

    @Test
    fun `fetched but nothing in the region is Empty rather than Unavailable`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        movieRepo.setWatchProviders(movieId, TestData.providers.copy(byType = emptyMap()))
        val viewModel = createViewModel()
        subscribe(viewModel)

        assertEquals(WatchProvidersUiState.Empty(region = "HK"), viewModel.uiState.value.watchProviders)
    }

    @Test
    fun `providers move above showtimes only when no cinema shows the movie`() = runTest {
        val state = MovieDetailUiState(
            movieId = 1,
            watchProviders = WatchProvidersUiState.Content(TestData.providers),
            showtimes = ShowtimesUiState.Empty,
        )
        assertTrue(state.showWatchProvidersFirst)
        assertFalse(state.copy(showtimes = ShowtimesUiState.Idle).showWatchProvidersFirst)
        assertFalse(state.copy(watchProviders = WatchProvidersUiState.Empty("HK")).showWatchProvidersFirst)
    }

    // endregion

    // region Showtimes

    @Test
    fun `without permission nothing is requested until the user taps`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))

        val viewModel = createViewModel()
        subscribe(viewModel)

        assertEquals(ShowtimesUiState.Idle, showtimes(viewModel))
        assertEquals(0, location.locationCalls, "no location read (and no prompt) on screen open")
        assertTrue(showtimeRepo.calls.isEmpty())
    }

    @Test
    fun `granting permission loads showtimes for the cached movie title`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        val viewModel = createViewModel()
        subscribe(viewModel)

        location.permissionGranted = true
        viewModel.onAction(MovieDetailAction.LocationPermissionResult(granted = true))

        val state = assertIs<ShowtimesUiState.Success>(showtimes(viewModel))
        assertEquals("Wed", state.selectedDay.dayLabel)
        assertEquals(TestData.detail(movieId).title, showtimeRepo.calls.single().movieTitle)
        assertFalse(showtimeRepo.calls.single().forceRefresh, "a fresh cached search may be reused")
    }

    @Test
    fun `permission given earlier loads showtimes automatically`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        location.permissionGranted = true

        val viewModel = createViewModel()
        subscribe(viewModel)

        assertIs<ShowtimesUiState.Success>(showtimes(viewModel))
    }

    @Test
    fun `denying permission shows the permission state`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieDetailAction.LocationPermissionResult(granted = false))

        assertEquals(ShowtimesUiState.PermissionDenied, showtimes(viewModel))
        assertTrue(showtimeRepo.calls.isEmpty())
    }

    @Test
    fun `coming back from Settings with permission on loads without another tap`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        val viewModel = createViewModel()
        subscribe(viewModel)
        viewModel.onAction(MovieDetailAction.LocationPermissionResult(granted = false))

        viewModel.onAction(MovieDetailAction.ScreenResumed) // still denied: nothing happens
        assertEquals(ShowtimesUiState.PermissionDenied, showtimes(viewModel))

        location.permissionGranted = true // user flipped it on in Settings
        viewModel.onAction(MovieDetailAction.ScreenResumed)

        assertIs<ShowtimesUiState.Success>(showtimes(viewModel))
    }

    @Test
    fun `location services off is reported separately`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        location.permissionGranted = true
        location.location = Result.failure(LocationError.ServicesDisabled())

        val viewModel = createViewModel()
        subscribe(viewModel)

        assertEquals(ShowtimesUiState.LocationUnavailable(servicesDisabled = true), showtimes(viewModel))
    }

    @Test
    fun `offline with nothing cached shows the offline state`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        location.permissionGranted = true
        showtimeRepo.result = ShowtimesLookup(showtimes = null, refreshError = DataError.NoConnection())

        val viewModel = createViewModel()
        subscribe(viewModel)

        assertEquals(ShowtimesUiState.Offline, showtimes(viewModel))
    }

    @Test
    fun `offline with cached times shows them marked as saved`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        location.permissionGranted = true
        showtimeRepo.result = ShowtimesLookup(ShowtimeFixtures.showtimes(), refreshError = DataError.NoConnection())

        val viewModel = createViewModel()
        subscribe(viewModel)

        val state = assertIs<ShowtimesUiState.Success>(showtimes(viewModel))
        assertEquals(UiError.Offline, state.staleError)
    }

    @Test
    fun `server error with nothing cached shows an error`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        location.permissionGranted = true
        showtimeRepo.result = ShowtimesLookup(showtimes = null, refreshError = DataError.Server(401))

        val viewModel = createViewModel()
        subscribe(viewModel)

        assertEquals(ShowtimesUiState.Error(UiError.Server), showtimes(viewModel))
    }

    @Test
    fun `no cinemas nearby shows the empty state`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        location.permissionGranted = true
        showtimeRepo.result = ShowtimesLookup(ShowtimeFixtures.showtimes().copy(days = emptyList()), refreshError = null)

        val viewModel = createViewModel()
        subscribe(viewModel)

        assertEquals(ShowtimesUiState.Empty, showtimes(viewModel))
    }

    @Test
    fun `selecting a day switches the cinemas shown and ignores bad indexes`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        location.permissionGranted = true
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieDetailAction.SelectShowtimeDay(1))
        assertEquals("Thu", assertIs<ShowtimesUiState.Success>(showtimes(viewModel)).selectedDay.dayLabel)

        viewModel.onAction(MovieDetailAction.SelectShowtimeDay(9))
        assertEquals(1, assertIs<ShowtimesUiState.Success>(showtimes(viewModel)).selectedDayIndex)
    }

    @Test
    fun `refresh button forces a new search`() = runTest {
        movieRepo.setCachedDetail(movieId, TestData.detail(movieId))
        location.permissionGranted = true
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onAction(MovieDetailAction.RefreshShowtimes)

        assertEquals(listOf(false, true), showtimeRepo.calls.map { it.forceRefresh })
    }

    // endregion
}
