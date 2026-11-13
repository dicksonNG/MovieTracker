package com.example.movietracker.data.local.relation

import androidx.room3.Embedded
import androidx.room3.Relation
import com.example.movietracker.data.local.entity.MovieDetailEntity
import com.example.movietracker.data.local.entity.MovieEntity

/** A cached movie plus its extended detail row, which is `null` until fetched. */
data class MovieWithDetail(
    @Embedded val movie: MovieEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["movieId"])
    val detail: MovieDetailEntity?,
)
