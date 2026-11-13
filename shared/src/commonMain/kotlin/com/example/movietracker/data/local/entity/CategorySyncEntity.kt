package com.example.movietracker.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** Pagination bookkeeping per category (replaces the old per-movie remote keys). */
@Entity(tableName = "category_sync")
data class CategorySyncEntity(
    @PrimaryKey val category: String,
    val lastPage: Int,
    val totalPages: Int,
    val lastRefreshedAt: Long,
)
