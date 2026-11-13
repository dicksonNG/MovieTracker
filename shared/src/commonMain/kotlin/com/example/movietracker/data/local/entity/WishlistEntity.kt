package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey

/**
 * User data, kept in its own table so list refreshes never wipe it. Movies referenced here are
 * excluded from cache eviction, so the wishlist keeps working offline.
 */
@Entity(
    tableName = "wishlist",
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["id"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class WishlistEntity(
    @PrimaryKey val movieId: Int,
    val addedAt: Long,
)
