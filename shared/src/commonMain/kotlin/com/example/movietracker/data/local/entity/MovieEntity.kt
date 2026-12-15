package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * One row per movie, shared by every category list, the saved list and the detail screen.
 * Always written with `@Upsert` (never REPLACE) so foreign-key cascades on child tables
 * are not triggered by a refresh.
 */
@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val originalTitle: String,
    val overview: String,
    val originalLanguage: String,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String?,
    val voteAverage: Double,
    val voteCount: Int,
    val popularity: Double,
    val adult: Boolean,
    val video: Boolean,
    val genreIds: List<Int>,
    val updatedAt: Long,
)
