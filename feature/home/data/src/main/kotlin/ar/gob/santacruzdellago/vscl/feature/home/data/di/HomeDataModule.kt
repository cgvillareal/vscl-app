package ar.gob.santacruzdellago.vscl.feature.home.data.di

import ar.gob.santacruzdellago.vscl.feature.home.data.HolidaysRepositoryImpl
import ar.gob.santacruzdellago.vscl.feature.home.data.WeatherRepositoryImpl
import ar.gob.santacruzdellago.vscl.feature.home.domain.GetNextHolidayUseCase
import ar.gob.santacruzdellago.vscl.feature.home.domain.HolidaysRepository
import ar.gob.santacruzdellago.vscl.feature.home.domain.WeatherRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val homeDataModule = module {
    singleOf(::WeatherRepositoryImpl) { bind<WeatherRepository>() }
    singleOf(::HolidaysRepositoryImpl) { bind<HolidaysRepository>() }
    factoryOf(::GetNextHolidayUseCase)
}
