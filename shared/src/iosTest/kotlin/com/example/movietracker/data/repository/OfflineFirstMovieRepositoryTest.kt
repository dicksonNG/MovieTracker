package com.example.movietracker.data.repository

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.movietracker.data.local.AppDatabase
import com.example.movietracker.data.local.AppDatabaseConstructor
import com.example.movietracker.data.remote.MovieApiService
import com.example.movietracker.data.remote.TmdbConfig
import com.example.movietracker.data.remote.createTmdbHttpClient
import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.model.MovieCategory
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
            Regex(".*/movie/(\\d+)$").matches(path) -> {
                val id = path.substringAfterLast('/').toInt()
                respond(detailJson(id), HttpStatusCode.OK, jsonHeaders)
            }
            else -> respond("{}", HttpStatusCode.NotFound, jsonHeaders)
        }
    }

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    /** Page N contains movie ids N01, N02, N03 (e.g. page 2 -> 201, 202, 203). */
    private fun pageJson(page: Int): String {
        val results = (1..pageSize).joinToString(",") { i ->
            val id = page * 100 + i
            """{"id":$id,"title":"Movie $id","poster_path":"/p$id.jpg"}"""
        }
        return """{"page":$page,"total_pages":$totalPages,"total_results":9,"results":[$results]}"""
    }

    private fun detailJson(id: Int) =
        """{"id":$id,"title":"Movie $id","runtime":125,"tagline":"Tagline $id","genres":[{"id":1,"name":"Drama"}]}"""

    // endregion

    // region System under test

    private val database: AppDatabase = Room.inMemoryDatabaseBuilder<AppDatabase>(
        factory = { AppDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).build()

    private val config = TmdbConfig(accessToken = "test-token")

    /** A fixed clock makes timestamps predictable (real time would make tests flaky). */
    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(1_000)
    }

    private val repository = OfflineFirstMovieRepository(
        api = MovieApiService(createTmdbHttpClient(mockEngine, config)),
        movieDao = database.movieDao(),
        config = config,
        clock = fixedClock,
    )

    private val wishlist = WishlistRepositoryImpl(database.wishlistDao(), config, fixedClock)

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
    fun refresh_evictsOldPages_butKeepsWishlistedMovies() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)
        repository.loadNextPage(MovieCategory.POPULAR) // ids 201..203 now cached
        wishlist.toggle(202)                            // the user saves one of them

        repository.refreshMovies(MovieCategory.POPULAR) // back to page 1 only

        assertEquals(listOf(101, 102, 103), popularIds())
        assertNull(repository.observeMovieDetail(201).first(), "unreferenced movie is evicted")
        assertNotNull(repository.observeMovieDetail(202).first(), "wishlisted movie survives eviction")
        assertEquals(listOf(202), wishlist.observeWishlist().first().map { it.id })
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

    @Test
    fun wishlistToggle_addsThenRemoves() = realTimeTest {
        repository.refreshMovies(MovieCategory.POPULAR)

        assertEquals(true, wishlist.toggle(101).getOrNull())
        assertTrue(wishlist.observeIsWishlisted(101).first())
        assertTrue(wishlist.observeWishlist().first().single().isWishlisted)

        assertEquals(false, wishlist.toggle(101).getOrNull())
        assertFalse(wishlist.observeIsWishlisted(101).first())
    }
}
