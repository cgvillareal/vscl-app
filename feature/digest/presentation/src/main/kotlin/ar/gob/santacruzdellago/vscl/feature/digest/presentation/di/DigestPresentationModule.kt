package ar.gob.santacruzdellago.vscl.feature.digest.presentation.di

import ar.gob.santacruzdellago.vscl.feature.digest.presentation.DigestViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val digestPresentationModule = module {
    viewModelOf(::DigestViewModel)
}
