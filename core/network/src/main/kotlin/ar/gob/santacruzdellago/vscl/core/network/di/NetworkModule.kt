package ar.gob.santacruzdellago.vscl.core.network.di

import ar.gob.santacruzdellago.vscl.core.network.ConditionalJsonFetcher
import ar.gob.santacruzdellago.vscl.core.network.HttpClientFactory
import ar.gob.santacruzdellago.vscl.core.network.NetworkConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Propiedad de Koin para leer el JSON de otro servidor (solo builds de benchmark). */
const val DATA_BASE_URL_PROPERTY = "vscl.dataBaseUrl"

val networkModule = module {
    single { NetworkConfig(dataBaseUrl = getProperty(DATA_BASE_URL_PROPERTY, NetworkConfig.DATA_BASE_URL)) }
    single<HttpClientEngine> { OkHttp.create() }
    single { HttpClientFactory.create(get(), get()) }
    singleOf(::ConditionalJsonFetcher)
}
