package ar.gob.santacruzdellago.vscl.feature.news.presentation.di

import ar.gob.santacruzdellago.vscl.feature.news.presentation.NewsViewModel
import ar.gob.santacruzdellago.vscl.feature.news.presentation.NoticeDetailViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val newsPresentationModule = module {
    viewModel { params -> NewsViewModel(get(), get(), params.getOrNull<Int>()) }
    viewModel { params -> NoticeDetailViewModel(params.get(), get()) }
}
