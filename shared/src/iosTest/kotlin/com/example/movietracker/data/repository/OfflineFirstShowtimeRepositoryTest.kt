package com.example.movietracker.data.repository

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.movietracker.data.local.AppDatabase
import com.example.movietracker.data.local.AppDatabaseConstructor
import com.example.movietracker.data.local.entity.MovieEntity
import com.example.movietracker.data.remote.serpapi.SerpApiConfig
import com.example.movietracker.data.remote.serpapi.ShowtimeApiService
import com.example.movietracker.data.remote.serpapi.createSerpApiHttpClient
import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.model.ShowtimeArea
import com.example.movietracker.testing.ShowtimeFixtures
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * INTEGRATION test: real repository + real in-memory Room (v3 schema) + a fake SerpApi server.
 * Checks the caching rules that save money (SerpApi bills per search) and the offline fallback.
 */
class OfflineFirstShowtimeRepositoryTest {

    // region Fake SerpApi server

    private var online = true
    private var forcedStatus: HttpStatusCode? = null
    private var responseBody = ShowtimeFixtures.serpApiResponse
    private val requests = mutableListOf<Url>()

    private val mockEngine = MockEngine { request ->
        requests += request.url
        if (!online) throw IOException("Simulated: no internet connection")
        val status = forcedStatus ?: HttpStatusCode.OK
        respond(if (status == HttpStatusCode.OK) responseBody else """{"error":"Invalid API key."}""", status,
            headersOf(HttpHeaders.ContentType, "application/json"))
    }

    // endregion

    // region System under test

    private val database: AppDatabase = Room.inMemoryDatabaseBuilder<AppDatabase>(
        factory = { AppDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).build()

    /** A clock the test can move forward to make the cache expire. */
    private var nowMillis = 1_000_000L
    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(nowMillis)
    }

    private fun repository(apiKey: String = "test-key"): OfflineFirstShowtimeRepository {
        val config = SerpApiConfig(apiKey = apiKey)
        return OfflineFirstShowtimeRepository(
            api = ShowtimeApiService(createSerpApiHttpClient(mockEngine, config), config),
            showtimeDao = database.showtimeDao(),
            config = config,
            clock = clock,
        )
    }

    private val movieId = 42
    private val central = ShowtimeArea(22.28, 114.16, "HK")
    private val kowloon = ShowtimeArea(22.30, 114.17, "HK")

    private suspend fun insertMovie(id: Int = movieId) =
        database.movieDao().upsertMovies(listOf(MovieEntity(
            id = id, title = "Avengers: Doomsday", originalTitle = "", overview = "", originalLanguage = "en",
            posterPath = null, backdropPath = null, releaseDate = null, voteAverage = 0.0, voteCount = 0,
            popularity = 0.0, adult = false, video = false, genreIds = emptyList(), updatedAt = 0,
        )))

    @AfterTest
    fun tearDown() = database.close()

    /** Real dispatcher: runTest's virtual time would fire Ktor's HttpTimeout instantly. */
    private fun realTimeTest(block: suspend () -> Unit) = runTest {
        withContext(Dispatchers.Default) { block() }
    }

    // endregion

    @Test
    fun searchSendsTheDocumentedSerpApiParameters() = realTimeTest {
        insertMovie()

        repository().getShowtimes(movieId, "Avengers: Doomsday", central)

        val url = requests.single()
        assertEquals("serpapi.com", url.host)
        assertEquals("/search.json", url.encodedPath)
        assertEquals("google", url.parameters["engine"])
        assertEquals("Avengers: Doomsday showtimes", url.parameters["q"])
        assertEquals("22.28", url.parameters["lat"])
        assertEquals("114.16", url.parameters["lon"])
        assertEquals("hk", url.parameters["gl"])
        assertEquals("en", url.parameters["hl"])
        assertEquals("test-key", url.parameters["api_key"])
    }

    @Test
    fun freshCacheIsReusedWithoutAnotherPaidSearch() = realTimeTest {
        insertMovie()
        val repo = repository()

        val first = repo.getShowtimes(movieId, "Avengers: Doomsday", central)
        nowMillis += 30.minutes.inWholeMilliseconds
        online = false // proves the second answer cannot come from the network
        val second = repo.getShowtimes(movieId, "Avengers: Doomsday", central)

        assertEquals(1, requests.size)
        assertEquals(2, first.showtimes?.days?.size)
        assertEquals(first.showtimes, second.showtimes)
        assertNull(second.refreshError)
    }

