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

    /** IGNORE: TMDB pages can repeat a movie; keep its first (earliest) position. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertCategoryMovies(rows: List<CategoryMovieEntity>)

    @Query("DELETE FROM category_movies WHERE category = :category")
    abstract suspend fun clearCategory(category: String)

    @Upsert
    abstract suspend fun upsertCategorySync(sync: CategorySyncEntity)

    /** Evicts movies no list and no wishlist entry refers to (their details cascade). */
    @Query(
        """
        DELETE FROM movies
        WHERE id NOT IN (SELECT movieId FROM category_movies)
        AND id NOT IN (SELECT movieId FROM wishlist)
        """
    )
    abstract suspend fun deleteUnreferencedMovies()

    // endregion

    // region Atomic operations

    /** Replaces a category with a freshly fetched first page, then evicts stale movies. */
    @Transaction
    open suspend fun replaceCategory(category: String, movies: List<MovieEntity>, sync: CategorySyncEntity) {
        upsertMovies(movies)
        clearCategory(category)
        insertCategoryMovies(movies.toCategoryRows(category, startPosition = 0))
        upsertCategorySync(sync)
        deleteUnreferencedMovies()
    }

    /** Appends a further page to the end of a category. */
    @Transaction
    open suspend fun appendToCategory(category: String, movies: List<MovieEntity>, sync: CategorySyncEntity) {
        val start = countCategoryMovies(category)
        upsertMovies(movies)
        insertCategoryMovies(movies.toCategoryRows(category, startPosition = start))
        upsertCategorySync(sync)
    }

    @Transaction
    open suspend fun saveMovieWithDetail(movie: MovieEntity, detail: MovieDetailEntity) {
        upsertMovies(listOf(movie))
        upsertMovieDetail(detail)
    }

    // endregion
}

private fun List<MovieEntity>.toCategoryRows(category: String, startPosition: Int) =
    mapIndexed { index, movie ->
        CategoryMovieEntity(category = category, movieId = movie.id, position = startPosition + index)
    }
