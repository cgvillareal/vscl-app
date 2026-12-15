package ar.gob.santacruzdellago.vscl.core.common.di

import ar.gob.santacruzdellago.vscl.core.common.dispatchers.DefaultDispatcherProvider
import ar.gob.santacruzdellago.vscl.core.common.dispatchers.DispatcherProvider
import org.koin.dsl.module

val commonModule = module {
    single<DispatcherProvider> { DefaultDispatcherProvider }
}
