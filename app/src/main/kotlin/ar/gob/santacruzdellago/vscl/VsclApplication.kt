package ar.gob.santacruzdellago.vscl

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class VsclApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@VsclApplication)
            // Cada feature y cada core aportan su módulo Koin a partir de la Fase 1.
            modules(emptyList())
        }
    }
}
