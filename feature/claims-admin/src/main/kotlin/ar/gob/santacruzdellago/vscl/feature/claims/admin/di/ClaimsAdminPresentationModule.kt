package ar.gob.santacruzdellago.vscl.feature.claims.admin.di

import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.feature.claims.admin.dashboard.DashboardViewModel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.detail.AdminClaimDetailViewModel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.inbox.InboxViewModel
import ar.gob.santacruzdellago.vscl.feature.claims.admin.login.LoginViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val claimsAdminPresentationModule = module {
    viewModel { LoginViewModel(get(), configured = get<SupabaseConfig>().isConfigured) }
    viewModelOf(::InboxViewModel)
    viewModelOf(::DashboardViewModel)
    viewModel { (claimId: String) -> AdminClaimDetailViewModel(claimId, get(), get(), get(), get(), get(), get()) }
}
