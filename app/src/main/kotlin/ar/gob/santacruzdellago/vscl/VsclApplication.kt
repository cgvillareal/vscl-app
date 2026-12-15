package ar.gob.santacruzdellago.vscl

import android.app.Application
import android.content.Context
import ar.gob.santacruzdellago.vscl.core.common.di.commonModule
import ar.gob.santacruzdellago.vscl.core.database.di.databaseModule
import ar.gob.santacruzdellago.vscl.core.designsystem.image.VsclImageLoader
import ar.gob.santacruzdellago.vscl.core.network.di.networkModule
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

class VsclApplication :
    Application(),
    SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@VsclApplication)
            modules(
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
            )
        }
    }

    override fun newImageLoader(context: Context): ImageLoader = VsclImageLoader.create(context)
}
