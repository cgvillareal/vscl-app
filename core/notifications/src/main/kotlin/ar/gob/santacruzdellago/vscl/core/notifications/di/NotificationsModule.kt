package ar.gob.santacruzdellago.vscl.core.notifications.di

import ar.gob.santacruzdellago.vscl.core.notifications.ClaimNotifier
import ar.gob.santacruzdellago.vscl.core.notifications.FirebasePushTokenProvider
import ar.gob.santacruzdellago.vscl.core.notifications.PushApp
import ar.gob.santacruzdellago.vscl.core.notifications.PushTokenProvider
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Avisos push de [app]. Cada app suma además su `PushListener`. */
fun notificationsModule(app: PushApp) = module {
    single { app }
    single { ClaimNotifier(androidContext(), app) }
    single<PushTokenProvider> { FirebasePushTokenProvider(androidContext()) }
}
