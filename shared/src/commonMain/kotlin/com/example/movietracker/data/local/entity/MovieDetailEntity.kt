package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey

/** Extended fields that only `GET /movie/{id}` returns. */
@Entity(
    tableName = "movie_details",
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["id"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class MovieDetailEntity(
    @PrimaryKey val movieId: Int,
    val runtime: Int?,
    val tagline: String?,
    val status: String?,
    val homepage: String?,
    val imdbId: String?,
    val genres: List<String>,
    val budget: Long,
    val revenue: Long,
    val fetchedAt: Long,
)
