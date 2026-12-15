package com.example.movietracker.data.local

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runs the REAL v3 -> v4 upgrade on a real database file:
 *
 * 1. Build a v3 database by hand with the exact SQL Room generated for v3 (copied from
 *    `schemas/.../3.json`), and put in data an existing user would have.
 * 2. Open it with the production builder ([createAppDatabase]), which runs Migration3To4.
 * 3. Room then checks the migrated tables against the v4 schema (it throws if a column, index or
 *    foreign key differs), and the test checks that the user's data survived.
 */
@OptIn(ExperimentalForeignApi::class)
class Migration3To4Test {

    private val path = NSTemporaryDirectory() + "migration-3-4-test.db"

    @BeforeTest
    fun deleteOldFile() = deleteDatabaseFiles()

    @AfterTest
    fun cleanUp() = deleteDatabaseFiles()

    private fun deleteDatabaseFiles() {
        listOf("", "-wal", "-shm", "-journal").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, null) }
    }

    /** Real file I/O: run on a real dispatcher, not runTest's virtual time. */
    private fun realTimeTest(block: suspend () -> Unit) = runTest { withContext(Dispatchers.Default) { block() } }

    private fun createVersion3Database(seed: SQLiteConnection.() -> Unit) {
        val connection = BundledSQLiteDriver().open(path)
        try {
            VERSION_3_SCHEMA.forEach { connection.execSQL(it) }
            connection.seed()
            connection.execSQL("PRAGMA user_version = 3")
        } finally {
            connection.close()
        }
    }

    private fun openWithProductionConfig(): AppDatabase =
        createAppDatabase(Room.databaseBuilder<AppDatabase>(name = path, factory = { AppDatabaseConstructor.initialize() }))

    private suspend fun AppDatabase.query(sql: String): List<List<String?>> = useReaderConnection { connection ->
        connection.usePrepared(sql) { statement ->
            buildList {
                while (statement.step()) {
                    add((0 until statement.getColumnCount()).map { if (statement.isNull(it)) null else statement.getText(it) })
                }
            }
        }
    }

    private fun SQLiteConnection.insertMovie(id: Int, genreIdsJson: String) = execSQL(
        "INSERT INTO movies (id, title, originalTitle, overview, originalLanguage, posterPath, backdropPath, " +
            "releaseDate, voteAverage, voteCount, popularity, adult, video, genreIds, updatedAt) " +
            "VALUES ($id, 'Movie $id', 'Movie $id', '', 'en', NULL, NULL, NULL, 7.0, 10, 1.0, 0, 0, '$genreIdsJson', 0)"
    )

    @Test
    fun wishlistRows_becomeToWatch_withTheirOriginalAddedAt() = realTimeTest {
        createVersion3Database {
            insertMovie(1, "[28,12]")
            insertMovie(2, "[18]")
            insertMovie(3, "[]")
            execSQL("INSERT INTO wishlist (movieId, addedAt) VALUES (1, 123)")
            execSQL("INSERT INTO wishlist (movieId, addedAt) VALUES (2, 456)")
        }

        val database = openWithProductionConfig()
        try {
            assertEquals(
                listOf(listOf("1", "TO_WATCH", "123", null, null), listOf("2", "TO_WATCH", "456", null, null)),
                database.query("SELECT movieId, status, addedAt, watchedAt, userRating FROM saved_movies ORDER BY movieId"),
            )
            assertEquals(
                emptyList(),
                database.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'wishlist'"),
                "the old table is gone",
            )
            assertEquals(4, database.query("PRAGMA user_version").single().single()?.toInt())
        } finally {
            database.close()
        }
    }

    @Test
    fun genreJoinTable_isBackFilledFromCachedMovies_soFiltersWorkOfflineRightAway() = realTimeTest {
        createVersion3Database {
            insertMovie(1, "[28,12]")
            insertMovie(2, "[18]")
            insertMovie(3, "[]")
            insertMovie(4, "not json") // a corrupt row must not break the upgrade
        }

        val database = openWithProductionConfig()
        try {
            assertEquals(
                listOf(listOf("1", "12"), listOf("1", "28"), listOf("2", "18")),
                database.query("SELECT movieId, genreId FROM movie_genres ORDER BY movieId, genreId"),
            )
            // The app's own search query sees the back-filled genres.
            val drama = database.movieDao().searchMovies(titlePattern = null, genreId = 18, status = null, limit = 10)
            assertEquals(listOf(2), drama.first().map { it.movie.id })
        } finally {
            database.close()
        }
    }

    private companion object {
        /** Generated from `schemas/com.example.movietracker.data.local.AppDatabase/3.json`. */
        val VERSION_3_SCHEMA = listOf(
        "CREATE TABLE IF NOT EXISTS `movies` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, `originalTitle` TEXT NOT NULL, `overview` TEXT NOT NULL, `originalLanguage` TEXT NOT NULL, `posterPath` TEXT, `backdropPath` TEXT, `releaseDate` TEXT, `voteAverage` REAL NOT NULL, `voteCount` INTEGER NOT NULL, `popularity` REAL NOT NULL, `adult` INTEGER NOT NULL, `video` INTEGER NOT NULL, `genreIds` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `category_movies` (`category` TEXT NOT NULL, `movieId` INTEGER NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`category`, `movieId`), FOREIGN KEY(`movieId`) REFERENCES `movies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_category_movies_category_position` ON `category_movies` (`category`, `position`)",
        "CREATE INDEX IF NOT EXISTS `index_category_movies_movieId` ON `category_movies` (`movieId`)",
        "CREATE TABLE IF NOT EXISTS `movie_details` (`movieId` INTEGER NOT NULL, `runtime` INTEGER, `tagline` TEXT, `status` TEXT, `homepage` TEXT, `imdbId` TEXT, `genres` TEXT NOT NULL, `budget` INTEGER NOT NULL, `revenue` INTEGER NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`movieId`), FOREIGN KEY(`movieId`) REFERENCES `movies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE TABLE IF NOT EXISTS `wishlist` (`movieId` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`movieId`), FOREIGN KEY(`movieId`) REFERENCES `movies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE TABLE IF NOT EXISTS `category_sync` (`category` TEXT NOT NULL, `lastPage` INTEGER NOT NULL, `totalPages` INTEGER NOT NULL, `lastRefreshedAt` INTEGER NOT NULL, PRIMARY KEY(`category`))",
        "CREATE TABLE IF NOT EXISTS `showtime_cache` (`movieId` INTEGER NOT NULL, `areaKey` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`movieId`, `areaKey`), FOREIGN KEY(`movieId`) REFERENCES `movies`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'ad6b2bc696b51e5fbb090429511ae3bb')",
        )
    }
}
