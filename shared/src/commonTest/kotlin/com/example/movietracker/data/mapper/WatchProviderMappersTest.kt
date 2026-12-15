package com.example.movietracker.data.mapper

import com.example.movietracker.data.local.entity.WatchProviderEntity
import com.example.movietracker.data.remote.dto.MovieDetailDto
import com.example.movietracker.domain.model.WatchProviderType
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The JSON is shaped like TMDB's real answer for a movie that left HK cinemas (trimmed to 2 regions). */
class WatchProviderMappersTest {

    private val json = Json { ignoreUnknownKeys = true }

    private val dto = json.decodeFromString<MovieDetailDto>(
        """
        {"id":969681,"title":"Spider-Man: Brand New Day",
         "watch/providers":{"results":{
           "HK":{"link":"https://www.themoviedb.org/movie/969681/watch?locale=HK",
                 "flatrate":[{"provider_id":8,"provider_name":"Netflix","logo_path":"/netflix.jpg","display_priority":0}],
                 "rent":[{"provider_id":2,"provider_name":"Apple TV Store","logo_path":"/apple.jpg","display_priority":9}],
                 "buy":[{"provider_id":2,"provider_name":"Apple TV Store","logo_path":"/apple.jpg","display_priority":9},
                        {"provider_id":2,"provider_name":"Apple TV Store","logo_path":"/apple.jpg","display_priority":9}]},
           "US":{"buy":[{"provider_id":10,"provider_name":"Amazon Video","logo_path":"/amazon.jpg","display_priority":12}]}
         }}}
        """.trimIndent()
    )

    @Test
    fun `only the requested region is kept and duplicates within a type are dropped`() {
        val rows = dto.toWatchProviderEntities("HK")

        assertEquals(
            listOf("FLATRATE" to "Netflix", "RENT" to "Apple TV Store", "BUY" to "Apple TV Store"),
            rows.map { it.type to it.providerName },
        )
        assertTrue(rows.all { it.movieId == 969681 && it.region == "HK" })
    }

    @Test
    fun `a region missing from the response gives no rows but still a sync marker`() {
        assertEquals(emptyList(), dto.toWatchProviderEntities("JP"))

        val sync = dto.toWatchProviderSync("JP", now = 5)
        assertEquals(969681, sync.movieId)
        assertNull(sync.link)
        assertEquals(5, sync.fetchedAt)
    }

    @Test
    fun `a detail fetched without the providers block saves an empty result`() {
        val plain = json.decodeFromString<MovieDetailDto>("""{"id":1,"title":"A"}""")
        assertEquals(emptyList(), plain.toWatchProviderEntities("HK"))
    }

    @Test
    fun `never fetched is null but fetched with nothing is empty`() {
        assertNull(toRegionalWatchProviders(sync = null, providers = emptyList(), imageBaseUrl = BASE))

        val empty = toRegionalWatchProviders(dto.toWatchProviderSync("JP", 0), emptyList(), BASE)!!
        assertTrue(empty.isEmpty)
        assertEquals("JP", empty.region)
    }

    @Test
    fun `providers are grouped by type and sorted by priority with full logo URLs`() {
        val rows = dto.toWatchProviderEntities("HK") +
            WatchProviderEntity(969681, "HK", "FLATRATE", 337, "Disney Plus", null, displayPriority = -1) +
            WatchProviderEntity(969681, "HK", "SOMETHING_NEW", 99, "Future", null, displayPriority = 0)

        val result = toRegionalWatchProviders(dto.toWatchProviderSync("HK", 0), rows, BASE)!!

        assertEquals(listOf("Disney Plus", "Netflix"), result.byType[WatchProviderType.FLATRATE]?.map { it.name })
        assertEquals("$BASE/w92/netflix.jpg", result.byType[WatchProviderType.FLATRATE]!![1].logoUrl)
        assertNull(result.byType[WatchProviderType.FLATRATE]!![0].logoUrl, "no logo path, no URL")
        assertEquals(setOf(WatchProviderType.FLATRATE, WatchProviderType.RENT, WatchProviderType.BUY), result.byType.keys)
        assertEquals("https://www.themoviedb.org/movie/969681/watch?locale=HK", result.link)
    }

    private companion object {
        const val BASE = "https://image.tmdb.org/t/p"
    }
}
