package com.example.movietracker.data.mapper

import com.example.movietracker.data.local.entity.ShowtimeCacheEntity
import com.example.movietracker.data.remote.serpapi.dto.ShowingDto
import com.example.movietracker.data.remote.serpapi.dto.ShowtimeDayDto
import com.example.movietracker.data.remote.serpapi.dto.ShowtimesResponseDto
import com.example.movietracker.data.remote.serpapi.dto.TheaterDto
import com.example.movietracker.domain.model.ShowtimeSlot
import com.example.movietracker.testing.ShowtimeFixtures
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShowtimeMappersTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun realResponse() = json.decodeFromString<ShowtimesResponseDto>(ShowtimeFixtures.serpApiResponse)

    @Test
    fun realSerpApiResponseMapsToDaysCinemasAndSlots() {
        val days = realResponse().showtimes.toDomain()

        assertEquals(listOf("Wed 16 Dec", "Thu 17 Dec"), days.map { "${it.dayLabel} ${it.dateLabel}" })
        val emperor = days[0].cinemas[0]
        assertEquals("Emperor Cinemas (Entertainment Building)", emperor.name)
        assertEquals("450 m", emperor.distance)
        assertEquals(ShowtimeSlot("9:45am", "Standard"), emperor.slots.first())
        assertEquals(4, emperor.slots.size)
    }

    @Test
    fun aCinemaWithSeveralFormatsKeepsEachFormatOnItsSlots() {
        val palaceThursday = realResponse().showtimes.toDomain()[1].cinemas[1]

        assertEquals(ShowtimeSlot("8:00pm", "4DX"), palaceThursday.slots.last())
        assertEquals(setOf("Standard", "4DX"), palaceThursday.slots.map { it.format }.toSet())
    }

    @Test
    fun responseWithoutShowtimesMapsToNoDays() {
        val response = json.decodeFromString<ShowtimesResponseDto>("""{"organic_results":[]}""")

        assertTrue(response.showtimes.toDomain().isEmpty())
    }

    @Test
    fun unusableEntriesAreDroppedAndBlanksBecomeNull() {
        val dto = listOf(
            ShowtimeDayDto(
                day = "Fri", date = "18 Dec",
                theaters = listOf(
                    TheaterDto(name = " ", showing = listOf(ShowingDto(listOf("1:00pm")))), // no name
                    TheaterDto(name = "No times", showing = listOf(ShowingDto(emptyList()))), // no slots
                    TheaterDto(name = "Good", address = "", distance = "1 km", showing = listOf(ShowingDto(listOf("2:00pm"), type = " "))),
                ),
            ),
            ShowtimeDayDto(day = "Sat", date = "19 Dec", theaters = emptyList()), // no cinemas
        )

        val days = dto.toDomain()

        assertEquals(1, days.size)
        val cinema = days.single().cinemas.single()
        assertEquals("Good", cinema.name)
        assertNull(cinema.address)
        assertEquals(listOf(ShowtimeSlot("2:00pm", null)), cinema.slots)
    }

    @Test
    fun cacheEntityRoundTripsBackToTheSameDays() {
        val dto = realResponse().showtimes

        val restored = dto.toCacheEntity(movieId = 1, areaKey = "22.28,114.16", now = 42).toDomain()

        assertEquals(dto.toDomain(), restored?.days)
        assertEquals(42, restored?.fetchedAtEpochMillis)
    }

    @Test
    fun corruptCacheRowCountsAsNoCache() {
        val entity = ShowtimeCacheEntity(movieId = 1, areaKey = "k", payloadJson = "not json", fetchedAt = 0)

        assertNull(entity.toDomain())
    }
}
