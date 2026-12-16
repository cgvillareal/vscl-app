package ar.gob.santacruzdellago.vscl.feature.home.presentation.di

import ar.gob.santacruzdellago.vscl.feature.home.presentation.HomeViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val homePresentationModule = module {
    viewModelOf(::HomeViewModel)
}
