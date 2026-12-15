package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** TMDB's genre names (`/genre/movie/list`), cached so the genre filter works offline. */
@Entity(tableName = "genres")
data class GenreEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val fetchedAt: Long,
)
