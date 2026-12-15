package com.example.movietracker.data.local.migration

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * v3 -> v4. Hand-written because user data has to move:
 *
 * 1. `wishlist` becomes `saved_movies`: every wishlisted movie is copied in as To Watch,
 *    keeping its `addedAt`, then the old table is dropped.
 * 2. `movie_genres` is filled from the JSON in `movies.genreIds`, so the genre filter works
 *    right after the update, even offline.
 * 3. `genres`, `watch_providers` and `watch_provider_sync` start empty (filled from the network).
 *
 * The CREATE statements are copied from the generated `schemas/.../4.json`; Room checks the
 * result against that schema when the database opens, and Migration3To4Test runs this on a real v3
 * database.
 */
object Migration3To4 : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        // 1. Wishlist -> saved_movies (To Watch)
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `saved_movies` (`movieId` INTEGER NOT NULL, `status` TEXT NOT NULL, " +
                "`addedAt` INTEGER NOT NULL, `watchedAt` INTEGER, `userRating` INTEGER, PRIMARY KEY(`movieId`), " +
                "FOREIGN KEY(`movieId`) REFERENCES `movies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_saved_movies_status_addedAt` ON `saved_movies` (`status`, `addedAt`)"
        )
        connection.execSQL(
            "INSERT INTO `saved_movies` (`movieId`, `status`, `addedAt`, `watchedAt`, `userRating`) " +
                "SELECT `movieId`, 'TO_WATCH', `addedAt`, NULL, NULL FROM `wishlist`"
        )
        connection.execSQL("DROP TABLE `wishlist`")

        // 2. Genre join table, back-filled from the cached JSON lists (e.g. "[28,12]").
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `movie_genres` (`movieId` INTEGER NOT NULL, `genreId` INTEGER NOT NULL, " +
                "PRIMARY KEY(`movieId`, `genreId`), " +
                "FOREIGN KEY(`movieId`) REFERENCES `movies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_movie_genres_genreId` ON `movie_genres` (`genreId`)")
        connection.execSQL(
            "INSERT OR IGNORE INTO `movie_genres` (`movieId`, `genreId`) " +
                "SELECT m.`id`, j.`value` FROM `movies` AS m, json_each(m.`genreIds`) AS j " +
                "WHERE json_valid(m.`genreIds`) AND j.`type` = 'integer'"
        )

        // 3. New caches, filled by the network later.
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `genres` (`id` INTEGER NOT NULL, `name` TEXT NOT NULL, " +
                "`fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `watch_providers` (`movieId` INTEGER NOT NULL, `region` TEXT NOT NULL, " +
                "`type` TEXT NOT NULL, `providerId` INTEGER NOT NULL, `providerName` TEXT NOT NULL, `logoPath` TEXT, " +
                "`displayPriority` INTEGER NOT NULL, PRIMARY KEY(`movieId`, `region`, `type`, `providerId`), " +
                "FOREIGN KEY(`movieId`) REFERENCES `movies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `watch_provider_sync` (`movieId` INTEGER NOT NULL, `region` TEXT NOT NULL, " +
                "`link` TEXT, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`movieId`, `region`), " +
                "FOREIGN KEY(`movieId`) REFERENCES `movies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
    }
}
