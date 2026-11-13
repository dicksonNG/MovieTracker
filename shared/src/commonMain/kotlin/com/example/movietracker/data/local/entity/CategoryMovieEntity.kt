package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index

/** Membership + ordering of a movie inside one category list (e.g. "popular"). */
@Entity(
    tableName = "category_movies",
    primaryKeys = ["category", "movieId"],
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["id"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["category", "position"]), Index(value = ["movieId"])],
)
data class CategoryMovieEntity(
    val category: String,
    val movieId: Int,
    val position: Int,
)
