package com.example.movietracker.di

import com.example.movietracker.data.local.createDatabaseBuilder
import com.example.movietracker.data.location.IosLocationProvider
import com.example.movietracker.data.region.IosRegionProvider
import com.example.movietracker.domain.location.LocationProvider
import com.example.movietracker.domain.region.DeviceRegionProvider
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<HttpClientEngine> { Darwin.create() }
    single { createDatabaseBuilder() }
    single<LocationProvider> { IosLocationProvider(mainDispatcher = Dispatchers.Main) }
    single<DeviceRegionProvider> { IosRegionProvider() }
}
