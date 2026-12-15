package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * The user's own list (To Watch / Watched). User data lives in its own table, so list refreshes
 * never touch it, and movies referenced here are kept out of cache eviction.
 *
 * Replaced the v3 `wishlist` table: Migration3To4 copies every wishlist row in as `TO_WATCH`.
 */
@Entity(
    tableName = "saved_movies",
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["id"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["status", "addedAt"])],
)
data class SavedMovieEntity(
    @PrimaryKey val movieId: Int,
    /** [STATUS_TO_WATCH] or [STATUS_WATCHED]. Stored as text so the column stays readable. */
    val status: String,
    val addedAt: Long,
    val watchedAt: Long?,
    /** 1–5, only for watched movies. */
    val userRating: Int?,
) {
    companion object {
        const val STATUS_TO_WATCH = "TO_WATCH"
        const val STATUS_WATCHED = "WATCHED"
    }
}
