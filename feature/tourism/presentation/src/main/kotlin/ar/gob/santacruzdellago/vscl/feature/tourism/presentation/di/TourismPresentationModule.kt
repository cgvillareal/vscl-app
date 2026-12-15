package ar.gob.santacruzdellago.vscl.feature.tourism.presentation.di

import ar.gob.santacruzdellago.vscl.feature.tourism.presentation.ListingDetailViewModel
import ar.gob.santacruzdellago.vscl.feature.tourism.presentation.TourismViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val tourismPresentationModule = module {
    viewModelOf(::TourismViewModel)
    viewModel { params -> ListingDetailViewModel(params.get(), get()) }
}
