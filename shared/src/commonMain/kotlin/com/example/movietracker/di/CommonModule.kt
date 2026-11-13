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
import com.example.movietracker.data.repository.WishlistRepositoryImpl
import com.example.movietracker.domain.repository.MovieRepository
import com.example.movietracker.domain.repository.WishlistRepository
import com.example.movietracker.domain.usecase.GetMovieDetailUseCase
import com.example.movietracker.domain.usecase.LoadNextMoviesPageUseCase
import com.example.movietracker.domain.usecase.ObserveIsWishlistedUseCase
import com.example.movietracker.domain.usecase.ObserveMoviesUseCase
import com.example.movietracker.domain.usecase.ObserveWishlistUseCase
import com.example.movietracker.domain.usecase.ObserveWishlistedIdsUseCase
import com.example.movietracker.domain.usecase.RefreshMovieDetailUseCase
import com.example.movietracker.domain.usecase.RefreshMoviesUseCase
import com.example.movietracker.domain.usecase.ToggleWishlistUseCase
import com.example.movietracker.presentation.moviedetail.MovieDetailViewModel
import com.example.movietracker.presentation.movielist.MovieListViewModel
import com.example.movietracker.presentation.wishlist.WishlistViewModel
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

    single { createTmdbHttpClient(engine = get(), config = get()) }
    singleOf(::MovieApiService)

    single<AppDatabase> { createAppDatabase(get()) }
    single { get<AppDatabase>().movieDao() }
    single { get<AppDatabase>().wishlistDao() }

    singleOf(::OfflineFirstMovieRepository) bind MovieRepository::class
    singleOf(::WishlistRepositoryImpl) bind WishlistRepository::class
}

private val domainModule = module {
    factoryOf(::ObserveMoviesUseCase)
    factoryOf(::RefreshMoviesUseCase)
    factoryOf(::LoadNextMoviesPageUseCase)
    factoryOf(::GetMovieDetailUseCase)
    factoryOf(::RefreshMovieDetailUseCase)
    factoryOf(::ToggleWishlistUseCase)
    factoryOf(::ObserveWishlistUseCase)
    factoryOf(::ObserveWishlistedIdsUseCase)
    factoryOf(::ObserveIsWishlistedUseCase)
}

private val presentationModule = module {
    viewModelOf(::MovieListViewModel)
    viewModel { (movieId: Int) ->
        MovieDetailViewModel(
            movieId = movieId,
            getMovieDetail = get(),
            observeIsWishlisted = get(),
            refreshMovieDetail = get(),
            toggleWishlist = get(),
        )
    }
    viewModelOf(::WishlistViewModel)
}

val commonModule: Module = module {
    includes(dataModule, domainModule, presentationModule)
}
