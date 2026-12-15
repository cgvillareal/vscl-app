package ar.gob.santacruzdellago.vscl.feature.map.presentation.di

import ar.gob.santacruzdellago.vscl.feature.map.presentation.MapViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val mapPresentationModule = module {
    viewModel { params -> MapViewModel(params.getOrNull<String>(), get()) }
}
