package com.example.service.local.room.table

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.TypeConverters
import com.example.service.local.room.converter.RoomConverters
import kotlinx.serialization.SerialName
import kotlin.time.Clock

@Entity(tableName = "movies")
@TypeConverters(RoomConverters::class)
data class MovieEntity(
    @PrimaryKey val id: Int,
    val adult: Boolean,
    val backdropPath: String?,
    val originalLanguage: String,
    val originalTitle: String,
    val overview: String,
    val popularity: Double,
    val posterPath: String?,
    val releaseDate: String?,
    val title: String,
    val video: Boolean,
    val voteAverage: Double,
    val voteCount: Int,
    val genreIds: List<Int>,
    val category: String,
    val cachedAt: Long = Clock.System.now().toEpochMilliseconds()
     )

@Entity(tableName = "movie_remote_keys")
data class MovieRemoteKeysEntity(
    @PrimaryKey val movieId: Int,
    val prevKey: Int?,
    val nextKey: Int?
)