package ar.gob.santacruzdellago.vscl.feature.tourism.data.di

import ar.gob.santacruzdellago.vscl.feature.tourism.data.OfflineFirstTourismRepository
import ar.gob.santacruzdellago.vscl.feature.tourism.domain.TourismRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val tourismDataModule = module {
    singleOf(::OfflineFirstTourismRepository) { bind<TourismRepository>() }
}
