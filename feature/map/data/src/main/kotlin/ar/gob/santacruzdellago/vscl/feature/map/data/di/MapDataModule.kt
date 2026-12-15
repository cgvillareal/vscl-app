package ar.gob.santacruzdellago.vscl.feature.map.data.di

import ar.gob.santacruzdellago.vscl.feature.map.data.RoomMapRepository
import ar.gob.santacruzdellago.vscl.feature.map.domain.MapRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val mapDataModule = module {
    singleOf(::RoomMapRepository) { bind<MapRepository>() }
}
