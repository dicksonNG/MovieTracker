package com.example.movietracker.data.mapper

import com.example.movietracker.data.local.entity.ShowtimeCacheEntity
import com.example.movietracker.data.remote.serpapi.dto.ShowtimeDayDto
import com.example.movietracker.domain.model.CinemaShowtime
import com.example.movietracker.domain.model.MovieShowtimes
import com.example.movietracker.domain.model.ShowtimeDay
import com.example.movietracker.domain.model.ShowtimeSlot
import kotlinx.serialization.json.Json

private val showtimeJson = Json { ignoreUnknownKeys = true; explicitNulls = false }

/** Cinemas without a name and days without cinemas are dropped; blank strings become `null`. */
fun List<ShowtimeDayDto>.toDomain(): List<ShowtimeDay> = mapNotNull { day ->
    val cinemas = day.theaters.mapNotNull { theater ->
        val name = theater.name?.trim().orEmpty()
        val slots = theater.showing.flatMap { showing ->
            val format = showing.type?.trim()?.ifBlank { null }
            showing.time.map { it.trim() }.filter { it.isNotEmpty() }.map { ShowtimeSlot(it, format) }
        }
        if (name.isEmpty() || slots.isEmpty()) return@mapNotNull null
        CinemaShowtime(
            name = name,
            address = theater.address?.trim()?.ifBlank { null },
            distance = theater.distance?.trim()?.ifBlank { null },
            link = theater.link?.trim()?.ifBlank { null },
            slots = slots,
        )
    }
    if (cinemas.isEmpty()) null
    else ShowtimeDay(dayLabel = day.day.orEmpty(), dateLabel = day.date.orEmpty(), cinemas = cinemas)
}

fun List<ShowtimeDayDto>.toCacheEntity(movieId: Int, areaKey: String, now: Long) = ShowtimeCacheEntity(
    movieId = movieId,
    areaKey = areaKey,
    payloadJson = showtimeJson.encodeToString(this),
    fetchedAt = now,
)

/** A row that no longer parses (e.g. after a format change) counts as "no cache". */
fun ShowtimeCacheEntity.toDomain(): MovieShowtimes? =
    runCatching { showtimeJson.decodeFromString<List<ShowtimeDayDto>>(payloadJson) }
        .getOrNull()
        ?.let { MovieShowtimes(days = it.toDomain(), fetchedAtEpochMillis = fetchedAt) }
