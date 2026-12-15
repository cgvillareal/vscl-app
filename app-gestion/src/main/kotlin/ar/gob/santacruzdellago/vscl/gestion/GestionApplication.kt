package ar.gob.santacruzdellago.vscl.gestion

import android.app.Application
import android.content.Context
import ar.gob.santacruzdellago.vscl.core.claims.data.di.claimsAdminDataModule
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.common.di.commonModule
import ar.gob.santacruzdellago.vscl.core.datastore.di.dataStoreModule
import ar.gob.santacruzdellago.vscl.core.designsystem.image.VsclImageLoader
import ar.gob.santacruzdellago.vscl.core.network.di.networkModule
import ar.gob.santacruzdellago.vscl.core.notifications.FirebaseConfig
import ar.gob.santacruzdellago.vscl.core.notifications.FirebaseSetup
import ar.gob.santacruzdellago.vscl.core.notifications.NotificationChannels
import ar.gob.santacruzdellago.vscl.core.notifications.PushApp
import ar.gob.santacruzdellago.vscl.core.notifications.di.notificationsModule
import ar.gob.santacruzdellago.vscl.feature.claims.admin.di.claimsAdminPresentationModule
import ar.gob.santacruzdellago.vscl.gestion.ui.SessionViewModel
import coil3.ImageLoader
import coil3.SingletonImageLoader
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

class GestionApplication :
    Application(),
    SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        FirebaseSetup.initialize(
            this,
            FirebaseConfig(
                BuildConfig.FIREBASE_PROJECT_ID,
                BuildConfig.FIREBASE_SENDER_ID,
                BuildConfig.FIREBASE_API_KEY,
                BuildConfig.FIREBASE_APP_ID,
            ),
        )
        startKoin {
            androidContext(this@GestionApplication)
            modules(gestionModules)
        }
        NotificationChannels.register(this, PushApp.GESTION)
    }

    override fun newImageLoader(context: Context): ImageLoader = VsclImageLoader.create(context)
}

/** Lo que aporta la app: la configuración de Supabase desde BuildConfig y la sesión. */
val gestionModule = module {
    single { SupabaseConfig(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) }
    viewModelOf(::SessionViewModel)
}

/** Todos los módulos de VSCL Gestión (los usa también KoinGraphTest). */
val gestionModules = listOf(
    gestionModule,
    notificationsModule(PushApp.GESTION),
    commonModule,
    networkModule,
    dataStoreModule,
    claimsAdminDataModule,
    claimsAdminPresentationModule,
)
