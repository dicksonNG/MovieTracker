package com.example.movietracker.data.repository

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.movietracker.data.local.AppDatabase
import com.example.movietracker.data.local.AppDatabaseConstructor
import com.example.movietracker.data.remote.MovieApiService
import com.example.movietracker.data.remote.TmdbConfig
import com.example.movietracker.data.remote.createTmdbHttpClient
import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.region.DeviceRegionProvider
import com.example.movietracker.domain.model.WatchProviderType
import com.example.movietracker.domain.model.UserRating
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.MovieSearchFilter
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * LEVEL 3 — INTEGRATION test: the REAL repository + a REAL Room database (in memory) + a FAKE
 * HTTP server (Ktor's MockEngine). Nothing is mocked inside our own code, so this checks that the
 * SQL queries, transactions, mappers and error handling actually work together.
 *
 * It lives in iosTest because Room's in-memory builder needs an Android `Context` on Android;
 * on iOS it needs nothing. Run it with: ./gradlew :shared:iosSimulatorArm64Test
 */
class OfflineFirstMovieRepositoryTest {

    // region Fake TMDB server

    /** Flip to false to simulate airplane mode: every request fails like a dropped connection. */
    private var online = true

    /** Set to e.g. 500 to make every request fail with that HTTP status. */
    private var forcedStatus: HttpStatusCode? = null

    private val totalPages = 3
    private val pageSize = 3
    private val requestedPaths = mutableListOf<String>()

    /** What `/movie/{id}` reports for Hong Kong; null = HK missing from the response. */
    private var hkProvidersJson: String? =
        """{"link":"https://tmdb.test/HK","flatrate":[{"provider_id":8,"provider_name":"Netflix","logo_path":"/netflix.jpg","display_priority":0}],""" +
            """"rent":[{"provider_id":2,"provider_name":"Apple TV Store","logo_path":"/apple.jpg","display_priority":9}]}"""

    private var genresJson = """{"genres":[{"id":1,"name":"Drama"},{"id":2,"name":"Comedy"},{"id":3,"name":"Action"}]}"""

    private val mockEngine = MockEngine { request ->
        val path = request.url.encodedPath
        requestedPaths += path
        if (!online) throw IOException("Simulated: no internet connection")
        forcedStatus?.let { return@MockEngine respond("{}", it, jsonHeaders) }

        when {
            path.endsWith("/movie/popular") -> {
                val page = request.url.parameters["page"]!!.toInt()
                respond(pageJson(page), HttpStatusCode.OK, jsonHeaders)
            }
            path.endsWith("/movie/top_rated") -> respond(searchPageJson, HttpStatusCode.OK, jsonHeaders)
            path.endsWith("/genre/movie/list") -> respond(genresJson, HttpStatusCode.OK, jsonHeaders)
            Regex(".*/movie/(\\d+)$").matches(path) -> {
                val id = path.substringAfterLast('/').toInt()
                respond(detailJson(id), HttpStatusCode.OK, jsonHeaders)
            }
            else -> respond("{}", HttpStatusCode.NotFound, jsonHeaders)
        }
    }

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    /**
     * Page N contains movie ids N01, N02, N03 (e.g. page 2 -> 201, 202, 203).
     * Movie Nx has genre x (1 Drama, 2 Comedy, 3 Action); lower ids are more popular.
     */
    private fun pageJson(page: Int): String {
        val results = (1..pageSize).joinToString(",") { i ->
            val id = page * 100 + i
            """{"id":$id,"title":"Movie $id","poster_path":"/p$id.jpg","genre_ids":[$i],"popularity":${1000 - id}}"""
        }
        return """{"page":$page,"total_pages":$totalPages,"total_results":9,"results":[$results]}"""
    }

    /** Like the real response with `append_to_response=watch/providers`: every region in one object. */
    private fun detailJson(id: Int): String {
        val regions = listOfNotNull(
            hkProvidersJson?.let { """"HK":$it""" },
            """"US":{"buy":[{"provider_id":10,"provider_name":"Amazon Video","logo_path":"/amazon.jpg","display_priority":12}]}""",
        ).joinToString(",")
        return """{"id":$id,"title":"Movie $id","runtime":125,"tagline":"Tagline $id",""" +
            """"genres":[{"id":1,"name":"Drama"}],"watch/providers":{"results":{$regions}}}"""
    }

    /** Titles that make LIKE tricky: `%` and `_` are wildcards in SQL. */
    private val searchPageJson = """{"page":1,"total_pages":1,"total_results":4,"results":[""" +
        """{"id":901,"title":"100% Wolf","genre_ids":[2],"popularity":50},""" +
        """{"id":902,"title":"Fast_Lane","genre_ids":[3],"popularity":40},""" +
        """{"id":903,"title":"Fastlane","genre_ids":[3],"popularity":30},""" +
        """{"id":904,"title":"Paper Lanterns","original_title":"紙燈籠","genre_ids":[1,2],"popularity":20}]}"""

    // endregion

    // region System under test

    private val database: AppDatabase = Room.inMemoryDatabaseBuilder<AppDatabase>(
        factory = { AppDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).build()

    private val config = TmdbConfig(accessToken = "test-token")

    /** A controllable clock makes timestamps predictable (real time would make tests flaky). */
    private var nowMillis = 1_000L
    private val testClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(nowMillis)
    }

    private var region = "HK"

    private val repository = OfflineFirstMovieRepository(
        api = MovieApiService(createTmdbHttpClient(mockEngine, config)),
        movieDao = database.movieDao(),
        watchProviderDao = database.watchProviderDao(),
        genreDao = database.genreDao(),
        regionProvider = DeviceRegionProvider { region },
        config = config,
        clock = testClock,
    )

    private val saved = SavedMoviesRepositoryImpl(database.savedMoviesDao(), config, testClock)

    @AfterTest
    fun tearDown() = database.close()

    /**
     * PITFALL this test hit while being written: `runTest` uses VIRTUAL time and skips every
     * `delay()` instantly. Ktor's HttpTimeout is built on delay(), so while Room/the HTTP pipeline
     * did real work, virtual time jumped 20 s ahead and every request "timed out" (and was mapped
     * to NoConnection). Tests that do real I/O should run on a real dispatcher instead.
     */
    private fun realTimeTest(block: suspend () -> Unit) = runTest {
        withContext(Dispatchers.Default) { block() }
    }

    private suspend fun popularIds() = repository.observeMovies(MovieCategory.POPULAR).first().map { it.id }

    /** Raw SQL for checks no DAO method exists for (test-only queries stay out of production code). */
    private suspend fun AppDatabase.countRows(table: String): Long = useReaderConnection { connection ->
        connection.usePrepared("SELECT COUNT(*) FROM $table") { statement ->
            statement.step()
            statement.getLong(0)
        }
    }

    private suspend fun search(query: String = "", genreId: Int? = null, status: SavedStatus? = null) =
        repository.searchCachedMovies(MovieSearchFilter(query, genreId, status)).first()

    // endregion

    @Test
    fun refresh_savesFirstPageIntoRoom_andTheFlowEmitsIt() = realTimeTest {
        val result = repository.refreshMovies(MovieCategory.POPULAR)

        assertEquals(true, result.getOrNull(), "page 1 of 3 -> more pages exist")
        assertEquals(listOf(101, 102, 103), popularIds())
        // The mapper built a full image URL from the poster path in the JSON.
        val first = repository.observeMovies(MovieCategory.POPULAR).first().first()
        assertEquals("https://image.tmdb.org/t/p/w500/p101.jpg", first.posterUrl)
    }

    @Test
    fun offlineRefresh_returnsNoConnection_andKeepsTheCache() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)

        online = false
        val result = repository.refreshMovies(MovieCategory.POPULAR)

        assertIs<DataError.NoConnection>(result.exceptionOrNull())
        assertEquals(listOf(101, 102, 103), popularIds(), "cached movies must not be wiped")
    }

    @Test
    fun serverError_isReportedWithItsStatusCode() = realTimeTest {
        forcedStatus = HttpStatusCode.InternalServerError

        val error = repository.refreshMovies(MovieCategory.POPULAR).exceptionOrNull()

        assertIs<DataError.Server>(error)
        assertEquals(500, error.statusCode) // assertIs smart-cast lets us read statusCode
    }

    @Test
    fun loadNextPage_appendsInOrder_andStopsAtTheLastPage() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)

        assertEquals(true, repository.loadNextPage(MovieCategory.POPULAR).getOrNull())
        assertEquals(false, repository.loadNextPage(MovieCategory.POPULAR).getOrNull(), "page 3 is the last")
        assertEquals(listOf(101, 102, 103, 201, 202, 203, 301, 302, 303), popularIds())

        // Asking again after the end must not hit the network.
        val requestsBefore = requestedPaths.size
        assertEquals(false, repository.loadNextPage(MovieCategory.POPULAR).getOrNull())
        assertEquals(requestsBefore, requestedPaths.size)
    }

    @Test
    fun refresh_evictsOldPages_butKeepsToWatchAndWatchedMovies() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)
        repository.loadNextPage(MovieCategory.POPULAR) // ids 201..203 now cached
        saved.toggleToWatch(202)                        // the user saves one...
        saved.markWatched(203, UserRating.of(5))        // ...and rates another

        repository.refreshMovies(MovieCategory.POPULAR) // back to page 1 only

        assertEquals(listOf(101, 102, 103), popularIds())
        assertNull(repository.observeMovieDetail(201).first(), "unreferenced movie is evicted")
        assertNotNull(repository.observeMovieDetail(202).first(), "To Watch movie survives eviction")
        assertNotNull(repository.observeMovieDetail(203).first(), "Watched movie survives eviction")
        assertEquals(listOf(202), saved.observeSaved(SavedStatus.TO_WATCH).first().map { it.movie.id })
        assertEquals(5, saved.observeSaved(SavedStatus.WATCHED).first().single().state.rating?.stars)
    }

    @Test
    fun refreshMovieDetail_addsExtendedInfoToTheCachedMovie() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)
        assertFalse(repository.observeMovieDetail(101).first()!!.hasExtendedInfo)

        val result = repository.refreshMovieDetail(101)

        assertTrue(result.isSuccess)
        val detail = repository.observeMovieDetail(101).first()!!
        assertTrue(detail.hasExtendedInfo)
        assertEquals(125, detail.runtimeMinutes)
        assertEquals(listOf("Drama"), detail.genres)
        assertEquals("Tagline 101", detail.tagline)
    }

    // region The user's list (real SQL in SavedMoviesDao)

    @Test
    fun heart_addsToWatch_thenRemoves_butNeverTouchesAWatchedMovie() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)

        assertEquals(SavedStatus.TO_WATCH, saved.toggleToWatch(101).getOrThrow())
        assertEquals(SavedState(SavedStatus.TO_WATCH), saved.observeSavedState(101).first())
        assertNull(saved.toggleToWatch(101).getOrThrow())
        assertNull(saved.observeSavedState(101).first())

        saved.markWatched(102, UserRating.of(4))
        assertEquals(SavedStatus.WATCHED, saved.toggleToWatch(102).getOrThrow())
        assertEquals(SavedState(SavedStatus.WATCHED, UserRating.of(4)), saved.observeSavedState(102).first())
    }

    @Test
    fun markWatched_keepsWhenItWasAdded_andSortsByWhenItWasWatched() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)
        nowMillis = 10; saved.toggleToWatch(101)
        nowMillis = 20; saved.toggleToWatch(102)

        nowMillis = 30; saved.markWatched(101)
        nowMillis = 40; saved.markWatched(102)

        val watched = saved.observeSaved(SavedStatus.WATCHED).first()
        assertEquals(listOf(102, 101), watched.map { it.movie.id }, "most recently watched first")
        assertEquals(10, watched.single { it.movie.id == 101 }.addedAtEpochMillis)
        assertEquals(30, watched.single { it.movie.id == 101 }.watchedAtEpochMillis)
        assertTrue(watched.all { it.movie.savedStatus == SavedStatus.WATCHED })
    }

    @Test
    fun rating_onlyForWatchedMovies_andClearedWhenMovedBack() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)
        saved.toggleToWatch(101)

        assertTrue(saved.setRating(101, UserRating.of(3)).isFailure, "To Watch can't be rated")
        assertNull(saved.observeSavedState(101).first()?.rating)

        saved.markWatched(101)
        saved.setRating(101, UserRating.of(3))
        assertEquals(3, saved.observeSavedState(101).first()?.rating?.stars)

        saved.moveToToWatch(101)
        assertEquals(SavedState(SavedStatus.TO_WATCH), saved.observeSavedState(101).first())
    }

    // endregion

    // region Where to Stream (saved with the detail, read offline)

    @Test
    fun detailRefresh_savesOnlyTheDeviceRegionsProviders_inOneRequest() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)
        assertNull(repository.observeWatchProviders(101).first(), "never fetched -> null, not empty")
        val requestsBefore = requestedPaths.size

        repository.refreshMovieDetail(101)

        assertEquals(1, requestedPaths.size - requestsBefore, "detail + providers come in one request")
        val providers = repository.observeWatchProviders(101).first()!!
        assertEquals("HK", providers.region)
        assertEquals("https://tmdb.test/HK", providers.link)
        assertEquals(listOf("Netflix"), providers.byType[WatchProviderType.FLATRATE]?.map { it.name })
        assertEquals(listOf("Apple TV Store"), providers.byType[WatchProviderType.RENT]?.map { it.name })
        assertNull(providers.byType[WatchProviderType.BUY], "US-only Amazon must not leak into HK")
        assertEquals(
            "https://image.tmdb.org/t/p/w92/netflix.jpg",
            providers.byType[WatchProviderType.FLATRATE]!!.single().logoUrl,
        )
        assertEquals(2L, database.countRows("watch_providers"), "only the HK rows are stored")
    }

    @Test
    fun regionWithNoProviders_isStoredAsEmpty_notAsUnknown() = realTimeTest {
        hkProvidersJson = null
        repository.refreshMovies(MovieCategory.POPULAR)

        repository.refreshMovieDetail(101)

        val providers = assertNotNull(repository.observeWatchProviders(101).first())
        assertTrue(providers.isEmpty)
    }

    @Test
    fun providers_stayVisibleOffline_andARefetchReplacesOldOnes() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)
        repository.refreshMovieDetail(101)

        online = false
        assertIs<DataError.NoConnection>(repository.refreshMovieDetail(101).exceptionOrNull())
        assertEquals(2, repository.observeWatchProviders(101).first()!!.byType.values.sumOf { it.size })

        // Back online, Netflix dropped the movie: the old row must go, not linger.
        online = true
        hkProvidersJson = """{"rent":[{"provider_id":2,"provider_name":"Apple TV Store","display_priority":9}]}"""
        repository.refreshMovieDetail(101)

        val providers = repository.observeWatchProviders(101).first()!!
        assertEquals(setOf(WatchProviderType.RENT), providers.byType.keys)
        assertNull(providers.link)
    }

    // endregion

    // region Offline search (real SQL: LIKE, genres join, saved status join)

    @Test
    fun search_matchesTitlesAnywhere_ignoringCase() = realTimeTest {
        repository.refreshMovies(MovieCategory.TOP_RATED)

        assertEquals(listOf(902, 903), search("fast").map { it.id }, "ordered by popularity")
        assertEquals(listOf(904), search("LANTERN").map { it.id })
        assertEquals(listOf(904), search("燈籠").map { it.id }, "original title counts too")
        assertEquals(emptyList(), search("matrix"))
    }

    @Test
    fun search_treatsPercentAndUnderscoreAsPlainText() = realTimeTest {
        repository.refreshMovies(MovieCategory.TOP_RATED)

        // Unescaped, "_" would match any character and find "Fastlane" too.
        assertEquals(listOf(902), search("Fast_").map { it.id })
        // Unescaped, "%" would match every title; escaped, only the one that really contains "%".
        assertEquals(listOf(901), search("100%").map { it.id })
        assertEquals(listOf(901), search("%").map { it.id })
    }

    @Test
    fun search_filtersByGenre_andByStatus_andCombinesThem() = realTimeTest {
        repository.refreshMovies(MovieCategory.TOP_RATED)
        repository.refreshMovies(MovieCategory.POPULAR)
        saved.toggleToWatch(904)
        saved.markWatched(102)

        assertEquals(listOf(101, 904), search(genreId = 1).map { it.id }, "Drama, most popular first (899 > 20)")
        assertEquals(listOf(904), search(status = SavedStatus.TO_WATCH).map { it.id })
        assertEquals(listOf(102), search(status = SavedStatus.WATCHED).map { it.id })
        assertEquals(listOf(904), search(query = "paper", genreId = 2, status = SavedStatus.TO_WATCH).map { it.id })
        assertEquals(emptyList(), search(query = "paper", status = SavedStatus.WATCHED))
        // Each result already carries its status (no second query in the ViewModel).
        assertEquals(SavedStatus.TO_WATCH, search("paper").single().savedStatus)
    }

    @Test
    fun search_isAReactiveRoomFlow() = realTimeTest {
        repository.refreshMovies(MovieCategory.TOP_RATED)
        val flow = repository.searchCachedMovies(MovieSearchFilter(status = SavedStatus.TO_WATCH))
        assertEquals(emptyList(), flow.first())

        saved.toggleToWatch(903)

        assertEquals(listOf(903), flow.first().map { it.id })
    }

    @Test
    fun search_withNoActiveFilter_returnsNothing_andTouchesNoNetwork() = realTimeTest {
        repository.refreshMovies(MovieCategory.TOP_RATED)
        online = false

        assertEquals(emptyList(), search("   "))
        assertEquals(listOf(901), search("wolf").map { it.id }, "works offline")
    }

    // endregion

    // region Genres

    @Test
    fun genres_areCachedForAWeek_andAnEmptyAnswerKeepsTheOldNames() = realTimeTest {
        repository.refreshGenres()
        assertEquals(listOf("Action", "Comedy", "Drama"), repository.observeGenres().first().map { it.name })

        val requestsBefore = requestedPaths.size
        nowMillis += 6 * 24 * 60 * 60 * 1000L
        repository.refreshGenres()
        assertEquals(requestsBefore, requestedPaths.size, "still fresh: no request")

        genresJson = """{"genres":[]}"""
        repository.refreshGenres(force = true)
        assertEquals(3, repository.observeGenres().first().size, "empty answer must not wipe the filter")
    }

    // endregion
}
