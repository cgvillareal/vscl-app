package ar.gob.santacruzdellago.vscl.core.datastore.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

private val Context.vsclPreferences: DataStore<Preferences> by preferencesDataStore(name = "vscl")

/** Preferencias de la app en un único archivo (DataStore exige una sola instancia por archivo). */
val dataStoreModule = module {
    single<DataStore<Preferences>> { androidContext().vsclPreferences }
}