    @Test
    fun expiredCacheIsRefreshed() = realTimeTest {
        insertMovie()
        val repo = repository()
        repo.getShowtimes(movieId, "Avengers: Doomsday", central)

        nowMillis += 61.minutes.inWholeMilliseconds
        val lookup = repo.getShowtimes(movieId, "Avengers: Doomsday", central)

        assertEquals(2, requests.size)
        assertEquals(nowMillis, lookup.showtimes?.fetchedAtEpochMillis)
    }

    @Test
    fun forceRefreshIgnoresAFreshCache() = realTimeTest {
        insertMovie()
        val repo = repository()
        repo.getShowtimes(movieId, "Avengers: Doomsday", central)

        repo.getShowtimes(movieId, "Avengers: Doomsday", central, forceRefresh = true)

        assertEquals(2, requests.size)
    }

    @Test
    fun eachAreaHasItsOwnCache() = realTimeTest {
        insertMovie()
        val repo = repository()
        repo.getShowtimes(movieId, "Avengers: Doomsday", central)

        repo.getShowtimes(movieId, "Avengers: Doomsday", kowloon)

        assertEquals(2, requests.size, "a different area must not reuse Central's cinemas")
    }

    @Test
    fun offlineWithExpiredCacheReturnsTheSavedTimesAndTheError() = realTimeTest {
        insertMovie()
        val repo = repository()
        val saved = repo.getShowtimes(movieId, "Avengers: Doomsday", central).showtimes

        nowMillis += 2 * 60.minutes.inWholeMilliseconds
        online = false
        val lookup = repo.getShowtimes(movieId, "Avengers: Doomsday", central)

        assertEquals(saved, lookup.showtimes)
        assertIs<DataError.NoConnection>(lookup.refreshError)
    }

    @Test
    fun offlineWithNothingCachedReturnsOnlyTheError() = realTimeTest {
        insertMovie()
        online = false

        val lookup = repository().getShowtimes(movieId, "Avengers: Doomsday", central)

        assertNull(lookup.showtimes)
        assertIs<DataError.NoConnection>(lookup.refreshError)
    }

    @Test
    fun invalidKeyIsAServerError() = realTimeTest {
        insertMovie()
        forcedStatus = HttpStatusCode.Unauthorized

        val lookup = repository().getShowtimes(movieId, "Avengers: Doomsday", central)

        assertEquals(401, assertIs<DataError.Server>(lookup.refreshError).statusCode)
    }

    @Test
    fun missingKeyFailsWithoutCallingTheApi() = realTimeTest {
        insertMovie()

        val lookup = repository(apiKey = "").getShowtimes(movieId, "Avengers: Doomsday", central)

        assertIs<DataError.Unknown>(lookup.refreshError)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun anEmptyResultIsCachedSoItIsNotPaidForAgain() = realTimeTest {
        insertMovie()
        responseBody = """{"search_metadata":{"status":"Success"},"organic_results":[]}"""
        val repo = repository()

        val first = repo.getShowtimes(movieId, "Avengers: Doomsday", central)
        val second = repo.getShowtimes(movieId, "Avengers: Doomsday", central)

        assertEquals(emptyList(), assertNotNull(first.showtimes).days)
        assertEquals(1, requests.size)
        assertEquals(first.showtimes, second.showtimes)
    }

    @Test
    fun withoutItsMovieRowTheResultIsReturnedButNotCached() = realTimeTest {
        // No insertMovie(): the foreign key would reject the cache row.
        val repo = repository()

        val lookup = repo.getShowtimes(movieId, "Avengers: Doomsday", central)
        repo.getShowtimes(movieId, "Avengers: Doomsday", central)

        assertEquals(2, lookup.showtimes?.days?.size)
        assertEquals(2, requests.size)
    }

    @Test
    fun evictingTheMovieAlsoRemovesItsShowtimes() = realTimeTest {
        insertMovie()
        repository().getShowtimes(movieId, "Avengers: Doomsday", central)

        database.movieDao().deleteUnreferencedMovies() // not in any list nor the wishlist

        assertNull(database.showtimeDao().get(movieId, central.key))
    }
}
