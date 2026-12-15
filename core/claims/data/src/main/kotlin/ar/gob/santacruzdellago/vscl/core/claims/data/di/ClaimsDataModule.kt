package ar.gob.santacruzdellago.vscl.core.claims.data.di

import ar.gob.santacruzdellago.vscl.core.claims.data.ClaimSyncScheduler
import ar.gob.santacruzdellago.vscl.core.claims.data.ClaimUploader
import ar.gob.santacruzdellago.vscl.core.claims.data.FileSystemLocalFiles
import ar.gob.santacruzdellago.vscl.core.claims.data.LocalFiles
import ar.gob.santacruzdellago.vscl.core.claims.data.OfflineFirstClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.data.SupabaseClaimTypesRepository
import ar.gob.santacruzdellago.vscl.core.claims.data.photo.AndroidPhotoStore
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.DataStoreSessionStore
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SessionStore
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseAuth
import ar.gob.santacruzdellago.vscl.core.claims.data.work.WorkManagerClaimSyncScheduler
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimTypesRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.PhotoStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Requiere un `SupabaseConfig`, que aporta cada app desde su BuildConfig. */
val claimsDataModule = module {
    single<SessionStore> { DataStoreSessionStore(get()) }
    singleOf(::SupabaseAuth)
    singleOf(::SupabaseApi)
    single<LocalFiles> { FileSystemLocalFiles }
    singleOf(::ClaimUploader)
    single<ClaimSyncScheduler> { WorkManagerClaimSyncScheduler(androidContext()) }
    single<ClaimsRepository> { OfflineFirstClaimsRepository(get(), get(), get(), get(), get(), get()) }
    single<ClaimTypesRepository> { SupabaseClaimTypesRepository(get(), get(), get()) }
    single<PhotoStore> { AndroidPhotoStore(androidContext(), get()) }
}
