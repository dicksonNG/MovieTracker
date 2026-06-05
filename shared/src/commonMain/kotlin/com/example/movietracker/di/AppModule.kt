package com.example.movietracker.di

import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.example.movietracker.viewmodel.MainScreenViewModel
import com.example.service.di.dataBaseModule
import com.example.service.di.repoModule
import com.example.service.di.serviceModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.*
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

fun initKoin(config: KoinAppDeclaration? = null) {
    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .components {
                add(KtorNetworkFetcherFactory())
            }
            .build()
    }
    startKoin {
        config?.invoke(this)
        modules(allModules)
    }
}

val appModule = module {
    viewModel { MainScreenViewModel(movieRepository = get()) }
}

val allModules = listOf(serviceModule, appModule, dataBaseModule, repoModule)