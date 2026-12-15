package ar.gob.santacruzdellago.vscl.feature.services.data.di

import ar.gob.santacruzdellago.vscl.feature.services.data.OfflineFirstServicesRepository
import ar.gob.santacruzdellago.vscl.feature.services.domain.GetServicesUseCase
import ar.gob.santacruzdellago.vscl.feature.services.domain.ServicesRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val servicesDataModule = module {
    singleOf(::OfflineFirstServicesRepository) { bind<ServicesRepository>() }
    factoryOf(::GetServicesUseCase)
}
