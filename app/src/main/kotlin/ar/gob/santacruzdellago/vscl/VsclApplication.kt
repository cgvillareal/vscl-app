package ar.gob.santacruzdellago.vscl

import android.app.Application
import android.content.Context
import ar.gob.santacruzdellago.vscl.core.claims.data.di.claimsDataModule
import ar.gob.santacruzdellago.vscl.core.claims.data.remote.SupabaseConfig
import ar.gob.santacruzdellago.vscl.core.common.di.commonModule
import ar.gob.santacruzdellago.vscl.core.database.di.databaseModule
import ar.gob.santacruzdellago.vscl.core.datastore.di.dataStoreModule
import ar.gob.santacruzdellago.vscl.core.designsystem.image.VsclImageLoader
import ar.gob.santacruzdellago.vscl.core.location.di.locationModule
import ar.gob.santacruzdellago.vscl.core.network.di.DATA_BASE_URL_PROPERTY
import ar.gob.santacruzdellago.vscl.core.network.di.networkModule
import ar.gob.santacruzdellago.vscl.core.notifications.FirebaseConfig
import ar.gob.santacruzdellago.vscl.core.notifications.FirebaseSetup
import ar.gob.santacruzdellago.vscl.core.notifications.NotificationChannels
import ar.gob.santacruzdellago.vscl.core.notifications.PushApp
import ar.gob.santacruzdellago.vscl.core.notifications.di.notificationsModule
import ar.gob.santacruzdellago.vscl.feature.claims.di.claimsPresentationModule
import ar.gob.santacruzdellago.vscl.feature.digest.data.di.digestDataModule
import ar.gob.santacruzdellago.vscl.feature.digest.presentation.di.digestPresentationModule
import ar.gob.santacruzdellago.vscl.feature.home.data.di.homeDataModule
import ar.gob.santacruzdellago.vscl.feature.home.presentation.di.homePresentationModule
import ar.gob.santacruzdellago.vscl.feature.map.data.di.mapDataModule
import ar.gob.santacruzdellago.vscl.feature.map.presentation.di.mapPresentationModule
import ar.gob.santacruzdellago.vscl.feature.news.data.di.newsDataModule
import ar.gob.santacruzdellago.vscl.feature.news.presentation.di.newsPresentationModule
import ar.gob.santacruzdellago.vscl.feature.services.data.di.servicesDataModule
import ar.gob.santacruzdellago.vscl.feature.services.presentation.di.servicesPresentationModule
import ar.gob.santacruzdellago.vscl.feature.tourism.data.di.tourismDataModule
import ar.gob.santacruzdellago.vscl.feature.tourism.presentation.di.tourismPresentationModule
import coil3.ImageLoader
import coil3.SingletonImageLoader
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

class VsclApplication :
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
            androidContext(this@VsclApplication)
            if (BuildConfig.DATA_BASE_URL.isNotEmpty()) {
                properties(mapOf(DATA_BASE_URL_PROPERTY to BuildConfig.DATA_BASE_URL))
            }
            modules(appModules)
        }
        NotificationChannels.register(this, PushApp.VECINO)
    }

    override fun newImageLoader(context: Context): ImageLoader = VsclImageLoader.create(context)
}

/** Lo que la app aporta al grafo: la configuración de Supabase desde BuildConfig. */
val appModule = module {
    single { SupabaseConfig(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) }
}

/** Todos los módulos de la app del vecino (los usa también KoinGraphTest). */
val appModules = listOf(
    appModule,
    notificationsModule(PushApp.VECINO),
    commonModule,
    networkModule,
    databaseModule,
    homeDataModule,
    homePresentationModule,
    newsDataModule,
    newsPresentationModule,
    servicesDataModule,
    servicesPresentationModule,
    tourismDataModule,
    tourismPresentationModule,
    mapDataModule,
    mapPresentationModule,
    digestDataModule,
    digestPresentationModule,
    dataStoreModule,
    locationModule,
    claimsDataModule,
    claimsPresentationModule,
)
