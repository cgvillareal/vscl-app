package ar.gob.santacruzdellago.vscl.core.network.di

import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.HttpClientFactory
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val networkModule = module {
    single { NetworkConfig() }
    single<HttpClientEngine> { OkHttp.create() }
    single { HttpClientFactory.create(get(), get()) }
    singleOf(::ConditionalJsonFetcher)
}
