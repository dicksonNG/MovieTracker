package com.example.movietracker.di

import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.example.movietracker.config.MovieTrackerConfig
import com.example.movietracker.data.local.AppDatabase
import com.example.movietracker.data.local.createAppDatabase
import com.example.movietracker.data.remote.MovieApiService
import com.example.movietracker.data.remote.TmdbConfig
import com.example.movietracker.data.remote.createTmdbHttpClient
import com.example.movietracker.data.repository.OfflineFirstMovieRepository
import com.example.movietracker.data.repository.SavedMoviesRepositoryImpl
import com.example.movietracker.domain.repository.MovieRepository
import com.example.movietracker.domain.repository.SavedMoviesRepository
import com.example.movietracker.domain.usecase.ObserveMoviesWithSavedStatusUseCase
import com.example.movietracker.presentation.moviedetail.MovieDetailViewModel
import com.example.movietracker.presentation.movielist.MovieListViewModel
import com.example.movietracker.presentation.saved.SavedMoviesViewModel
import com.example.movietracker.data.remote.serpapi.SerpApiConfig
import com.example.movietracker.data.remote.serpapi.ShowtimeApiService
import com.example.movietracker.data.remote.serpapi.createSerpApiHttpClient
import com.example.movietracker.data.repository.OfflineFirstShowtimeRepository
import com.example.movietracker.domain.repository.ShowtimeRepository
import com.example.movietracker.domain.usecase.GetNearbyShowtimesUseCase
import org.koin.core.qualifier.named
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

fun initKoin(config: KoinAppDeclaration? = null) {
    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .components { add(KtorNetworkFetcherFactory()) }
            .build()
    }
    startKoin {
        config?.invoke(this)
        modules(commonModule, platformModule)
    }
}

/** Provided per platform: `HttpClientEngine` and `RoomDatabase.Builder<AppDatabase>`. */
expect val platformModule: Module

private val dataModule = module {
    single { TmdbConfig(accessToken = MovieTrackerConfig.apiKey) }
    single<Clock> { Clock.System }

    // Two HTTP clients (different hosts and auth), so they are told apart by name.
    single(named(TMDB_CLIENT)) { createTmdbHttpClient(engine = get(), config = get()) }
    single { MovieApiService(get(named(TMDB_CLIENT))) }

    single { SerpApiConfig(apiKey = MovieTrackerConfig.serpApiKey) }
    single(named(SERPAPI_CLIENT)) { createSerpApiHttpClient(engine = get(), config = get()) }
    single { ShowtimeApiService(get(named(SERPAPI_CLIENT)), get()) }

    single<AppDatabase> { createAppDatabase(get()) }
    single { get<AppDatabase>().movieDao() }
    single { get<AppDatabase>().savedMoviesDao() }
    single { get<AppDatabase>().showtimeDao() }
    single { get<AppDatabase>().watchProviderDao() }
    single { get<AppDatabase>().genreDao() }

    single<MovieRepository> {
        OfflineFirstMovieRepository(
            api = get(),
            movieDao = get(),
            watchProviderDao = get(),
            genreDao = get(),
            regionProvider = get(),
            config = get(),
            clock = get(),
        )
    }
    singleOf(::SavedMoviesRepositoryImpl) bind SavedMoviesRepository::class
    single<ShowtimeRepository> {
        OfflineFirstShowtimeRepository(api = get(), showtimeDao = get(), config = get(), clock = get())
    }
}

private val domainModule = module {
    factoryOf(::ObserveMoviesWithSavedStatusUseCase)
    factoryOf(::GetNearbyShowtimesUseCase)
}

private val presentationModule = module {
    viewModelOf(::MovieListViewModel)
    viewModel { (movieId: Int) ->
        MovieDetailViewModel(
            movieId = movieId,
            movieRepository = get(),
            savedMoviesRepository = get(),
            getNearbyShowtimes = get(),
        )
    }
    viewModelOf(::SavedMoviesViewModel)
}

private const val TMDB_CLIENT = "tmdb"
private const val SERPAPI_CLIENT = "serpapi"

val commonModule: Module = module {
    includes(dataModule, domainModule, presentationModule)
}
