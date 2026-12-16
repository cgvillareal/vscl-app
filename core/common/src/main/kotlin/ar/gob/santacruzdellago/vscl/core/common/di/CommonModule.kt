package ar.gob.santacruzdellago.vscl.core.common.di

import ar.gob.santacruzdellago.vscl.core.common.dispatchers.DefaultDispatcherProvider
import ar.gob.santacruzdellago.vscl.core.common.dispatchers.DispatcherProvider
import java.time.Clock
import org.koin.dsl.module

val commonModule = module {
    single<DispatcherProvider> { DefaultDispatcherProvider }

    // Reloj inyectable: saludo del inicio, próximo feriado y, más adelante, plazos de reclamos.
    single<Clock> { Clock.systemDefaultZone() }
}
