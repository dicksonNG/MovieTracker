package com.example.service.di

import com.example.service.local.room.database.MovieDatabase
import com.example.service.local.room.database.getDatabaseBuilder
import com.example.service.local.room.database.getRoomDatabase
import com.example.service.remote.client.MovieHttpClient
import com.example.service.remote.serivce.MovieService
import com.example.service.repo.MovieRepository
import org.koin.dsl.module

val serviceModule = module {
    single { MovieHttpClient.create() }
    single { MovieService(get()) }
}

val dataBaseModule = module {
    single<MovieDatabase> {
        getRoomDatabase(getDatabaseBuilder())
    }
    single {
        get<MovieDatabase>().movieDao()
    }
}
val repoModule = module {
    single {
        MovieRepository(
            get(), get()
        )
    }
}