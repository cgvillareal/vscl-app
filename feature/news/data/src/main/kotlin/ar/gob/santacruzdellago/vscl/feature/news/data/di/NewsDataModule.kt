package ar.gob.santacruzdellago.vscl.feature.news.data.di

import ar.gob.santacruzdellago.vscl.feature.news.data.OfflineFirstNewsRepository
import ar.gob.santacruzdellago.vscl.feature.news.domain.GetLatestNoticesUseCase
import ar.gob.santacruzdellago.vscl.feature.news.domain.NewsRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val newsDataModule = module {
    singleOf(::OfflineFirstNewsRepository) { bind<NewsRepository>() }
    factoryOf(::GetLatestNoticesUseCase)
}
