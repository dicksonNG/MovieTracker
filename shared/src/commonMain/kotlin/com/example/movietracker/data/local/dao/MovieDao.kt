package com.example.movietracker.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.example.movietracker.data.local.entity.CategoryMovieEntity
import com.example.movietracker.data.local.entity.CategorySyncEntity
import com.example.movietracker.data.local.entity.MovieDetailEntity
import com.example.movietracker.data.local.entity.MovieEntity
import com.example.movietracker.data.local.entity.MovieGenreEntity
import com.example.movietracker.data.local.entity.WatchProviderEntity
import com.example.movietracker.data.local.entity.WatchProviderSyncEntity
import com.example.movietracker.data.local.relation.MovieWithSavedStatus
import com.example.movietracker.data.local.relation.MovieWithDetail
import kotlinx.coroutines.flow.Flow

@Dao
abstract class MovieDao {

    // region Reads

    @Query(
        """
        SELECT m.* FROM movies AS m
        INNER JOIN category_movies AS c ON c.movieId = m.id
        WHERE c.category = :category
        ORDER BY c.position ASC
        """
    )
    abstract fun observeMoviesByCategory(category: String): Flow<List<MovieEntity>>

    @Transaction
    @Query("SELECT * FROM movies WHERE id = :movieId")
    abstract fun observeMovieWithDetail(movieId: Int): Flow<MovieWithDetail?>

    /**
     * Offline search over every cached movie. Each condition is skipped when its parameter is null.
     * [titlePattern] is a LIKE pattern with `\` as the escape character (see `toLikePattern`).
     */
    @Query(
        """
        SELECT m.*, s.status AS savedStatus
        FROM movies AS m
        LEFT JOIN saved_movies AS s ON s.movieId = m.id
        WHERE (:titlePattern IS NULL
               OR m.title LIKE :titlePattern ESCAPE '\'
               OR m.originalTitle LIKE :titlePattern ESCAPE '\')
          AND (:genreId IS NULL
               OR EXISTS (SELECT 1 FROM movie_genres AS g WHERE g.movieId = m.id AND g.genreId = :genreId))
          AND (:status IS NULL OR s.status = :status)
        ORDER BY m.popularity DESC, m.id ASC
        LIMIT :limit
        """
    )
    abstract fun searchMovies(
        titlePattern: String?,
        genreId: Int?,
        status: String?,
        limit: Int,
    ): Flow<List<MovieWithSavedStatus>>

    @Query("SELECT * FROM category_sync WHERE category = :category")
    abstract suspend fun getCategorySync(category: String): CategorySyncEntity?

    @Query("SELECT COUNT(*) FROM category_movies WHERE category = :category")
    abstract suspend fun countCategoryMovies(category: String): Int

    // endregion

    // region Primitive writes

    @Upsert
    abstract suspend fun upsertMovies(movies: List<MovieEntity>)

    @Upsert
    abstract suspend fun upsertMovieDetail(detail: MovieDetailEntity)

    @Query("DELETE FROM movie_genres WHERE movieId IN (:movieIds)")
    abstract suspend fun deleteMovieGenres(movieIds: List<Int>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertMovieGenres(rows: List<MovieGenreEntity>)

    @Query("DELETE FROM watch_providers WHERE movieId = :movieId AND region = :region")
    abstract suspend fun deleteWatchProviders(movieId: Int, region: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertWatchProviders(rows: List<WatchProviderEntity>)

    @Upsert
    abstract suspend fun upsertWatchProviderSync(sync: WatchProviderSyncEntity)

    /** IGNORE: TMDB pages can repeat a movie; keep its first (earliest) position. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertCategoryMovies(rows: List<CategoryMovieEntity>)

    @Query("DELETE FROM category_movies WHERE category = :category")
    abstract suspend fun clearCategory(category: String)

    @Upsert
    abstract suspend fun upsertCategorySync(sync: CategorySyncEntity)

    /**
     * Evicts movies no list and no saved entry (To Watch or Watched) refers to.
     * Their details, genres, providers and showtimes cascade.
     */
    @Query(
        """
        DELETE FROM movies
        WHERE id NOT IN (SELECT movieId FROM category_movies)
        AND id NOT IN (SELECT movieId FROM saved_movies)
        """
    )
    abstract suspend fun deleteUnreferencedMovies()

    // endregion

    // region Atomic operations

    /** Upserts movies and keeps `movie_genres` in step with their `genreIds`. */
    @Transaction
    open suspend fun upsertMoviesWithGenres(movies: List<MovieEntity>) {
        if (movies.isEmpty()) return
        upsertMovies(movies)
        deleteMovieGenres(movies.map { it.id })
        insertMovieGenres(movies.flatMap { movie -> movie.genreIds.map { MovieGenreEntity(movie.id, it) } })
    }

    /** Replaces a category with a freshly fetched first page, then evicts stale movies. */
    @Transaction
    open suspend fun replaceCategory(category: String, movies: List<MovieEntity>, sync: CategorySyncEntity) {
        upsertMoviesWithGenres(movies)
        clearCategory(category)
        insertCategoryMovies(movies.toCategoryRows(category, startPosition = 0))
        upsertCategorySync(sync)
        deleteUnreferencedMovies()
    }

    /** Appends a further page to the end of a category. */
    @Transaction
    open suspend fun appendToCategory(category: String, movies: List<MovieEntity>, sync: CategorySyncEntity) {
        val start = countCategoryMovies(category)
        upsertMoviesWithGenres(movies)
        insertCategoryMovies(movies.toCategoryRows(category, startPosition = start))
        upsertCategorySync(sync)
    }

    /**
     * Saves one detail response: the movie, its extended detail, and the region's watch providers,
     * all in one transaction (they come from one request, so they are never half-saved).
     */
    @Transaction
    open suspend fun saveMovieDetail(
        movie: MovieEntity,
        detail: MovieDetailEntity,
        providerSync: WatchProviderSyncEntity,
        providers: List<WatchProviderEntity>,
    ) {
        upsertMoviesWithGenres(listOf(movie))
        upsertMovieDetail(detail)
        deleteWatchProviders(providerSync.movieId, providerSync.region)
        insertWatchProviders(providers)
        upsertWatchProviderSync(providerSync)
    }

    // endregion
}

private fun List<MovieEntity>.toCategoryRows(category: String, startPosition: Int) =
    mapIndexed { index, movie ->
        CategoryMovieEntity(category = category, movieId = movie.id, position = startPosition + index)
    }
