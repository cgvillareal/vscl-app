package ar.gob.santacruzdellago.vscl.core.claims.data.di

import ar.gob.santacruzdellago.vscl.core.claims.data.ClaimSyncScheduler
import ar.gob.santacruzdellago.vscl.core.claims.data.ClaimUploader
import ar.gob.santacruzdellago.vscl.core.claims.data.DataStoreConsentStore
import ar.gob.santacruzdellago.vscl.core.claims.data.FileSystemLocalFiles
import ar.gob.santacruzdellago.vscl.core.claims.data.LocalFiles
import ar.gob.santacruzdellago.vscl.core.claims.data.OfflineFirstClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.data.SupabaseClaimTypesRepository
import ar.gob.santacruzdellago.vscl.core.claims.data.SupabasePrivacyRepository
import ar.gob.santacruzdellago.vscl.core.claims.data.admin.DataStoreStaffProfileStore
import ar.gob.santacruzdellago.vscl.core.claims.data.admin.StaffProfileStore
import ar.gob.santacruzdellago.vscl.core.claims.data.admin.SupabaseAdminClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.data.admin.SupabaseClaimActionsRepository
import ar.gob.santacruzdellago.vscl.core.claims.data.admin.SupabaseGestionDirectory
import ar.gob.santacruzdellago.vscl.core.claims.data.admin.SupabaseStaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.claims.data.photo.AndroidPhotoStore
import ar.gob.santacruzdellago.vscl.core.claims.data.push.DeviceTokens
import ar.gob.santacruzdellago.vscl.core.claims.data.push.GestionPushListener
import ar.gob.santacruzdellago.vscl.core.claims.data.push.PushTokenScheduler
import ar.gob.santacruzdellago.vscl.core.claims.data.push.SupabaseDeviceTokens
import ar.gob.santacruzdellago.vscl.core.claims.data.push.VecinoPushListener
import ar.gob.santacruzdellago.vscl.core.claims.data.push.WorkManagerPushTokenScheduler
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.DataStoreSessionStore
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SessionStore
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseApi
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseAuth
import ar.gob.santacruzdellago.vscl.core.claims.data.work.WorkManagerClaimSyncScheduler
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimTypesRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.ClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.ConsentStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.PhotoStore
import ar.gob.santacruzdellago.vscl.core.claims.domain.PrivacyRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.ResolvedClaimRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.AdminClaimsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.ClaimActionsRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.DashboardRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffAuthRepository
import ar.gob.santacruzdellago.vscl.core.claims.domain.admin.StaffDirectoryRepository
import ar.gob.santacruzdellago.vscl.core.notifications.PushListener
import java.util.UUID
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * Cliente de Supabase. Requiere un `SupabaseConfig`, que aporta cada app desde su BuildConfig, y el
 * `notificationsModule` de la app (para el token de FCM).
 */
private fun supabaseModule(anonymousSessions: Boolean) = module {
    single<SessionStore> { DataStoreSessionStore(get()) }
    single { SupabaseAuth(get(), get(), get(), get(), anonymous = anonymousSessions) }
    singleOf(::SupabaseApi)
    single<LocalFiles> { FileSystemLocalFiles }
    single<PhotoStore> { AndroidPhotoStore(androidContext(), get()) }
    single<DeviceTokens> { SupabaseDeviceTokens(get(), get(), get(), get()) }
    single<PushTokenScheduler> { WorkManagerPushTokenScheduler(androidContext()) }
}

/** App del vecino: sesión anónima, cola offline y envío con WorkManager. */
val claimsDataModule = module {
    includes(supabaseModule(anonymousSessions = true))
    singleOf(::ClaimUploader)
    single<ClaimSyncScheduler> { WorkManagerClaimSyncScheduler(androidContext()) }
    single { OfflineFirstClaimsRepository(get(), get(), get(), get(), get(), get()) }
    single<ClaimsRepository> { get<OfflineFirstClaimsRepository>() }
    single<ResolvedClaimRepository> { get<OfflineFirstClaimsRepository>() }
    single<ConsentStore> { DataStoreConsentStore(get()) }
    single<PrivacyRepository> { SupabasePrivacyRepository(get(), get(), get(), get(), get(), get()) }
    single<ClaimTypesRepository> { SupabaseClaimTypesRepository(get(), get(), get()) }
    single<PushListener> { VecinoPushListener(androidContext(), get()) }
}

/** VSCL Gestión: sesión con e-mail del personal, bandeja, acciones y tablero. */
val claimsAdminDataModule = module {
    includes(supabaseModule(anonymousSessions = false))
    single<StaffProfileStore> { DataStoreStaffProfileStore(get()) }
    single { SupabaseStaffAuthRepository(get(), get(), get(), get(), get()) }
    single<PushListener> { GestionPushListener(get()) }
    single<StaffAuthRepository> { get<SupabaseStaffAuthRepository>() }
    single { SupabaseAdminClaimsRepository(get(), get()) }
    single<AdminClaimsRepository> { get<SupabaseAdminClaimsRepository>() }
    single<ClaimActionsRepository> {
        SupabaseClaimActionsRepository(get(), get(), get(), newId = { UUID.randomUUID().toString() })
    }
    single { SupabaseGestionDirectory(get()) }
    single<StaffDirectoryRepository> { get<SupabaseGestionDirectory>() }
    single<DashboardRepository> { get<SupabaseGestionDirectory>() }
}
