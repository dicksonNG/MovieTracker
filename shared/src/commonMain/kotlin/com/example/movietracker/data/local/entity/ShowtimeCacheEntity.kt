package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey

/**
 * One cached SerpApi showtime search per movie and area (`areaKey` = rounded `lat,lng`).
 * SerpApi bills per search, so a fresh row is reused instead of calling the API again.
 *
 * [payloadJson] stores the provider's day/cinema/time tree as JSON: it is only ever read as a
 * whole, so normalising it into three more tables would buy nothing.
 * Rows go away with their movie (cascade), so cache eviction cleans them up too.
 */
@Entity(
    tableName = "showtime_cache",
    primaryKeys = ["movieId", "areaKey"],
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["id"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ShowtimeCacheEntity(
    val movieId: Int,
    val areaKey: String,
    val payloadJson: String,
    val fetchedAt: Long,
)
