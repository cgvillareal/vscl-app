package ar.gob.santacruzdellago.vscl.feature.claims.di

import ar.gob.santacruzdellago.vscl.feature.claims.detail.ClaimDetailViewModel
import ar.gob.santacruzdellago.vscl.feature.claims.form.ClaimFormViewModel
import ar.gob.santacruzdellago.vscl.feature.claims.list.ClaimsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val claimsPresentationModule = module {
    viewModelOf(::ClaimsViewModel)
    viewModel { ClaimFormViewModel(get(), get(), get(), get(), get()) }
    viewModel { (claimId: String) -> ClaimDetailViewModel(claimId, get(), get(), get()) }
}
