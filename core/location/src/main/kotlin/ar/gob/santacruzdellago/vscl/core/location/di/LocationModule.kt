package ar.gob.santacruzdellago.vscl.core.location.di

import ar.gob.santacruzdellago.vscl.core.location.FusedLocationProvider
import ar.gob.santacruzdellago.vscl.core.location.LocationProvider
import ar.gob.santacruzdellago.vscl.core.location.NominatimGeocoder
import ar.gob.santacruzdellago.vscl.core.location.ReverseGeocoder
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val locationModule = module {
    single<LocationProvider> { FusedLocationProvider(androidContext()) }
    single<ReverseGeocoder> { NominatimGeocoder(get()) }
}
