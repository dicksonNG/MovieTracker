package com.example.movietracker.testing

import com.example.movietracker.domain.model.Genre
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieSearchFilter
import com.example.movietracker.domain.model.RegionalWatchProviders
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.MovieDetail
import com.example.movietracker.domain.repository.MovieRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * A FAKE: a tiny, in-memory, hand-written implementation of the real interface.
 *
 * Why a fake instead of the real repository? A ViewModel test should only test the ViewModel.
 * With a fake you decide exactly what the "database" contains and whether the "network" succeeds,
 * with no Room, no Ktor and no internet. This is possible only because the ViewModel depends on
 * the `MovieRepository` INTERFACE (Clean Architecture's dependency rule pays off here).
 *
 * The `MutableStateFlow`s play the role of Room: whatever you put in them is emitted to
 * observers, just like a Room query re-emits when a table changes.
 */
class FakeMovieRepository : MovieRepository {

    // region "Database" (what observe* streams emit)

    private val moviesByCategory = mutableMapOf<MovieCategory, MutableStateFlow<List<Movie>>>()
    private val details = mutableMapOf<Int, MutableStateFlow<MovieDetail?>>()

    fun setCachedMovies(category: MovieCategory, movies: List<Movie>) {
        moviesFlow(category).value = movies
    }

    fun setCachedDetail(movieId: Int, detail: MovieDetail?) {
        detailFlow(movieId).value = detail
    }

    private fun moviesFlow(category: MovieCategory) =
        moviesByCategory.getOrPut(category) { MutableStateFlow(emptyList()) }

    private fun detailFlow(movieId: Int) = details.getOrPut(movieId) { MutableStateFlow(null) }

    // endregion

    // region "Network" (what refresh* calls return) + call recording

    var refreshResult: Result<Boolean> = Result.success(true)
    var loadNextPageResult: Result<Boolean> = Result.success(true)
    var refreshDetailResult: Result<Unit> = Result.success(Unit)

    /**
     * A GATE lets a test pause a call "in flight" to check the loading state, then release it with
     * `gate.complete(Unit)`. Leave it null for calls that should finish immediately.
     */
    var refreshGate: CompletableDeferred<Unit>? = null
    var loadNextPageGate: CompletableDeferred<Unit>? = null
    var refreshDetailGate: CompletableDeferred<Unit>? = null

    /** Records calls, so tests can assert "the ViewModel asked for X" (a SPY-like feature). */
    val refreshCalls = mutableListOf<MovieCategory>()
    val loadNextPageCalls = mutableListOf<MovieCategory>()
    val refreshDetailCalls = mutableListOf<Int>()

    // endregion

    override fun observeMovies(category: MovieCategory): Flow<List<Movie>> = moviesFlow(category)

    override suspend fun refreshMovies(category: MovieCategory): Result<Boolean> {
        refreshCalls += category
        refreshGate?.await()
        return refreshResult
    }

    override suspend fun loadNextPage(category: MovieCategory): Result<Boolean> {
        loadNextPageCalls += category
        loadNextPageGate?.await()
        return loadNextPageResult
    }

    override fun observeMovieDetail(movieId: Int): Flow<MovieDetail?> = detailFlow(movieId)

    override suspend fun refreshMovieDetail(movieId: Int): Result<Unit> {
        refreshDetailCalls += movieId
        refreshDetailGate?.await()
        return refreshDetailResult
    }

    // region Watch providers

    private val providers = mutableMapOf<Int, MutableStateFlow<RegionalWatchProviders?>>()

    fun setWatchProviders(movieId: Int, value: RegionalWatchProviders?) {
        providersFlow(movieId).value = value
    }

    private fun providersFlow(movieId: Int) = providers.getOrPut(movieId) { MutableStateFlow(null) }

    override fun observeWatchProviders(movieId: Int): Flow<RegionalWatchProviders?> = providersFlow(movieId)

    // endregion

    // region Search & genres

    /** Every filter the ViewModel actually sent to "Room", in order (debounce shows up here). */
    val searchCalls = mutableListOf<MovieSearchFilter>()

    /** The "database" search answers with: a simple title/status/genre match over [searchableMovies]. */
    var searchableMovies: List<Movie> = emptyList()
    var movieGenres: Map<Int, Set<Int>> = emptyMap()

    override fun searchCachedMovies(filter: MovieSearchFilter): Flow<List<Movie>> {
        searchCalls += filter
        if (!filter.isActive) return flowOf(emptyList())
        return flowOf(
            searchableMovies.filter { movie ->
                (filter.query.isBlank() || movie.title.contains(filter.query, ignoreCase = true)) &&
                    (filter.genreId == null || filter.genreId in movieGenres[movie.id].orEmpty()) &&
                    (filter.status == null || movie.savedStatus == filter.status)
            }
        )
    }

    val genres = MutableStateFlow<List<Genre>>(emptyList())
    var refreshGenresResult: Result<Unit> = Result.success(Unit)
    var refreshGenresCalls = 0

    override fun observeGenres(): Flow<List<Genre>> = genres

    override suspend fun refreshGenres(force: Boolean): Result<Unit> {
        refreshGenresCalls++
        return refreshGenresResult
    }

    // endregion
}
