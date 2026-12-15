package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey

/** One way to watch a movie in one region, e.g. (movie, "HK", FLATRATE, Netflix). */
@Entity(
    tableName = "watch_providers",
    primaryKeys = ["movieId", "region", "type", "providerId"],
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["id"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class WatchProviderEntity(
    val movieId: Int,
    val region: String,
    /** A [com.example.movietracker.domain.model.WatchProviderType] name. */
    val type: String,
    val providerId: Int,
    val providerName: String,
    val logoPath: String?,
    val displayPriority: Int,
)
