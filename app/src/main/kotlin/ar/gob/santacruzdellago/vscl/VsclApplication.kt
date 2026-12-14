package ar.gob.santacruzdellago.vscl

import android.app.Application
import android.content.Context
import ar.gob.santacruzdellago.vscl.core.common.di.commonModule
import ar.gob.santacruzdellago.vscl.core.database.di.databaseModule
import ar.gob.santacruzdellago.vscl.core.designsystem.image.VsclImageLoader
import ar.gob.santacruzdellago.vscl.core.network.di.networkModule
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
            modules(commonModule, networkModule, databaseModule)
        }
    }

    override fun newImageLoader(context: Context): ImageLoader = VsclImageLoader.create(context)
}
