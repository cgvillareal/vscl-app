package ar.gob.santacruzdellago.vscl.feature.services.presentation.di

import ar.gob.santacruzdellago.vscl.feature.services.presentation.ServicesViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val servicesPresentationModule = module {
    viewModelOf(::ServicesViewModel)
}
