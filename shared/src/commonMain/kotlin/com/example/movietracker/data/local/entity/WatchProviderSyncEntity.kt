package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey

/**
 * Marks that providers for (movie, region) were fetched. Without it, "no rows in
 * `watch_providers`" could mean either "nothing streams it" or "never fetched".
 */
@Entity(
    tableName = "watch_provider_sync",
    primaryKeys = ["movieId", "region"],
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["id"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class WatchProviderSyncEntity(
    val movieId: Int,
    val region: String,
    val link: String?,
    val fetchedAt: Long,
)
