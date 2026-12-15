package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index

/**
 * One row per (movie, genre). `movies.genreIds` keeps the raw JSON list for display; this table
 * exists so a genre filter is an indexed join instead of a text search inside JSON.
 */
@Entity(
    tableName = "movie_genres",
    primaryKeys = ["movieId", "genreId"],
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["id"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["genreId"])],
)
data class MovieGenreEntity(
    val movieId: Int,
    val genreId: Int,
)
